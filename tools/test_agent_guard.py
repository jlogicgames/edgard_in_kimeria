#!/usr/bin/env python3
"""Behavioural checks for the agent guard (D298): which agents a pull request needs, what counts as a run, reading a command."""
import json, os, shutil, subprocess, sys, tempfile, unittest

HERE = os.path.dirname(os.path.abspath(__file__))
CLAUDE = os.path.join(HERE, "..", ".claude")
GUARD = os.path.join(HERE, "agent_guard.py")
FAILURES = []


def check(name, cond, detail=""):
    if not cond:
        FAILURES.append(f"{name} :: {str(detail)[:600]}")


def git(root, *args):
    subprocess.run(["git", "-c", "user.name=t", "-c", "user.email=t@example.invalid", *args], cwd=root, check=True,
                   capture_output=True)


def put(root, path, text):
    full = os.path.join(root, path)
    os.makedirs(os.path.dirname(full), exist_ok=True)
    with open(full, "w") as f:
        f.write(text)


def start(ident, agent, brief="Review feature/x."):
    return {"type": "assistant", "message": {"content": [
        {"type": "tool_use", "name": "Agent", "id": ident, "input": {"subagent_type": agent, "prompt": brief}}]}}


def result(ident, text, error=False):
    return {"type": "user", "message": {"content": [
        {"type": "tool_result", "tool_use_id": ident, "is_error": error, "content": text}]}}


def note(ident, status="completed"):
    return {"type": "queue-operation", "operation": "enqueue", "content":
            f"<task-notification><tool-use-id>{ident}</tool-use-id><status>{status}</status></task-notification>"}


def ran(agent):
    return [start(agent, agent), result(agent, "MERGE-READY")]


class Repo:
    """A repository whose HEAD differs from origin/main by `files`."""

    def __init__(self, files, before=None):
        self.root = os.path.realpath(tempfile.mkdtemp())
        self.n = 0
        os.makedirs(os.path.join(self.root, ".claude"))
        shutil.copy(os.path.join(CLAUDE, "agent-rules.json"), os.path.join(self.root, ".claude"))
        git(self.root, "init", "-q", "-b", "main")
        for p, t in {"seed.txt": "x\n", **(before or {})}.items():
            put(self.root, p, t)
        git(self.root, "add", "-A", "--", *{"seed.txt": 1, **(before or {})})
        git(self.root, "commit", "-qm", "base")
        git(self.root, "update-ref", "refs/remotes/origin/main", "HEAD")
        git(self.root, "checkout", "-qb", "feature/x")
        for p, t in files.items():
            put(self.root, p, t)
        git(self.root, "add", "--", *files)
        git(self.root, "commit", "-qm", "change")

    def transcript(self, events, name="transcript"):
        path = os.path.join(self.root, ".git", name + ".jsonl")
        with open(path, "w") as f:
            for e in events:
                f.write(json.dumps(e) + "\n")
        return path

    def launches(self, events, name="transcript", only=None):
        """Run the hook for each agent call in `events`, as Claude Code does before the call."""
        path = self.transcript(events, name)
        for e in events:
            for b in e["message"]["content"] if isinstance(e, dict) and e.get("type") == "assistant" else []:
                if b["name"] in ("Agent", "SendMessage") and only in (None, b["id"]):
                    out = self.hook(hook_event_name="PreToolUse", tool_name=b["name"], tool_input=b["input"],
                                    tool_use_id=b["id"], transcript_path=path)
                    check("an agent may always start", out[0] == 0 and "could not" not in out[2], out) \
                        if out[0] or out[2] else None

    def run(self, command=None, events=(), session=None, cwd=None, forget=True, env=None):
        """`gh pr create` after `events`. Agents in them saw the branch as it is now, unless forget=False."""
        self.n += 1
        if forget:
            shutil.rmtree(os.path.join(self.root, ".git", "claude-agent-runs"), ignore_errors=True)
            self.launches(events)
        return self.hook(env, hook_event_name="PreToolUse", tool_name="Bash", tool_input={"command": command},
                         cwd=cwd or self.root, session_id=session or f"s{self.n}",
                         transcript_path=self.transcript(events))[:2]

    def commit(self, files, message="more"):
        for p, t in files.items():
            put(self.root, p, t)
        git(self.root, "add", "--", *files)
        git(self.root, "commit", "-qm", message)

    def hook(self, env=None, **payload):
        payload = {"cwd": self.root, "session_id": "s", **payload}
        p = subprocess.run([sys.executable, GUARD], input=json.dumps(payload), capture_output=True, text=True,
                           env={**os.environ, "CLAUDE_PROJECT_DIR": self.root, **(env or {})})
        return p.returncode, p.stderr, p.stdout


