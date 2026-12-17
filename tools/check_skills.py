#!/usr/bin/env python3
"""Skills gate (D75, `.agents/skills/README.md`).

Checks that the shared skills and the Claude pointers stay one consistent set:
  S1 every `.agents/skills/<dir>` has a SKILL.md whose frontmatter `name` is the folder name and a description;
  S2 every such folder is listed in the index `.agents/skills/README.md` (an unlisted folder is usually one the Codex
     app's Claude import created from an old pointer name; delete it);
  S3 every `kimeria-*` skill has a Claude pointer `.claude/skills/<same name>/SKILL.md`;
  S4 every Claude pointer names an existing shared skill, has the same name and description, links to it and stays
     thin (at most POINTER_MAX_LINES lines);
  S5 a shared skill is never itself a pointer (the import would have overwritten it);
  S6 everything under `.agents/skills`, `.claude/skills` and `.claude/agents` is English: no Cyrillic (AGENTS.md);
  S7 every Claude agent `.claude/agents/<name>.md` (D298) has that name and a description, a rule in
     `.claude/agent-rules.json` and a mention in AGENTS.md, every rule names an agent, and the shared skills it links exist.
"""
import argparse
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SHARED, CLAUDE, INDEX = '.agents/skills', '.claude/skills', '.agents/skills/README.md'
AGENTS, AGENT_RULES = '.claude/agents', '.claude/agent-rules.json'
AGENT_FIELDS = re.compile(r'\A---\nname: *(?P<name>\S+) *\ndescription: *(?P<description>.+?) *\n(?:\w+: .*\n)+---\n')
POINTER_MAX_LINES = 15
FRONTMATTER = re.compile(r'\A---\nname: *(?P<name>.+?) *\ndescription: *(?P<description>.+?) *\n---\n', re.DOTALL)
# Wording of a pointer, never of a real procedure: the Claude form below and the Codex copy the import writes.
POINTER_WORDS = re.compile(r'Claude Code pointer|pointer for (?:Claude|Codex)|\((?:Claude|Codex) entry point\)')
CYRILLIC = re.compile('[Ѐ-ӿ]')


def frontmatter(path):
    match = FRONTMATTER.match(path.read_text(encoding='utf-8'))
    return (match['name'], match['description']) if match else (None, None)


def check(root):
    issues = []
    shared_dir, claude_dir = root / SHARED, root / CLAUDE
    index = (root / INDEX).read_text(encoding='utf-8') if (root / INDEX).is_file() else ''
    if not index:
        issues.append(f'{INDEX}: missing (the index of every skill)')
    shared = {}
    for folder in sorted(p for p in shared_dir.iterdir() if p.is_dir()):
        skill = folder / 'SKILL.md'
        if not skill.is_file():
            issues.append(f'{SHARED}/{folder.name}: no SKILL.md')
            continue
        name, description = frontmatter(skill)
        if name != folder.name or not description:
            issues.append(f'{SHARED}/{folder.name}/SKILL.md: frontmatter name must be "{folder.name}" with a description, got {name!r}')
        shared[folder.name] = description
        if index and f'[{folder.name}]({folder.name}/SKILL.md)' not in index:
            issues.append(f'{SHARED}/{folder.name}: not listed in {INDEX}; list it, or delete the folder if the Codex Claude '
                          'import created it from an old pointer name')
        if POINTER_WORDS.search(skill.read_text(encoding='utf-8')):
            issues.append(f'{SHARED}/{folder.name}/SKILL.md: is a pointer, not a shared skill (restore it from git)')
    for name in shared:
        if name.startswith('kimeria-') and not (claude_dir / name / 'SKILL.md').is_file():
            issues.append(f'{SHARED}/{name}: no Claude pointer {CLAUDE}/{name}/SKILL.md')
    if claude_dir.is_dir():
        for folder in sorted(p for p in claude_dir.iterdir() if p.is_dir()):
            pointer = folder / 'SKILL.md'
            where = f'{CLAUDE}/{folder.name}/SKILL.md'
            if not pointer.is_file():
                issues.append(f'{CLAUDE}/{folder.name}: no SKILL.md')
                continue
            text = pointer.read_text(encoding='utf-8')
            name, description = frontmatter(pointer)
            if folder.name not in shared:
                issues.append(f'{where}: no shared skill {SHARED}/{folder.name}; a pointer is named like its shared skill')
                continue
            if name != folder.name or description != shared[folder.name]:
                issues.append(f'{where}: name and description must equal the shared skill\'s')
            if f'.agents/skills/{folder.name}/SKILL.md' not in text:
                issues.append(f'{where}: does not link .agents/skills/{folder.name}/SKILL.md')
            if text.count('\n') > POINTER_MAX_LINES:
                issues.append(f'{where}: a pointer stays thin (at most {POINTER_MAX_LINES} lines); move the content to the shared skill')
    issues += check_agents(root)
    for base in (shared_dir, claude_dir, root / AGENTS):
        for file in sorted(base.rglob('*')) if base.is_dir() else ():
            if file.is_file() and file.suffix in ('.md', '.yaml', '.yml') and CYRILLIC.search(file.read_text(encoding='utf-8')):
                issues.append(f'{file.relative_to(root).as_posix()}: not English (AGENTS.md)')
    return issues


def check_agents(root):
    """S7: an agent nobody starts is no agent, and a rule for a missing one would block every pull request."""
    issues, rules = [], set()
    files = {p.stem: p for p in sorted((root / AGENTS).glob('*.md'))}
    if (root / AGENT_RULES).is_file():
        rules = {r.get('agent') for r in json.loads((root / AGENT_RULES).read_text(encoding='utf-8'))['rules']}
    told = (root / 'AGENTS.md').read_text(encoding='utf-8') if (root / 'AGENTS.md').is_file() else ''
    for stem, path in files.items():
        where, text = f'{AGENTS}/{stem}.md', path.read_text(encoding='utf-8')
        match = AGENT_FIELDS.match(text)
        if not match or match['name'] != stem:
            issues.append(f'{where}: frontmatter needs name "{stem}", a one-line description and its other fields')
        if stem not in rules:
            issues.append(f'{where}: no rule in {AGENT_RULES}, so nothing would ever start it')
        if f'`{stem}`' not in told:
            issues.append(f'{where}: no moment in AGENTS.md ("The agents run themselves")')
        for skill in sorted(set(re.findall(r'\.agents/skills/([\w-]+)/SKILL\.md', text))):
            if not (root / SHARED / skill / 'SKILL.md').is_file():
                issues.append(f'{where}: links {SHARED}/{skill}/SKILL.md, which does not exist')
    issues += [f'{AGENT_RULES}: a rule names {name!r}, and there is no such agent' for name in sorted(rules - set(files), key=str)]
    return issues


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--root', type=Path, default=ROOT)
    parser.add_argument('--hook', action='store_true')
    args = parser.parse_args()
    try:
        if args.hook:
            json.load(sys.stdin)
        issues = check(args.root.resolve())
    except (OSError, ValueError) as error:
        print(f'Skills check could not run: {error}', file=sys.stderr)
        return 2
    if issues:
        print('Skills and their Claude pointers are out of step (.agents/skills/README.md):\n' + '\n'.join(issues), file=sys.stderr)
        return 2
    print('{}' if args.hook else 'Skills check passed: shared skills, index and Claude pointers agree.')
    return 0


if __name__ == '__main__':
    sys.exit(main())
