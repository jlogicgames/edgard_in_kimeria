#!/usr/bin/env python3
"""Reject a change that adds copied code to core/src/main (docs/DEVELOPMENT.md, "The copy gate", D292).

Counts TOKENS, not lines, so formatting cannot move the number, that stand in a run of WINDOW tokens found at least
twice. Names are compared by their shape inside the run (a copy with other names still matches), numbers, strings and
UPPER_CASE constants all look alike (a copy with other numbers still matches). Not counted: comments, annotations,
package and import lines, `static final` fields, and rows that repeat back to back (a table counts as one row, so a new
row is free).

The limit is a count, not a share: removing other code raises a share but never this count, and moving or renaming a
file changes nothing. A run fails when the count is over LIMIT, over the count of the same tree at --base (so code
removed and not yet taken off LIMIT cannot be spent on a new copy), or when LIMIT itself was raised against --base.
It does not see the same statements in another order, a copy shorter than WINDOW tokens or one edited every few
tokens, and a change that removes as much copied code as it adds passes.
"""
import argparse
import collections
import hashlib
from pathlib import Path
import re
import subprocess
import sys

import git_base

ROOT = Path(__file__).resolve().parents[1]
SOURCE = 'core/src/main/java'
SELF = 'tools/check_copies.py'

WINDOW = 50
# The count of this tool (`--list`) at origin/main 0ec6b09d (#1073, the last of the six packages of #977 that removed
# copies), measured 2026-12-16. It only goes down: after a change that removes copied code, write the printed count here.
LIMIT = 22118
MEASURED_AT = '0ec6b09d'
# A copy that is kept: fingerprint (printed with the failure) -> (number of places, what each of them carries that one
# place could not). The copy stops counting while it stands in no more places than that; one more place counts them all.
ALLOWED = {}

TOKEN = re.compile(r'//[^\n]*|/\*[\s\S]*?\*/|"""[\s\S]*?"""|"(?:\\.|[^"\\\n])*"|\'(?:\\.|[^\'\\])*\''
                   r'|(?:\d[\w.]*|\.\d\w*)|[A-Za-z_$][\w$]*|->|::|[-+*/%&|^=!<>]=|&&|\|\||\+\+|--|@\w+|\S')
KEYWORDS = frozenset(
    'abstract boolean break byte case catch char class continue default do double else enum extends final finally float'
    ' for if implements import instanceof int interface long new null package private protected public record return'
    ' short static super switch synchronized this throw throws try var void volatile while true false yield'.split())
NAME = None  # the shape of a lower-case name: it is compared by where the same name stood before, inside the run


def shape(token):
    """'#' for any literal or constant, the token itself for a keyword or a mark, NAME for any other name."""
    first = token[0]
    if first in '"\'' or first.isdigit() or (first == '.' and len(token) > 1):
        return '#'
    if token in KEYWORDS or not (first.isalpha() or first in '_$'):
        return token
    return '#' if len(token) > 1 and token.isupper() else NAME


def lex(source):
    """(token, offset) pairs without comments and annotations."""
    for match in TOKEN.finditer(source):
        token = match[0]
        if not token.startswith(('//', '/*', '@')):
            yield token, match.start()


def field_end(tokens, start):
    """The index of the ';' that ends the `static final` field starting at `start`, or None when it is not a field."""
    depth, initialised = 0, False
    for i in range(start, len(tokens)):
        token = tokens[i][0]
        if token == '=' and depth == 0:
            initialised = True
        if token in ('(', '{', '['):
            if token == '{' and not initialised:
                return None
            depth += 1
        elif token in (')', '}', ']'):
            depth -= 1
        elif token == ';' and depth == 0:
            return i
    return None


def code_tokens(source):
    """The tokens that can be a copy: imports, constant fields and back-to-back repeated rows are left out."""
    tokens = list(lex(source))
    kept, shapes = [], []
    i = 0
    while i < len(tokens):
        token = tokens[i][0]
        if token in ('import', 'package'):
            while tokens[i][0] != ';':
                i += 1
            i += 1
            continue
        if token in ('static', 'final') and i + 1 < len(tokens) and tokens[i + 1][0] in ('static', 'final'):
            end = field_end(tokens, i)
            if end is not None:
                i = end + 1
                continue
        kept.append(tokens[i])
        s = shape(token)
        shapes.append('n' if s is NAME else s)
        if token in (';', ',', '}'):
            drop_repeated_row(kept, shapes)
        i += 1
    return kept


