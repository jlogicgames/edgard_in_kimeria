#!/usr/bin/env python3
"""Behavioural checks for the copy gate: what it rejects, what it lets through and the limits it states."""
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest
import check_copies as gate

FOLDER = 'core/src/main/java/com/jlogicsoftware/kimeria/'
METHOD = '''
    void %(name)s(float dt) {
        %(clock)s += dt * %(speed)s;
        if (%(clock)s < WARNING) return;
        for (int i = 0; i < blocks.size; i++) {
            Block block = blocks.get(i);
            if (!block.isActive() || block.isSand()) continue;
            if (block.x > position.x + %(reach)s) continue;
            position.y = Math.min(position.y, block.y - size.y);
            effects.dust(position.x, position.y, %(speed)s);
        }
    }
'''


def method(name='fall', clock='clock', speed='2f', reach='8f'):
    return METHOD % dict(name=name, clock=clock, speed=speed, reach=reach)


def java(name, *members):
    return 'class %s {\n%s\n}\n' % (name, '\n'.join(members))


def tree(**classes):
    return {f'{FOLDER}{name}.java': source for name, source in classes.items()}


def count(sources, allowed=None):
    return gate.Scan(sources, allowed).count


BEETLE = java('Beetle', method())
ONE = tree(Beetle=BEETLE)
TWO = tree(Beetle=BEETLE, Wolf=java('Wolf', method()))


class CopyCountTest(unittest.TestCase):
    def test_one_method_alone_is_no_copy_and_two_are(self):
        self.assertEqual(0, count(ONE))
        self.assertGreater(count(TWO), 2 * gate.WINDOW)

    def test_other_names_and_numbers_are_still_a_copy(self):
        renamed = tree(Beetle=BEETLE, Wolf=java('Wolf', method('drop', 'elapsed', '7.5f', '3f')))
        self.assertEqual(count(TWO), count(renamed))

    def test_a_whole_small_class_copied_is_a_copy(self):
        self.assertGreater(count(tree(Beetle=BEETLE, Twin=BEETLE.replace('class Beetle', 'class Twin'))), 0)

    def test_formatting_and_comments_do_not_move_the_count(self):
        flat = ' '.join(line.strip() for line in method().splitlines())
        self.assertEqual(count(TWO), count(tree(Beetle=BEETLE, Wolf=java('Wolf', '/** Falls. */', flat))))

    def test_imports_and_constant_tables_do_not_count(self):
        table = 'private static final float[] ROWS = {' + ', '.join(['1f, 2f'] * 60) + '};\n'
        imports = ''.join(f'import com.badlogic.gdx.Class{i};\n' for i in range(40))
        self.assertEqual(0, count(tree(A=imports + java('A', table), B=imports + java('B', table))))

    def test_a_row_repeated_back_to_back_counts_once(self):
        def rows(n):
            return java('Msg', 'void load() {' + ''.join(f'put("key{i}", value{i}, {i});\n' for i in range(n)) + '}')
        self.assertEqual(0, count(tree(Msg=rows(40))))
        self.assertEqual(0, count(tree(Msg=rows(41))))

    def test_a_long_method_pasted_twice_in_a_row_still_counts(self):
        self.assertGreater(count(tree(Beetle=java('Beetle', method(), method()))), 0)

    def test_moving_or_renaming_a_file_changes_nothing(self):
        moved = {path.replace('Wolf', 'enemy/Dog'): source for path, source in TWO.items()}
        self.assertEqual(count(TWO), count(moved))


class JudgeTest(unittest.TestCase):
    def test_a_new_copy_fails_and_names_both_places_and_the_way_out(self):
        _, problems = gate.judge(TWO, ONE, limit=0, allowed={})
        text = '\n'.join(problems)
        self.assertIn('New copies:', text)
        self.assertIn(f'{FOLDER}Wolf.java:1-15\n  matches {FOLDER}Beetle.java:1-15', text)
        self.assertIn('call it from both', text)
        self.assertIn('Do not raise LIMIT', text)

    def test_copies_already_there_pass_at_their_limit(self):
        self.assertEqual([], gate.judge(TWO, TWO, limit=count(TWO), allowed={})[1])

    def test_removed_code_cannot_be_spent_on_a_new_copy_under_an_unlowered_limit(self):
        self.assertTrue(gate.judge(TWO, ONE, limit=10 ** 6, allowed={})[1])

    def test_removing_code_passes_though_the_share_of_copies_rises(self):
        other = java('Big', 'void run() { ' + 'if (a.b(c) > d) { e = f.g[h] * i; } while (j) k--; ' + '}')
        before = dict(TWO, **tree(Big=other))
        self.assertEqual([], gate.judge(TWO, before, limit=count(before), allowed={})[1])

    def test_over_the_limit_without_a_base_fails(self):
        self.assertIn('no base', '\n'.join(gate.judge(TWO, None, limit=0, allowed={})[1]))

    def test_the_limit_may_not_be_raised(self):
        self.assertIn('LIMIT was raised', gate.judge(ONE, ONE, limit=11, base_limit=10, allowed={})[1][0])
        self.assertEqual([], gate.judge(ONE, ONE, limit=9, base_limit=10, allowed={})[1])

    def test_an_allowed_copy_is_free_in_its_places_but_not_in_one_more(self):
        _, problems = gate.judge(TWO, ONE, limit=0, allowed={})
        print_of = '\n'.join(problems).split('fingerprint ')[1].split(')')[0]
        allowed = {print_of: (2, 'test')}
        self.assertEqual(0, count(TWO, allowed))
        three = dict(TWO, **tree(Owl=java('Owl', method())))
        self.assertGreater(count(three, allowed), count(TWO))


class GitBaseTest(unittest.TestCase):
    def test_the_base_is_read_from_git_and_the_command_fails_then_passes(self):
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)

            def git(*args):
                subprocess.run(['git', '-C', folder, '-c', 'user.name=t', '-c', 'user.email=t@t', *args], check=True,
                               capture_output=True)

            def write(sources):
                for path, source in sources.items():
                    (root / path).parent.mkdir(parents=True, exist_ok=True)
                    (root / path).write_text(source, encoding='utf-8')

            def run():
                return subprocess.run([sys.executable, gate.__file__, '--root', folder, '--base', 'HEAD'],
                                      capture_output=True, text=True)

            write(ONE)
            git('init', '-q')
            git('add', '-A')
            git('commit', '-qm', 'base')
            self.assertEqual(ONE, gate.sources_at(root, 'HEAD'))
            self.assertIsNone(gate.limit_at(root, 'HEAD'))
            self.assertEqual(0, run().returncode)
            write(TWO)
            failed = run()
            self.assertEqual(1, failed.returncode)
            self.assertIn('Wolf.java', failed.stderr)


class ShippedTreeTest(unittest.TestCase):
    def test_the_limit_names_the_commit_it_was_measured_on(self):
        source = Path(gate.__file__).read_text(encoding='utf-8')
        self.assertRegex(source, r'# The count of this tool \(`--list`\) at origin/main [0-9a-f]{8} .*\n(#.*\n)*LIMIT = \d+\n')


if __name__ == '__main__':
    unittest.main()
