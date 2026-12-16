#!/usr/bin/env python3
"""Behavioural checks for the copy gate: what it rejects, what it lets through and the limits it states."""
import contextlib
import io
from pathlib import Path
import random
import subprocess
import tempfile
import unittest
from unittest import mock
import check_copies as gate

FOLDER = 'core/src/main/java/com/jlogicsoftware/kimeria/'
METHOD = '''
    void %(name)s(float dt) {
        %(clock)s += dt * %(speed)s;
        if (%(clock)s < %(limit)s) return;
        for (int i = 0; i < blocks.size; i++) {
            Block block = blocks.get(i);
            if (!block.isActive() || block.isSand()) continue;
            if (block.x > position.x + %(reach)s) continue;
            position.y = Math.min(position.y, block.y - %(limit2)s);
            effects.dust(position.x, position.y, %(speed)s);
        }
    }
'''


def method(name='fall', clock='clock', speed='2f', reach='8f', limit='WARNING', limit2='WARNING'):
    return METHOD % dict(name=name, clock=clock, speed=speed, reach=reach, limit=limit, limit2=limit2)


def java(name, *members):
    return 'class %s {\n%s\n}\n' % (name, '\n'.join(members))


def tree(**classes):
    return {f'{FOLDER}{name}.java': source for name, source in classes.items()}


def count(sources, allowed=None):
    return gate.Scan(sources, allowed).count


def marks(n, seed=1):
    """`n` tokens that repeat nowhere inside themselves and hold no row end."""
    return random.Random(seed).choices('+ - * / % & ^ ! ? : < > ~ .'.split(), k=n)


def shared(n):
    """Two files that have exactly `n` tokens in a row in common."""
    run = marks(n)
    return tree(A=' '.join(['if', *run, 'for']), B=' '.join(['do', *run, 'new']))


BEETLE = java('Beetle', method())
ONE = tree(Beetle=BEETLE)
TWO = tree(Beetle=BEETLE, Wolf=java('Wolf', method()))


class CopyCountTest(unittest.TestCase):
    def test_a_run_counts_from_fifty_tokens_and_in_every_place(self):
        self.assertEqual(0, count(shared(49)))
        self.assertEqual(100, count(shared(50)))
        self.assertEqual(102, count(shared(51)))

    def test_a_run_that_overlaps_itself_is_not_two_places(self):
        self.assertEqual(0, count(tree(A=' '.join('+-*/' * 20))))

    def test_one_method_alone_is_no_copy_and_two_are(self):
        self.assertEqual(0, count(ONE))
        self.assertGreater(count(TWO), 2 * gate.WINDOW)

    def test_other_names_numbers_and_constants_are_still_a_copy(self):
        renamed = tree(Beetle=BEETLE, Wolf=java('Wolf', method('drop', 'elapsed', '7.5f', '3f', 'SLOW', 'FAST')))
        self.assertEqual(count(TWO), count(renamed))

    def test_constants_need_not_be_renamed_consistently(self):
        self.assertGreater(count(tree(A=' '.join(f'ONE {m}' for m in marks(40)),
                                      B=' '.join(f'C{i} {m}' for i, m in enumerate(marks(40))))), 0)

    def test_names_have_to_be_renamed_consistently(self):
        def names(pick):
            return ' '.join(f'{pick(i)} {m}' for i, m in enumerate(marks(40)))
        repeated = tree(A=names(lambda i: 'ab'[i % 2]), B=names(lambda i: 'pq'[i % 2]))
        self.assertGreater(count(repeated), 0)
        self.assertEqual(0, count(tree(A=names(lambda i: 'ab'[i % 2]), B=names(lambda i: f'v{i}'))))

    def test_a_whole_small_class_copied_is_a_copy(self):
        self.assertGreater(count(tree(Beetle=BEETLE, Twin=BEETLE.replace('class Beetle', 'class Twin'))), 0)

    def test_formatting_comments_and_annotations_do_not_move_the_count(self):
        flat = ' '.join(line.strip() for line in method().splitlines())
        dressed = java('Wolf', '/** Falls. */', '// down', flat.replace('for (', '@Deprecated for ('))
        self.assertEqual(count(TWO), count(tree(Beetle=BEETLE, Wolf=dressed)))

    def test_import_and_package_lines_do_not_count(self):
        lines = 'package a.b;\n' + ''.join(f'import {".".join("abcdefg"[:random.Random(i).randint(2, 7)])};\n'
                                           for i in range(60))
        self.assertEqual(0, count(tree(A=lines + 'class A {}', B=lines + 'interface B {}')))

    def test_constant_tables_do_not_count_with_any_modifiers(self):
        for modifiers in ('public static final', 'private static final', 'protected final static', 'static final'):
            rows = ''.join(f'    {modifiers} int ROW_{i} = {i};\n' for i in range(60))
            self.assertEqual(0, count(tree(A=java('A', rows), B=java('B', rows))), modifiers)
        mixed = ''.join(f'static final int R{i} = {" ".join(f"1 {m}" for m in marks(12, seed=i))} 1;\n' for i in range(9))
        self.assertEqual(0, count(tree(A=java('A', mixed), B=java('B', mixed))))

    def test_a_constant_takes_only_its_own_modifiers_away(self):
        code = [token for token, _ in gate.code_tokens(method())]
        for constant in ('private static final int A = 1;', 'static final int A = 1;'):
            self.assertEqual(code, [token for token, _ in gate.code_tokens(method() + constant)], constant)

    def test_a_static_final_method_is_code_and_counts(self):
        member = method().replace('void', 'static final void') + 'int tail;'
        self.assertGreater(count(tree(A=java('A', member), B=java('B', member))), 2 * gate.WINDOW)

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

    def test_the_last_of_many_files_is_read(self):
        many = {f'F{i}': java(f'F{i}') for i in range(8)}
        self.assertEqual(count(TWO), count(tree(**many, Y=BEETLE, Z=BEETLE.replace('Beetle', 'Wolf'))))