def drop_repeated_row(kept, shapes):
    """Removes the last row when it has the shape of the row just before it. A row is shorter than WINDOW, so a copy
    long enough to count on its own is never removed."""
    for size in range(2, min(WINDOW, len(shapes) // 2 + 1)):
        if shapes[-1 - size] == shapes[-1] and shapes[-size:] == shapes[-2 * size:-size]:
            del kept[-size:]
            del shapes[-size:]
            return


def window_keys(tokens):
    """One key per run of WINDOW tokens: equal keys mean the runs match with names renamed consistently."""
    shapes = [shape(token) for token, _ in tokens]
    back = [0] * len(tokens)
    last = {}
    for i, (token, _) in enumerate(tokens):
        if shapes[i] is NAME:
            back[i] = i - last.get(token, -10 ** 9)
            last[token] = i
    # A name that did not stand earlier inside this run is 0, whatever it did before the run.
    return [tuple(shapes[j] if shapes[j] is not NAME else (back[j] if back[j] <= j - i else 0)
                  for j in range(i, i + WINDOW))
            for i in range(len(tokens) - WINDOW + 1)]


class File:
    def __init__(self, path, source):
        self.path = path
        self.source = source
        self.tokens = code_tokens(source)
        self.keys = window_keys(self.tokens)

    def line(self, token_index):
        return self.source.count('\n', 0, self.tokens[token_index][1]) + 1


def fingerprint(keys):
    return hashlib.sha1(repr(keys).encode()).hexdigest()[:10]


class Scan:
    """The copies of one tree. `count` is the number of tokens inside them."""

    def __init__(self, sources, allowed=None):
        self.files = [File(path, sources[path]) for path in sorted(sources)]
        places = collections.defaultdict(list)
        for f, file in enumerate(self.files):
            for i, key in enumerate(file.keys):
                places[key].append((f, i))
        self.groups = {}
        for key, found in places.items():
            if len(found) < 2:
                continue
            apart = []  # a run that overlaps itself in one file is not two places
            for f, i in found:
                if not apart or apart[-1][0] != f or i >= apart[-1][1] + WINDOW:
                    apart.append((f, i))
            if len(apart) > 1:
                self.groups[key] = apart
        if allowed:
            for key in [k for k, print_of in self.allowed_keys(allowed) if len(self.groups[k]) <= allowed[print_of][0]]:
                self.groups.pop(key, None)
        self.count = sum(length for _, _, length in self.regions(self.groups))

    def allowed_keys(self, allowed):
        """(key, fingerprint) for every run of every pair whose fingerprint is allowed."""
        found = {}
        for _, print_of, (f, start, length), _ in self.pairs():
            if print_of in allowed:
                for key in self.files[f].keys[start:start + length - WINDOW + 1]:
                    found[key] = print_of
        return found.items()

    def regions(self, keys):
        """Maximal stretches (file, first token, length) covered by the runs of these keys."""
        starts = sorted(place for key in keys if key in self.groups for place in self.groups[key])
        regions = []
        for f, i in starts:
            if regions and regions[-1][0] == f and i <= regions[-1][1] + regions[-1][2]:
                regions[-1][2] = max(regions[-1][2], i + WINDOW - regions[-1][1])
            else:
                regions.append([f, i, WINDOW])
        return [tuple(region) for region in regions]

    def added(self, base):
        """Keys that are found at more places than in `base`, whatever file they were in there."""
        return {key for key, found in self.groups.items() if len(found) > len(base.groups.get(key, ()))}

    def pairs(self, changed=()):
        """(tokens, fingerprint, place, other place) for every two places that match, longest first. A place is
        (file, first token, length); the first of a pair is in a file of `changed` when one of them is."""
        offsets = collections.defaultdict(list)
        for key in self.groups:
            found = sorted(self.groups[key], key=lambda p: (self.files[p[0]].path not in changed, p))
            first = found[0]
            for other in found[1:]:
                offsets[first[0], other[0], other[1] - first[1]].append(first[1])
        pairs = []
        for (a, b, shift), starts in offsets.items():
            starts.sort()
            begin = previous = starts[0]
            for i in starts[1:] + [None]:
                if i is None or i > previous + WINDOW:
                    length = previous + WINDOW - begin
                    print_of = fingerprint(self.files[a].keys[begin:begin + length - WINDOW + 1])
                    pairs.append((length, print_of, (a, begin, length), (b, begin + shift, length)))
                    begin = i
                previous = i
        return sorted(pairs, key=lambda p: (-p[0], p[2], p[3]))

    def where(self, place):
        f, start, length = place
        file = self.files[f]
        return f'{file.path}:{file.line(start)}-{file.line(start + length - 1)}'


def working_sources(root):
    return {p.relative_to(root).as_posix(): p.read_text(encoding='utf-8') for p in (root / SOURCE).rglob('*.java')}


def sources_at(root, commit):
    """The Java sources of a commit, read with one git process."""
    names = [n for n in git_base.git(root, 'ls-tree', '-r', '--name-only', commit, '--', SOURCE).splitlines()
             if n.endswith('.java')]
    request = ''.join(f'{commit}:{name}\n' for name in names).encode()
    out = subprocess.run(['git', '-C', str(root), 'cat-file', '--batch'], input=request, capture_output=True,
                         check=True).stdout
    sources, at = {}, 0
    for name in names:
        header_end = out.index(b'\n', at)
        size = int(out[at:header_end].split()[-1])
        sources[name] = out[header_end + 1:header_end + 1 + size].decode('utf-8')
        at = header_end + size + 2
    return sources


def limit_at(root, commit):
    """LIMIT as the gate held it at a commit, or None before the gate existed."""
    try:
        source = git_base.git(root, 'show', f'{commit}:{SELF}')
    except subprocess.CalledProcessError:
        return None
    match = re.search(r'^LIMIT = (\d+)$', source, re.MULTILINE)
    return int(match[1]) if match else None


HOW_TO_FIX = ('Move what the two places share into one method or base class and call it from both. If they are only '
              'alike in shape and one place could not carry both, add the fingerprint to ALLOWED in ' + SELF +
              ' with a reason that says what each place carries. Do not raise LIMIT.')


def judge(sources, base_sources, limit, base_limit=None, allowed=None):
    """(count, lines to print on failure). `base_sources` is None when there is no base to compare with."""
    allowed = ALLOWED if allowed is None else allowed
    scan = Scan(sources, allowed)
    base = None
    if base_sources is not None and base_sources != sources:
        base = Scan(base_sources, allowed)
    ceiling = limit if base is None else min(limit, base.count)
    problems = []
    if base_limit is not None and limit > base_limit:
        problems.append(f'LIMIT was raised from {base_limit} to {limit}: it only goes down.')
    if scan.count > ceiling:
        was = f'{base.count} at the base, ' if base is not None else ''
        problems.append(f'{scan.count} tokens stand in copied code ({was}LIMIT {limit}): '
                        f'{scan.count - ceiling} more than allowed.')
        keys = scan.added(base) if base is not None else set()
        changed = {p for p, s in sources.items() if base_sources is None or base_sources.get(p) != s}
        pairs = scan.pairs(changed)
        new = [p for p in pairs if any(k in keys for k in scan.files[p[2][0]].keys[p[2][1]:p[2][1] + p[0] - WINDOW + 1])]
        problems.append('New copies:' if new else 'The longest copies (no base to tell which are new):')
        for length, print_of, first, second in (new or pairs)[:8]:
            problems.append(f'  {scan.where(first)}\n  matches {scan.where(second)} '
                            f'({length} tokens, fingerprint {print_of})')
        problems.append(HOW_TO_FIX)
    return scan.count, problems


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__.split('\n')[0])
    parser.add_argument('--root', type=Path, default=ROOT)
    parser.add_argument('--base', default=git_base.AUTO, help='commit to compare with (default: see git_base.py)')
    parser.add_argument('--list', type=int, metavar='N', help='print the count and the N longest copies, and pass')
    args = parser.parse_args(argv)
    sources = working_sources(args.root)
    if not sources:
        print(f'check_copies: no Java sources under {args.root / SOURCE}', file=sys.stderr)
        return 2
    if args.list is not None:
        scan = Scan(sources, ALLOWED)
        total = sum(len(f.tokens) for f in scan.files)
        print(f'{scan.count} of {total} tokens stand in copied code ({len(scan.files)} files)')
        for length, print_of, first, second in scan.pairs()[:args.list]:
            print(f'{length:5d} {print_of} {scan.where(first)} = {scan.where(second)}')
        return 0
    try:
        commit = git_base.resolve(args.root, args.base, 'check_copies')
        base_sources, base_limit = sources_at(args.root, commit), limit_at(args.root, commit)
    except (subprocess.CalledProcessError, OSError) as error:
        print(f'check_copies: cannot read the base from git, only LIMIT is checked: {error}', file=sys.stderr)
        base_sources, base_limit = None, None
    count, problems = judge(sources, base_sources, LIMIT, base_limit)
    if problems:
        print('check_copies: FAILED\n' + '\n'.join(problems), file=sys.stderr)
        return 1
    lower = f'; LIMIT can go down to {count}' if count < LIMIT else ''
    print(f'check_copies: {count} tokens in copied code, limit {LIMIT}{lower}')
    return 0


if __name__ == '__main__':
    sys.exit(main())
