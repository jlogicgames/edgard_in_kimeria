#!/usr/bin/env python3
"""Write core/test-times.txt, the per-class run times that balance the CI test shards (docs/DEVELOPMENT.md, "Tests in CI: shards").

Reads the JUnit XML reports of Gradle runs (core/build/test-results/test/TEST-*.xml by default: the `test` task only, never sweepTest or allocationTest), sums the time of each
top-level class (nested classes count towards their outer class), and writes one `fully.qualified.Class seconds` line per
class, slowest first. Times from several runs of one class are averaged, so pass reports of a full run (or the shards of
one). Classes using AllocationProbe never appear: they run in allocationTest, not in a shard.

  python3 tools/test_times.py                 # reports from core/build/test-results/test
  python3 tools/test_times.py DIR [DIR ...]   # other report directories
  python3 tools/test_times.py --simulate 6    # print the shard loads the table gives for N shards
"""
import argparse
from pathlib import Path
import sys
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
TABLE = ROOT / 'core' / 'test-times.txt'
TEST_SRC = ROOT / 'core' / 'src' / 'test' / 'java'
HEADER = ('# Seconds per test class, measured; balances -PtestShard=i/N (tools/test_times.py rewrites it from the XML reports).\n'
          '# A class missing here is still run: it goes to shard hash(name) mod N.\n')


def outer(name):
    return name.split('$', 1)[0]


def read_reports(dirs):
    """Return {class: seconds}, summing a class's cases and averaging the reports that name it."""
    runs = {}
    for d in dirs:
        for f in sorted(Path(d).rglob('TEST-*.xml')):
            root = ET.parse(f).getroot()
            suites = [root] if root.tag == 'testsuite' else root.iter('testsuite')
            for s in suites:
                name = outer(s.get('name') or '')
                if name:
                    runs.setdefault(name, {}).setdefault(str(f.parent), 0.0)
                    runs[name][str(f.parent)] += float(s.get('time') or 0)
    return {c: sum(v.values()) / len(v) for c, v in runs.items()}


def allocation_classes():
    names = set()
    for f in TEST_SRC.rglob('*Test.java'):
        if 'AllocationProbe' in f.read_text(encoding='utf-8'):
            names.add('.'.join(f.relative_to(TEST_SRC).with_suffix('').parts))
    return names


def format_table(times):
    rows = sorted(times.items(), key=lambda kv: (-kv[1], kv[0]))
    return HEADER + ''.join(f'{c} {t:.1f}\n' for c, t in rows)


def parse_table(text):
    out = {}
    for line in text.splitlines():
        line = line.strip()
        if line and not line.startswith('#'):
            name, secs = line.split()
            out[name] = float(secs)
    return out


def assign(classes, times, n):
    """The same rule as shardAssignment in core/build.gradle.kts: greedy by time, the unknown by Java's String.hashCode."""
    loads = [0.0] * n
    shard = {}
    for c in sorted((c for c in classes if c in times), key=lambda c: (-times[c], c)):
        i = min(range(n), key=lambda k: (loads[k], k))
        loads[i] += times[c]
        shard[c] = i
    for c in classes:
        if c not in times:
            shard[c] = java_hash(c) % n
    return shard


def java_hash(s):
    h = 0
    for ch in s:
        h = (31 * h + ord(ch)) & 0xFFFFFFFF
    return h - (1 << 32) if h >= 1 << 31 else h


def main(argv=None):
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    p.add_argument('dirs', nargs='*', default=[str(ROOT / 'core' / 'build' / 'test-results' / 'test')])
    p.add_argument('--simulate', type=int, metavar='N', help='print the load of each of N shards from the current table')
    p.add_argument('--output', default=str(TABLE))
    a = p.parse_args(argv)
    if a.simulate:
        times = parse_table(Path(a.output).read_text())
        shard = assign(sorted(times), times, a.simulate)
        for i in range(a.simulate):
            load = sum(t for c, t in times.items() if shard[c] == i)
            print(f'shard {i + 1}/{a.simulate}: {load:7.1f} s')
        return 0
    times = read_reports(a.dirs)
    for c in allocation_classes():
        times.pop(c, None)
    if not times:
        print('no TEST-*.xml reports found in ' + ', '.join(a.dirs), file=sys.stderr)
        return 1
    Path(a.output).write_text(format_table(times))
    print(f'{len(times)} classes, {sum(times.values()):.0f} s, written to {a.output}')
    return 0


if __name__ == '__main__':
    sys.exit(main())
