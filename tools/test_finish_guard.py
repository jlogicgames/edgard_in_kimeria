#!/usr/bin/env python3
"""Behavioural checks for the finish guard (D298): the question after a PR opens, and what a merge leaves behind."""
import json
import os
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest

GUARD = Path(__file__).resolve().parent / 'finish_guard.py'
SETTINGS = GUARD.parent.parent / '.claude/settings.json'
URL = 'https://github.com/o/r/pull/7'


class FinishGuardTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        base = Path(self.tmp.name).resolve()
        self.root, self.bin, self.side = base / 'repo', base / 'bin', base / 'side'
        self.project = self.root
        self.root.mkdir()
        self.bin.mkdir()
        self.git('init', '-q', '-b', 'main')
        self.git('remote', 'add', 'origin', 'git@github.com:o/r.git')
        self.commit('a')
        self.git('worktree', 'add', '-q', '-b', 'feature/x', str(self.side))
        self.commit('b', self.side)
        self.tip = self.git('rev-parse', 'feature/x')
        self.gh({'state': 'OPEN'})

    def git(self, *args, cwd=None):
        return subprocess.run(['git', '-c', 'user.name=t', '-c', 'user.email=t@example.invalid', *args], cwd=cwd or self.root,
                              check=True, capture_output=True, text=True).stdout.strip()

    def commit(self, name, cwd=None):
        ((cwd or self.root) / name).write_text('x\n')
        self.git('add', name, cwd=cwd)
        self.git('commit', '-qm', name, cwd=cwd)

    def gh(self, answer, code=0):
        """GitHub as the hook sees it: a `gh` that always gives this answer."""
        pull = {'number': 7, 'url': URL, 'baseRefName': 'main', 'headRefName': 'feature/x', 'headRefOid': self.tip,
                'mergeCommit': None, 'isCrossRepository': False, **answer}
        script = self.bin / 'gh'
        script.write_text(f"#!/bin/sh\necho \"$@\" >> '{self.bin}/calls'\ncat <<'E'\n{json.dumps(pull)}\nE\nexit {code}\n")
        script.chmod(0o755)

    def merged(self, **more):
        self.gh({'state': 'MERGED', 'mergeCommit': {'oid': self.git('rev-parse', 'main')}, **more})

    def hook(self, event, session='s', **payload):
        payload = {'hook_event_name': event, 'session_id': session, 'cwd': str(self.root), **payload}
        p = subprocess.run([sys.executable, str(GUARD)], input=json.dumps(payload), capture_output=True, text=True,
                           env={**os.environ, 'CLAUDE_PROJECT_DIR': str(self.project), 'PATH': f'{self.bin}{os.pathsep}{os.environ["PATH"]}'})
        said = json.loads(p.stdout)['hookSpecificOutput']['additionalContext'] if p.stdout else ''
        return p.returncode, said, p.stderr

    def bash(self, command, stdout='', event='PostToolUse', **more):
        return self.hook(event, tool_name='Bash', tool_input={'command': command}, tool_response={'stdout': stdout}, **more)

    def create(self):
        return self.bash('gh pr create --title x --body y', f'Creating...\n{URL}\n')

    def test_an_opened_pull_request_asks_the_one_question(self):
        code, said, _ = self.create()
        self.assertEqual(0, code)
        for part in (URL, 'ONE question', 'already covered the merge', 'merge', 'update main', 'clean up', 'archive', 'kimeria-finish', "without the author's yes"):
            self.assertIn(part, said)

    def test_a_pull_request_that_did_not_open_or_is_not_ours_asks_nothing(self):
        self.assertEqual('', self.bash('gh pr create', 'error')[1])
        self.assertEqual('', self.bash('gh pr create', 'https://github.com/o/other/pull/7')[1])
        self.assertEqual('', self.bash("echo 'gh pr create'", URL)[1])

    def test_a_merge_hands_over_what_is_left(self):
        self.merged()
        for event in ('PostToolUse', 'PostToolUseFailure'):  # gh fails after merging when it cannot delete the branch
            _, said, _ = self.bash('gh pr merge 7 --squash', event=event)
            self.assertIn('is merged', said)
            self.assertIn(str(self.side), said)
            self.assertIn('the local branch `feature/x`', said)
            self.assertNotIn('main` does not', said)

    def test_a_merge_is_not_announced_again_with_the_next_message(self):
        self.merged()
        self.bash('gh pr merge 7')
        self.assertEqual('', self.hook('UserPromptSubmit')[1])

    def test_the_place_of_the_branch_is_told_apart(self):
        self.merged()
        self.assertNotIn('where this session runs', self.bash('gh pr merge 7')[1])
        self.project = self.side  # also after a `cd` to the main checkout
        self.assertIn('where this session runs', self.bash('gh pr merge 7')[1])
        self.git('worktree', 'remove', str(self.side))
        self.git('switch', '-q', 'feature/x')
        self.assertIn('the main checkout', self.bash('gh pr merge 7')[1])

    def test_a_redirection_is_not_the_pull_request(self):
        self.merged()
        for tail in ('2>&1', '> out.txt', '2>&1 | tail -1'):
            self.bash(f'gh pr merge --squash {tail}')
            self.assertTrue((self.bin / 'calls').read_text().splitlines()[-1].startswith('pr view --json'), tail)

    def test_outside_a_repository_it_is_silent(self):
        with tempfile.TemporaryDirectory() as other:
            for where in (other, other + '/gone'):
                for event in ('UserPromptSubmit', 'Stop'):
                    self.assertEqual((0, '', ''), self.hook(event, cwd=where))
                self.assertEqual((0, '', ''), self.bash('gh pr create', URL, cwd=where))

    def test_a_merge_that_did_not_happen_hands_over_nothing(self):
        self.assertEqual('', self.bash('gh pr merge 7 --squash --auto')[1])
        self.gh({}, code=1)
        self.assertIn('could not read', self.bash('gh pr merge 7 --squash')[1])

    def test_a_main_without_the_merge_is_named(self):
        self.merged(mergeCommit={'oid': '1' * 40})
        self.assertIn('main` does not have the merge commit', self.bash('gh pr merge 7')[1])

    def test_a_branch_with_unmerged_commits_is_kept(self):
        self.merged()
        self.commit('c', self.side)
        _, said, _ = self.bash('gh pr merge 7')
        self.assertIn('KEEP the branch `feature/x`', said)
        self.assertNotIn('the local branch', said)

    def test_a_forks_branch_is_not_mistaken_for_ours(self):
        self.merged(isCrossRepository=True)
        self.assertNotIn('feature/x', self.bash('gh pr merge 7')[1])

    def test_a_merge_made_elsewhere_is_told_with_the_next_message_once(self):
        self.create()
        self.assertEqual('', self.hook('UserPromptSubmit')[1])
        self.merged()
        self.assertIn(URL, self.hook('UserPromptSubmit')[1])
        self.assertEqual('', self.hook('UserPromptSubmit')[1])
        self.assertEqual('', self.hook('UserPromptSubmit', session='other')[1])

    def test_a_closed_pull_request_is_forgotten(self):
        self.create()
        self.gh({'state': 'CLOSED'})
        self.hook('UserPromptSubmit')
        calls = (self.bin / 'calls').read_text()
        self.assertEqual('', self.hook('UserPromptSubmit')[1])
        self.assertEqual(calls, (self.bin / 'calls').read_text())

    def test_the_turn_is_held_once_while_something_is_left(self):
        self.merged()
        self.bash('gh pr merge 7')
        self.assertEqual(0, self.hook('Stop', stop_hook_active=True)[0])
        code, _, err = self.hook('Stop')
        self.assertEqual(2, code)
        self.assertIn(str(self.side), err)
        self.assertEqual(0, self.hook('Stop')[0])

    def test_the_turn_ends_when_all_is_clean_or_nothing_merged(self):
        self.create()
        self.assertEqual(0, self.hook('Stop')[0])
        self.merged()
        self.bash('gh pr merge 7')
        self.git('worktree', 'remove', str(self.side))
        self.git('branch', '-D', 'feature/x')
        self.assertEqual(0, self.hook('Stop')[0])

    def test_a_subagent_is_left_alone_and_broken_input_never_blocks(self):
        self.assertEqual('', self.bash('gh pr create', URL, agent_id='a1')[1])
        self.assertEqual('', self.bash("gh pr create 'oops", URL)[1])
        p = subprocess.run([sys.executable, str(GUARD)], input='{', capture_output=True, text=True)
        self.assertEqual(1, p.returncode)

    def test_the_settings_wire_every_moment(self):
        hooks = json.loads(SETTINGS.read_text())['hooks']
        wired = {(event, group.get('matcher', '')) for event, groups in hooks.items() for group in groups
                 if any('finish_guard.py' in h['command'] for h in group['hooks'])}
        self.assertEqual({('PostToolUse', 'Bash'), ('PostToolUseFailure', 'Bash'), ('UserPromptSubmit', ''), ('Stop', '')}, wired)


if __name__ == '__main__':
    unittest.main()
