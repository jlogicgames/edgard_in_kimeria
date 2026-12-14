#!/usr/bin/env python3
"""Checks for tools/test_times.py: report reading, table format and the shard assignment rule."""
from pathlib import Path
import tempfile
import unittest
import test_times as tt


def report(d, name, cases):
    body = ''.join(f'<testcase name="t{i}" classname="{name}" time="{t}"/>' for i, t in enumerate(cases))
    Path(d, f'TEST-{name}.xml').write_text(f'<testsuite name="{name}" time="{sum(cases)}">{body}</testsuite>')


class TestTimesTest(unittest.TestCase):
    def test_nested_classes_count_towards_the_outer_class(self):
        with tempfile.TemporaryDirectory() as d:
            report(d, 'a.B', [1.0, 2.0])
            report(d, 'a.B$Inner', [0.5])
            self.assertEqual({'a.B': 3.5}, tt.read_reports([d]))

    def test_reports_of_several_runs_are_averaged(self):
        with tempfile.TemporaryDirectory() as d1, tempfile.TemporaryDirectory() as d2:
            report(d1, 'a.B', [2.0])
            report(d2, 'a.B', [4.0])
            self.assertEqual({'a.B': 3.0}, tt.read_reports([d1, d2]))

    def test_table_round_trips_slowest_first(self):
        text = tt.format_table({'a.Fast': 0.2, 'a.Slow': 9.0})
        self.assertLess(text.index('a.Slow'), text.index('a.Fast'))
        self.assertEqual({'a.Fast': 0.2, 'a.Slow': 9.0}, tt.parse_table(text))

    def test_assignment_is_balanced_and_complete(self):
        times = {'a.A': 10.0, 'a.B': 6.0, 'a.C': 5.0, 'a.D': 5.0}
        classes = list(times) + ['a.New']
        shard = tt.assign(classes, times, 2)
        self.assertEqual(set(classes), set(shard))
        loads = [sum(t for c, t in times.items() if shard[c] == i) for i in range(2)]
        self.assertEqual([11.0, 15.0], sorted(loads))  # 10+5 | 6+5, longest first to the lightest shard

    def test_unknown_classes_hash_like_java(self):
        self.assertEqual(97, tt.java_hash('a'))
        self.assertEqual(tt.java_hash('Hello'), 69609650)


if __name__ == '__main__':
    unittest.main()