class JudgeTest(unittest.TestCase):
    def judge(self, sources, base, limit=10 ** 6, **more):
        return '\n'.join(gate.judge(sources, base, limit, allowed={}, **more)[1])

    def test_a_new_copy_fails_and_names_both_places_and_the_way_out(self):
        text = self.judge(TWO, ONE)
        self.assertIn('New copies:', text)
        self.assertIn(f'{FOLDER}Wolf.java:1-15\n  matches {FOLDER}Beetle.java:1-15', text)
        self.assertIn('shared helper', text)
        self.assertIn('Do not raise LIMIT', text)

    def test_one_token_more_than_the_base_fails(self):
        self.assertIn('adds 2.', self.judge(shared(51), shared(50)))

    def test_a_base_over_the_limit_fails_only_what_adds_and_names_its_own_places(self):
        other = java('Far', method().replace('dust', 'spark').replace('continue', 'break'))
        main = dict(TWO, **tree(Far=other, Away=other.replace('Far', 'Away')))
        self.assertEqual('', self.judge(main, main, limit=0))
        self.assertEqual('', self.judge(dict(main, **tree(Note=java('Note'))), main, limit=0))
        text = self.judge(dict(main, **tree(Owl=java('Owl', method()))), main, limit=0)
        self.assertIn('The base is over LIMIT 0 already', text)
        pairs = text.split('New copies:\n')[1].splitlines()[:-1]
        self.assertTrue(all('Owl.java' in first for first in pairs[::2]), pairs)

    def test_places_that_were_already_there_are_not_listed_as_new(self):
        other = java('Far', '{ ' + ' '.join(marks(80, seed=7)) + ' }')
        before = tree(Far=other, Away=other, Beetle=BEETLE)
        text = self.judge(dict(before, **tree(Wolf=java('Wolf', method()), Far=other + '//')), before)
        self.assertNotIn('Away.java', text)

    def test_a_rise_without_a_new_run_shows_only_the_changed_files(self):
        run = marks(70)
        far = ' '.join(['{', *marks(60, seed=7), '}'])
        before = tree(F=' '.join(run), G=' '.join(run[:50]), H=' '.join(run[20:]), Far=far, Away=far)
        text = self.judge(dict(before, **tree(F=' '.join([*run[:50], 'if', *run[20:]]))), before)
        self.assertIn('The copies in these files:', text)
        self.assertIn(f'{FOLDER}F.java', text)
        self.assertNotIn('Far.java', text)

    def test_removing_code_passes_though_the_share_of_copies_rises(self):
        other = java('Big', 'void run() { ' + 'if (a.b(c) > d) { e = f.g[h] * i; } while (j) k--; ' + '}')
        self.assertEqual('', self.judge(TWO, dict(TWO, **tree(Big=other))))

    def test_without_a_base_the_limit_holds_and_the_cause_is_named(self):
        self.assertEqual('', self.judge(TWO, None, limit=count(TWO)))
        self.assertIn('no origin/main', self.judge(TWO, None, limit=count(TWO) - 1))

    def test_the_limit_may_not_be_raised(self):
        self.assertIn('LIMIT was raised', self.judge(ONE, ONE, limit=11, base_limit=10))
        self.assertEqual('', self.judge(ONE, ONE, limit=9, base_limit=10))

    def test_an_allowed_copy_is_free_in_its_places_but_not_in_one_more(self):
        print_of = self.judge(TWO, ONE).split('fingerprint ')[1].split(')')[0]
        allowed = {print_of: (2, 'test')}
        self.assertEqual(0, count(TWO, allowed))
        three = dict(TWO, **tree(Owl=java('Owl', method())))
        self.assertGreater(count(three, allowed), count(TWO))