def fake_gh(open_pull=None, fail=False):
    """A `gh` that answers `gh pr list` with one open pull request, none, or an error."""
    folder = tempfile.mkdtemp()
    with open(os.path.join(folder, "gh"), "w") as f:
        f.write("#!/bin/sh\n" + ("echo offline >&2; exit 1\n" if fail else
                f"echo '{json.dumps([{'number': open_pull}] if open_pull else [])}'\n"))
    os.chmod(os.path.join(folder, "gh"), 0o755)
    return {"PATH": folder + os.pathsep + os.environ["PATH"]}


def edit_call(path, tool="Edit"):
    return {"type": "assistant", "message": {"content": [
        {"type": "tool_use", "name": tool, "id": "e1", "input": {"file_path": path, "old_string": "a", "new_string": "b"}}]}}


def scenarios():
    DOCS = ran("kimeria-docs-keeper")
    BOTH = ran("kimeria-reviewer") + DOCS
    CREATE = "gh pr create --title 'x' --body 'y'"
    TOOL = {"tools/A.py": "a = 1\n"}

    # which agents a change needs
    r = Repo(TOOL)
    rc, err = r.run(CREATE)
    check("a tool needs the review and the documents", rc == 2 and "kimeria-reviewer" in err and "kimeria-docs-keeper" in err, err)
    check("and no look in the game", "kimeria-playtester" not in err, err)
    check("the file is named", "A.py" in err, err)
    rc, err = Repo({"docs/NOTES.md": "x\n"}).run(CREATE)
    check("a documents-only change needs none", rc == 0, err)
    rc, err = Repo({"docs/rooms/forest-x.md": "x\n"}).run(CREATE)
    check("a room card alone does not hold a pull request", rc == 0, err)
    rc, err = Repo({"core/src/test/java/ATest.java": "class ATest {}\n"}).run(CREATE)
    check("a test needs only the review", rc == 2 and "kimeria-reviewer" in err and "docs-keeper" not in err and "playtester" not in err, err)
    rc, err = Repo({"assets/tiles/forest/forest-x.tmx": "<map/>\n"}).run(CREATE)
    check("a map needs the review, the documents and an offered look",
          rc == 2 and all(a in err for a in ("kimeria-reviewer", "kimeria-docs-keeper", "kimeria-playtester")), err)
    rc, err = Repo({"assets/localization/pl.json": "{}\n"}).run(CREATE)
    check("game text needs the review", rc == 2 and "kimeria-reviewer" in err, err)

    # what counts as having run
    rc, err = r.run(CREATE, ran("kimeria-reviewer"))
    check("the documents pass is still owed after the review", rc == 2 and "kimeria-docs-keeper" in err and "kimeria-reviewer" not in err, err)
    rc, err = r.run(CREATE, ran("kimeria-reviewer") + DOCS)
    check("with both reports it passes", rc == 0, err)
    bg = [start("t1", "kimeria-reviewer"), result("t1", "Async agent launched successfully.")]
    rc, err = r.run(CREATE, bg)
    check("a background run still going blocks", rc == 2 and "Still running" in err and "Start these" not in err and "After the findings" in err, err)
    rc, err = r.run(CREATE, DOCS + bg + [note("t1")])
    check("a finished background run passes", rc == 0, err)
    rc, err = r.run(CREATE, bg + [note("t1", "failed")])
    check("a failed background run does not", rc == 2 and "Start these" in err, err)
    rc, err = r.run(CREATE, [start("t1", "kimeria-reviewer"), result("t1", "Agent type not found", True)])
    check("a refused start does not", rc == 2, err)
    rc, err = r.run(CREATE, bg + [result("other", note("t1")["content"])])
    check("a notification quoted in tool output does not", rc == 2, err)
    rc, err = r.run(CREATE, ran("general-purpose"))
    check("another agent does not", rc == 2, err)

    # code written after the review


    def java(first, count):
        return "".join(f"int field{i} = {i};\n" for i in range(first, first + count))


    def message(ident, to, text="Look at feature/x again."):
        return {"type": "assistant", "message": {"content": [
            {"type": "tool_use", "name": "SendMessage", "id": ident, "input": {"to": to, "message": text}}]}}


    late = Repo({"tools/A.py": java(0, 100)})
    late.launches(BOTH)
    rc, err = late.run(CREATE, BOTH, forget=False)
    check("the reviewed code passes", rc == 0, err)
    late.commit({"tools/A.py": java(0, 100) + java(100, 20)})
    rc, err = late.run(CREATE, BOTH, forget=False)
    check("a small fix of the findings passes", rc == 0, err)
    late.commit({"tools/B.py": java(200, 40)})
    rc, err = late.run(CREATE, BOTH, forget=False)
    check("a new piece of code does not", rc == 2 and "has seen part" in err and "kimeria-reviewer" in err, err)
    again = [start("t1", "kimeria-reviewer"), result("t1", "Async agent launched successfully. agentId: a1b2c3"), note("t1"),
             message("m1", "a1b2c3"), result("m1", '{"success":true,"message":"Resuming agent a1b2c3"}')]
    late.launches(again[:1] + BOTH)
    late.commit({"tools/C.py": java(400, 60)})
    rc, err = late.run(CREATE, again[:3] + BOTH, forget=False)
    check("still owed before the second look", rc == 2 and "kimeria-reviewer" in err, err)
    late.launches(again + BOTH, only="m1")
    rc, err = late.run(CREATE, again + BOTH, forget=False)
    check("a second look that is going on is waited for", rc == 2 and "Still running" in err, err)
    rc, err = late.run(CREATE, again + [note("m1")] + BOTH, forget=False)
    check("a message to the same agent is a second look", "kimeria-reviewer" not in err and "kimeria-docs-keeper" in err, err)
    queued = again[:4] + [result("m1", '{"success":true,"message":"Message queued"}')]
    late.launches(queued + BOTH)
    late.commit({"tools/D.py": java(600, 60)})
    late.launches(queued + BOTH, only="m1")
    rc, err = late.run(CREATE, queued + BOTH, forget=False)
    check("a message that woke nobody is not", rc == 2 and "Still running" not in err, err)
    check("a foreground report that quotes a launch is a report",
          late.run(CREATE, [start("t9", "kimeria-reviewer"), result("t9", "It prints Async agent launched, \"success\":true")]
                   + DOCS)[0] == 0)

    asked = Repo(TOOL)
    question = again[:3] + [message("m1", "a1b2c3", "What did you mean by finding 2?")] + again[4:] + [note("m1")]
    asked.launches(question + BOTH, only="t1")
    asked.launches(DOCS)
    asked.commit({"tools/E.py": java(0, 500)})
    asked.launches(question + BOTH, only="m1")
    rc, err = asked.run(CREATE, question + BOTH, forget=False)
    check("a question to the agent is not a second look", rc == 2 and "kimeria-reviewer" in err, err)
    refused = again[:3] + [message("m3", "a1b2c3"), result("m3", "The user declined.", True)]
    nameless = refused + question[3:]
    asked.launches(refused + BOTH, only="m3")
    asked.launches(nameless + BOTH, only="m1")
    rc, err = asked.run(CREATE, nameless + BOTH, forget=False)
    check("nor is a question after a refused second look", rc == 2 and "kimeria-reviewer" in err, err)
    cut_short = Repo(TOOL)
    resumed = again[:2] + [note("t1", "failed")] + question[3:]
    cut_short.launches(resumed + BOTH)
    rc, err = cut_short.run(CREATE, resumed + DOCS, forget=False)
    check("a run that stopped and was woken to finish counts", rc == 0, err)

    shrunk = Repo({"tools/A.py": java(0, 200)})
    shrunk.launches(BOTH)
    shrunk.commit({"tools/A.py": java(0, 40)})
    rc, err = shrunk.run(CREATE, BOTH, forget=False)
    check("taking out reviewed lines is owed a look", rc == 2 and "160 lines" in err, err)
    whole = Repo({"tools/A.py": java(0, 50), "tools/B.py": java(100, 50)})
    whole.launches(BOTH)
    git(whole.root, "rm", "-q", "tools/B.py")
    git(whole.root, "commit", "-qm", "drop")
    rc, err = whole.run(CREATE, BOTH, forget=False)
    check("and so is taking out a whole file", rc == 2, err)

    shrunk.launches(again[:3] + BOTH)
    rc, err = shrunk.run(CREATE, again[:3] + BOTH, forget=False)
    check("which a second look settles", rc == 0, err)
    later = again[:3] + [message("m2", "a1b2c3", "What did finding 2 mean?"), again[4], note("m2")]
    later[4] = result("m2", again[4]["message"]["content"][0]["content"])
    shrunk.launches(later + BOTH, only="m2")
    rc, err = shrunk.run(CREATE, later + BOTH, forget=False)
    check("and a question afterwards does not undo", rc == 0, err)
    put(shrunk.root, "tools/A.py", java(0, 40) + java(500, 40))
    rc, err = shrunk.run(CREATE, again[:3] + BOTH)
    check("uncommitted lines in a reviewed file do not hold the PR", rc == 0, err)

    landed = Repo({"tools/A.py": java(0, 60), "tools/B.py": java(100, 100)}, before={"tools/C.py": java(700, 50)})
    landed.commit({"tools/C.py": java(700, 5)})
    landed.launches(BOTH)
    git(landed.root, "switch", "-q", "main")
    landed.commit({"tools/A.py": java(0, 60), "tools/C.py": java(700, 5)}, "part of it lands first")
    git(landed.root, "update-ref", "refs/remotes/origin/main", "HEAD")
    git(landed.root, "switch", "-q", "feature/x")
    git(landed.root, "merge", "-q", "--no-edit", "main")
    rc, err = landed.run(CREATE, BOTH, forget=False)
    check("part of the branch landing on main first asks for nothing", rc == 0, err)

    passing = Repo(TOOL)
    git(passing.root, "branch", "feature/other", "main")
    rc, err = passing.run(CREATE, [start("t", "kimeria-reviewer", "Review feature/other. Do not touch feature/x."),
                                   result("t", "ok")] + DOCS)
    check("a branch mentioned in passing is not reviewed", rc == 2 and "kimeria-reviewer" in err, err)
    for name in ('tools/a"b.py', "tools/a\\b.py"):
        odd = Repo({name: java(0, 5)})
        rc, err = odd.run(CREATE, BOTH)
        check(f"a file called {name} can pass", rc == 0, err)
    put(odd.root, ".git/claude-agent-runs/broken.json", "")
    rc, err = odd.run(CREATE, BOTH, forget=False)
    check("an unreadable note blocks and is named", rc == 2 and "broken.json" in err, err)

    moved = Repo({"tools/A.py": java(0, 50)})
    moved.launches(BOTH)
    git(moved.root, "switch", "-q", "main")
    moved.commit({"tools/Other.py": java(900, 80)}, "main moves on")
    git(moved.root, "update-ref", "refs/remotes/origin/main", "HEAD")
    git(moved.root, "switch", "-q", "feature/x")
    git(moved.root, "merge", "-q", "--no-edit", "main")
    rc, err = moved.run(CREATE, BOTH, forget=False)
    check("merging main asks for nothing new", rc == 0, err)
    git(moved.root, "branch", "-m", "feature/renamed")
    rc, err = moved.run(CREATE, BOTH, forget=False)
    check("nor does another name for the branch", rc == 0, err)

    early = Repo({"tools/A.py": "x\n"})
    put(early.root, "tools/New.py", java(0, 50))
    early.launches(BOTH, "other-session")
    early.commit({"tools/New.py": java(0, 50)})
    rc, err = early.run(CREATE, forget=False)
    check("a review of uncommitted work, made in another session, counts", rc == 0, err)
    early.transcript([], "other-session")
    rc, err = early.run(CREATE, forget=False)
    check("but not one that other session never finished", rc == 2, err)

    # the next step after an approval
    CARD = "docs/rooms/forest-x.md"
    card = Repo({CARD: "x\n"})


    def edited(path, session, **more):
        rc, err, out = card.hook(hook_event_name="PostToolUse", tool_name="Edit", tool_input={"file_path": path}, session_id=session, **more)
        return rc, json.loads(out)["hookSpecificOutput"]["additionalContext"] if out else "", err


    rc, said, err = edited(os.path.join(card.root, CARD), "n1")
    check("an edited room card names its builder", rc == 0 and "kimeria-room-builder" in said and "Before the approval start nothing" in said, (said, err))
    check("once a session", edited(os.path.join(card.root, CARD), "n1")[1] == "")
    check("and again in another", "kimeria-room-builder" in edited(os.path.join(card.root, CARD), "n2")[1])
    check("another document names nothing", edited(os.path.join(card.root, "docs/NOTES.md"), "n3")[:2] == (0, ""))
    check("nor does a file outside the repository", edited(os.path.join(tempfile.mkdtemp(), "a.md"), "n3")[0] == 0)
    check("nor a card that a subagent edits", edited(os.path.join(card.root, CARD), "n4", agent_id="a1")[1] == "")
    side = os.path.join(tempfile.mkdtemp(), "side")
    git(card.root, "worktree", "add", "-q", "-b", "feature/side", side, "feature/x")
    check("a card in another worktree counts", "kimeria-room-builder" in edited(os.path.join(side, CARD), "n5")[1])

    # offers
    ui = Repo({"core/src/main/java/A.java": "//\n"})
    rc, err = ui.run(CREATE, ran("kimeria-reviewer") + DOCS, session="same")
    check("a screen change is offered for a look", rc == 2 and "Offer these" in err and "kimeria-playtester" in err
          and "Start these" not in err, err)
    rc, err = ui.run(CREATE, ran("kimeria-reviewer") + DOCS, session="same")
    check("once: a no does not block the PR", rc == 0, err)
    rc, err = ui.run(CREATE, session="same")
    check("but a required review still does", rc == 2 and "Offer these" not in err, err)

    # which branch a run belongs to
    for brief, counts in {
        "Review feature/x, range origin/main...feature/x": True,
        "Review `feature/x`": True,
        "Review origin/feature/x.": True,
        "Review refs/heads/feature/x": True,
        "Review feature/xyz": False,
        "Review feature/x-2": False,
        "Review feature/x/y": False,
        "Review the change": False,
    }.items():
        rc, err = r.run(CREATE, DOCS + [start("t", "kimeria-reviewer", brief), result("t", "ok")])
        check(f"{'counts' if counts else 'does not count'}: {brief}", (rc == 0) == counts, err)
    rc, err = r.run("gh pr create --head feature/y", BOTH)
    check("--head names another branch", rc == 2, err)

    # reading the command
    for name, command in {
        "after other commands": "git push -q && gh pr create --title \"it's\" --body x",
        "with the repo flag first": "gh -R o/r pr create -t x -b y",
        "after a heredoc": "cat > b.md <<'E'\nit's text\nE\ngh pr create --body-file b.md",
        "over several lines": "gh pr create \\\n  --title x",
        "after a variable": "GH_HOST=github.com gh pr create",
        "after an empty skip": "SKIP_AGENTS= gh pr create",
        "in a quoted substitution": 'URL="$(gh pr create -t x)"',
        "in backticks": "URL=`gh pr create -t x`",
        "in quoted backticks": 'echo "`gh pr create -t x`"',
        "after a comment with an apostrophe": "# it's ready\ngh pr create",
        "after a trailing comment": "git push # don't force\ngh pr create",
        "in a condition": "if true; then gh pr create; fi",
        "in braces": "{ gh pr create; }",
        "negated": "! gh pr create",
        "under timeout": "timeout 60 gh pr create",
        "under env": "env -i A=b gh pr create",
        "under time": "time gh pr create",
        "in bash -c": "bash -lc 'cd . && gh pr create'",
        "in a subshell with a redirection": "(gh pr create 2>&1) | tail -1",
        "with a body from a heredoc": "gh pr create --body \"$(cat <<'E'\nit's (done\nE\n)\"",
        "after a here-string": "cat <<<word\ngh pr create",
        "with an unclosed quote": "echo 'oops\ngh pr create",
        "after a skipped one": "SKIP_AGENTS='reviewed elsewhere' gh pr create; gh pr create",
        "after a skip without words": "SKIP_AGENTS=12345678 gh pr create",
        "after a skip that says nothing": "SKIP_AGENTS=1 gh pr create",
    }.items():
        rc, err = r.run(command)
        check(f"seen {name}", rc == 2, err)
    for name, command in {
        "other gh commands": "gh pr view 12",
        "a mention in quotes": "echo 'then gh pr create'",
        "a mention in a heredoc": "cat > b.md <<'E'\ngh pr create\nE",
        "a mention in a comment": "ls # then gh pr create",
        "a mention in a commit message": "git commit -m \"then gh pr create\"",
        "a search": "grep -rn 'gh pr merge' docs",
        "a heredoc with a hyphen in its tag": "cat > b.md <<'END-X'\nit's gh pr create\nEND-X",
        "short help": "gh pr create -h",
        "help": "gh pr create --help",
        "a merge": "gh pr merge 12 --squash",
        "a merge it cannot read": "gh pr merge 12 --body 'oops",
        "a skip with a reason": "git push && SKIP_AGENTS=\"reviewed in another session\" gh pr create",
    }.items():
        rc, err = r.run(command)
        check(f"let through: {name}", rc == 0, err)
    rc, err = r.run(f"cd '{r.root}' && {CREATE}", cwd=tempfile.gettempdir())
    check("follows `cd` into a worktree", rc == 2 and "kimeria-reviewer" in err and "could not tell" not in err, err)
    rc, err = r.run(CREATE, ran("kimeria-reviewer"), cwd=tempfile.gettempdir())
    check("outside a repository it blocks and says so", rc == 2 and "could not tell" in err, err)

    rc, err = r.run('cd "$W" && gh pr create', BOTH)
    check("a variable in `cd` is explained", rc == 2 and "literal path" in err, err)

    docs = Repo({"docs/NOTES.md": "x\n"})
    for command in ("git commit -m x && git push && gh pr create", "git switch other; gh pr create",
                    "git -C . checkout other && bash -c 'gh pr create'"):
        rc, err = docs.run(command)
        check(f"the branch changes in the same command: {command}", rc == 2 and "on its own" in err, err)
    rc, err = docs.run("git add x && git push -u origin HEAD && gh pr create")
    check("a push in the same command is fine", rc == 0, err)
    rc, err = docs.run("gh pr create && git switch main")
    check("and so is a switch afterwards", rc == 0, err)

    # other repositories, git settings and broken input
    other = Repo(TOOL)
    os.remove(os.path.join(other.root, ".claude", "agent-rules.json"))
    rc, err = r.run(f"cd {other.root} && gh pr create")
    check("another repository without rules is left alone", rc == 0, err)
    tree = os.path.join(tempfile.mkdtemp(), "old")
    git(r.root, "worktree", "add", "-q", "-b", "feature/old", tree, "origin/main")
    put(tree, "tools/B.py", "class B {}\n")
    git(tree, "add", "tools/B.py")
    git(tree, "commit", "-qm", "b")
    rc, err = r.run(f"cd {tree} && gh pr create")
    check("an older worktree of this repository takes the project's rules", rc == 2 and "kimeria-reviewer" in err, err)
    for key, value in {"diff.noprefix": "true", "color.ui": "always", "diff.external": "true"}.items():
        git(r.root, "config", key, value)
        rc, err = r.run(CREATE)
        check(f"{key} does not hide the files", rc == 2 and "A.py" in err, err)
        git(r.root, "config", "--unset", key)
    rc, err = Repo({"tools/zażółć plik.py": "x\n"}).run(CREATE)
    check("a path with spaces and other letters is read", rc == 2 and "zażółć" in err, err)
    rc, err = r.run(CREATE, [["tool_result"], {"message": "tool_result"}, {"message": {"content": ["tool_result"]}}] + BOTH)
    check("odd transcript lines are stepped over", rc == 0, err)
    rules_file = os.path.join(r.root, ".claude", "agent-rules.json")
    with open(rules_file) as f:
        good = f.read()
    for name, text in {"a list": "[]", "no JSON": "{", "a misspelt mode": good.replace('"mode": "run"', '"mode": "runn"', 1),
                       "a misspelt option": good.replace('"after"', '"aftr"', 1),
                       "a rule without a label": good.replace('"label"', '"lable"', 1)}.items():
        put(r.root, ".claude/agent-rules.json", text)
        rc, err = r.run(CREATE, BOTH)
        check(f"rules that are {name} block", rc == 2 and "could not tell" in err, (rc, err))
    put(r.root, ".claude/agent-rules.json", good)

    # a push to an open pull request (2026-12-18)
    r, OPEN, NONE = Repo(TOOL), fake_gh(7), fake_gh()
    rc, err = r.run("git push -u origin feature/x", env=NONE)
    check("a push with no pull request is free", rc == 0, err)
    rc, err = r.run("git push", env=OPEN)
    check("a push to an open pull request needs the agents",
          rc == 2 and "#7" in err and "kimeria-reviewer" in err and "kimeria-docs-keeper" in err, err)
    rc, err = r.run("git push origin feature/x", BOTH, env=OPEN)
    check("and passes once they saw it", rc == 0, err)
    rc, err = r.run("git commit -qm x && git push", env=OPEN)
    check("a commit in the same command is refused when a pull request is open", rc == 2 and "Run it first" in err, err)
    rc, err = r.run("git commit -qm x && git push", env=NONE)
    check("but not when none is", rc == 0, err)
    for command in ("git push origin --delete feature/x", "git push origin :feature/x", "git log --grep push",
                    'SKIP_AGENTS="reviewed in the session of its own" git push', "git push origin main"):
        rc, err = r.run(command, env=OPEN)
        check(f"{command} is not held", rc == 0, err)
    rc, err = r.run("git push", env=fake_gh(fail=True))
    check("a push is not held when GitHub cannot be asked", rc == 0, err)
    rc, err = r.run("git -C . push", env=OPEN)
    check("git -C is read", rc == 2, err)
    for command in ('cd "$WT" && git push', 'git -C "$WT" push'):
        rc, err = r.run(command, env=OPEN)
        check(f"{command}: a folder that cannot be read lets a push through", rc == 0, err)
    rc, err = Repo({"docs/NOTES.md": "x\n"}).run("git push", env=OPEN)
    check("a documents-only push is free", rc == 0, err)

    # an issue closes after the documents pass
    keeper = [start("k1", "kimeria-docs-keeper", "Update docs and tick boxes of #995 on main."), result("k1", "done")]
    rc, err = r.run("gh issue close 995")
    check("an issue does not close before the documents pass", rc == 2 and "kimeria-docs-keeper" in err and "#995" in err, err)
    for command in ("gh issue close 995", "gh issue close '#995' --comment 'Done.'",
                    "gh issue close https://github.com/o/r/issues/995 -r completed"):
        rc, err = r.run(command, keeper)
        check(f"{command} passes after the pass", rc == 0, err)
    rc, err = r.run("gh issue close 9950", keeper)
    check("a pass for another issue does not count", rc == 2, err)
    rc, err = r.run("gh issue close 995", [start("k2", "kimeria-docs-keeper", "Tick #9950 and x/995."), result("k2", "ok")])
    check("nor one whose number only begins the same, or stands in a path", rc == 2, err)
    rc, err = r.run("gh issue close 995", [start("k3", "kimeria-docs-keeper",
                                                 "Tick https://github.com/o/r/issues/995 on main."), result("k3", "ok")])
    check("a brief that names the issue by its address counts", rc == 0, err)
    rc, err = r.hook(None, hook_event_name="PreToolUse", tool_name="Bash", tool_input={"command": "gh issue close 995"},
                     agent_id="a9", agent_type="kimeria-docs-keeper", transcript_path=r.transcript([]))[:2]
    check("the documents pass may close the issue itself", rc == 0, err)
    rc, err = r.run("gh issue close 995", keeper[:1])
    check("a running pass is waited for", rc == 2 and "still running" in err, err)
    rc, err = r.run("gh issue close 995", [start("k1", "kimeria-reviewer", "#995"), result("k1", "ok")])
    check("another agent does not count", rc == 2, err)
    for command in ('SKIP_AGENTS="the author closes it unchanged" gh issue close 995', "gh issue view 995",
                    "gh issue reopen 995"):
        rc, err = r.run(command)
        check(f"{command} is not held", rc == 0, err)

    # the end of a turn: finished work is offered a pull request, once
    def stop(repo, events, env, session="t", **more):
        return repo.hook(env, hook_event_name="Stop", session_id=session, **more,
                         transcript_path=repo.transcript(events, "stop"))[:2]
    mine = [edit_call(os.path.join(r.root, "tools", "A.py"))]
    rc, err = stop(r, mine, NONE)
    check("edited work without a pull request is offered one", rc == 2 and "no pull request" in err
          and "independent review" in err, err)
    rc, err = stop(r, mine, NONE)
    check("only once", rc == 0, err)
    r.commit({"tools/A.py": "a = 2\n"})
    rc, err = stop(r, mine, NONE)
    check("and again after a new commit", rc == 2, err)
    rc, err = stop(r, [edit_call(os.path.join(r.root, "tools", "A.py"), "Read")], NONE, "read-only")
    check("a file only read is not an edit", rc == 0, err)
    rc, err = stop(r, mine, NONE, "from-main", cwd=tempfile.gettempdir())
    check("the branch is the edited file's, not the session's folder", rc == 2 and r.root in err, err)
    for name, events, env, more in (("an open pull request", mine, OPEN, {}), ("nothing edited here", [], NONE, {}),
                                    ("an edit elsewhere", [edit_call("/elsewhere/A.py")], NONE, {}),
                                    ("a stop already held", mine, NONE, {"stop_hook_active": True}),
                                    ("a subagent", mine, NONE, {"agent_id": "a1"}),
                                    ("GitHub offline", mine, fake_gh(fail=True), {})):
        rc, err = stop(r, events, env, "u-" + name, **more)
        check(f"{name}: the turn ends", rc == 0, err)
    d = Repo({"docs/NOTES.md": "x\n"})
    rc, err = stop(d, [edit_call(os.path.join(d.root, "docs", "NOTES.md"))], NONE)
    check("documents alone are not held", rc == 0, err)
    u = Repo({"docs/NOTES.md": "x\n"})
    put(u.root, "tools/C.py", "c = 1\n")
    rc, err = stop(u, [edit_call(os.path.join(u.root, "tools", "C.py"))], NONE)
    check("an uncommitted tool counts", rc == 2, err)
    git(u.root, "checkout", "-q", "main")
    rc, err = stop(u, [edit_call(os.path.join(u.root, "tools", "C.py"))], NONE, "v")
    check("main is never held", rc == 0, err)

    # the rules themselves
    with open(os.path.join(CLAUDE, "settings.json")) as f:
        hooks = json.load(f)["hooks"]
    wired = {(event, m) for event, groups in hooks.items() for h in groups
             if any("agent_guard.py" in x["command"] for x in h["hooks"]) for m in h.get("matcher", "").split("|")}
    check("settings.json wires every moment", wired == {("PreToolUse", "Bash"), ("PreToolUse", "Agent"), ("PreToolUse", "Task"),
          ("PreToolUse", "SendMessage"), ("PostToolUse", "Edit"), ("PostToolUse", "Write"), ("PostToolUse", "MultiEdit"), ("Stop", "")}, wired)


class AgentGuardTest(unittest.TestCase):
    def test_every_scenario(self):
        with tempfile.TemporaryDirectory() as tmp:
            self.addCleanup(setattr, tempfile, "tempdir", tempfile.tempdir)
            tempfile.tempdir = tmp
            scenarios()
        self.assertEqual([], FAILURES)


if __name__ == "__main__":
    unittest.main()