class CommandTest(unittest.TestCase):
    def setUp(self):
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.root = Path(folder.name)
        self.git('init', '-q', '-b', 'work')
        self.write(tree(**{'entity/enemy/Beetle': BEETLE}))
        self.commit()

    def git(self, *args):
        subprocess.run(['git', '-C', str(self.root), '-c', 'user.name=t', '-c', 'user.email=t@t', *args], check=True,
                       capture_output=True)

    def write(self, sources):
        for path, source in sources.items():
            (self.root / path).parent.mkdir(parents=True, exist_ok=True)
            (self.root / path).write_text(source, encoding='utf-8')

    def commit(self, message='x'):
        self.git('add', '-A')
        self.git('commit', '-qm', message)

    def run_gate(self, *args, limit=10 ** 6):
        out = io.StringIO()
        with mock.patch.object(gate, 'LIMIT', limit), contextlib.redirect_stdout(out), contextlib.redirect_stderr(out):
            code = gate.main(['--root', str(self.root), *args])
        return code, out.getvalue()

    def add_copy(self):
        self.write(tree(**{'entity/enemy/Wolf': java('Wolf', method())}))

    def test_a_copy_added_on_a_branch_fails_the_command(self):
        self.git('update-ref', 'refs/remotes/origin/main', 'HEAD')
        self.assertEqual(0, self.run_gate()[0])
        self.add_copy()
        self.commit()
        code, text = self.run_gate()
        self.assertEqual(1, code)
        self.assertIn('enemy/Wolf.java:1-15', text)
        self.assertIn('New copies:', text)

    def test_main_over_the_limit_passes_with_a_notice(self):
        self.add_copy()
        self.commit()
        self.git('update-ref', 'refs/remotes/origin/main', 'HEAD')
        code, text = self.run_gate(limit=1)
        self.assertEqual(0, code)
        self.assertIn('NOTICE', text)

    def test_a_base_that_cannot_be_read_fails_loudly(self):
        self.assertEqual(2, self.run_gate('--base', 'nonsense')[0])
        self.git('checkout', '-q', '--orphan', 'apart')
        self.commit('unrelated')
        self.git('update-ref', 'refs/remotes/origin/main', 'work')
        code, text = self.run_gate()
        self.assertEqual(2, code)
        self.assertIn('cannot compare', text)

    def test_without_origin_main_the_limit_holds_even_for_committed_copies(self):
        self.add_copy()
        self.commit()
        self.assertEqual(0, self.run_gate()[0])
        code, text = self.run_gate(limit=0)
        self.assertEqual(1, code)
        self.assertIn('LIMIT alone', text)

    def test_the_limit_of_the_base_is_read_and_may_not_be_raised(self):
        self.assertIsNone(gate.limit_at(self.root, 'HEAD'))
        self.write({gate.SELF: 'LIMIT = 5  # tree: abc\n'})
        self.commit()
        self.assertEqual(5, gate.limit_at(self.root, 'HEAD'))
        code, text = self.run_gate('--base', 'HEAD', limit=6)
        self.assertEqual(1, code)
        self.assertIn('raised from 5 to 6', text)

    def test_a_tree_without_sources_fails(self):
        (self.root / FOLDER / 'entity/enemy/Beetle.java').unlink()
        self.assertEqual(2, self.run_gate()[0])


class ShippedTreeTest(unittest.TestCase):
    def test_the_limit_names_the_tree_it_was_measured_on_on_its_own_line(self):
        source = Path(gate.__file__).read_text(encoding='utf-8')
        self.assertRegex(source, r'\nLIMIT = \d+  # tree: [0-9a-f]{8} .*\n')


if __name__ == '__main__':
    unittest.main()
