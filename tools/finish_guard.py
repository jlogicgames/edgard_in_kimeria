#!/usr/bin/env python3
"""Bring a session back to its pull request once it is open, and again once it has merged (D298).

Ported from the jZen repository (`.claude/hooks/finish_guard.py`). The clean-up after a merge lived in the author's head:
they had to dictate "merge, pull, clean up, archive" each time. The steps are in the `kimeria-finish` skill; this Claude
Code hook (`.claude/settings.json`) only says when:

  PostToolUse Bash   after `gh pr create`: go on if the author's yes covered the merge, else ask the one question;
                     after `gh pr merge` (its failure too): what is left to do, now
  UserPromptSubmit   if a remembered PR has merged meanwhile (on the site, by auto-merge), say so, once
  Stop               if a merged PR still has a branch or a worktree here, or main lacks the merge, hold the turn, once

It only reads: from GitHub with `gh pr view`, and from git. It deletes nothing, and a branch with commits that the PR did
not have is named as one to keep. An error in here is printed and never stops the work.
"""

from __future__ import annotations

import json
import os
import re
import subprocess
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from agent_guard import pr_commands  # noqa: E402
from agent_memory import CannotTell, common_dir, digest, forget_old, output  # noqa: E402

PR_URL = re.compile(r"https://github\.com/([\w.-]+/[\w.-]+)/pull/\d+")
FIELDS = "number,url,state,baseRefName,headRefName,headRefOid,mergeCommit,isCrossRepository"
MOST_PULLS = 5  # each one is a call to GitHub
ASK = ("The pull request {url} is open. If the author's yes already covered the merge, go on with the `kimeria-finish` skill now. Otherwise end this turn with ONE question in their "
       "language: merge it, update main, tick what the merge proves in its issue, clean up what this work made and archive its finished sessions? One yes covers all of "
       "these steps for this pull request; load the `kimeria-finish` skill before the first. Say what is still open: "
       "findings that were not fixed, checks that are red or running. Never merge without the author's yes.")


def git(args: list[str], cwd: str) -> str | None:
    try:
        return output(["git", *args], cwd).strip()
    except CannotTell:
        return None


def view(args: list[str], cwd: str) -> dict | None:
    """The pull request as GitHub has it now, or None when it cannot be read."""
    try:
        p = subprocess.run(["gh", "pr", "view", *args, "--json", FIELDS], cwd=cwd, capture_output=True, text=True,
                           errors="replace", timeout=6)
        pull = json.loads(p.stdout) if p.returncode == 0 else None
    except (OSError, ValueError, subprocess.SubprocessError):
        return None
    return pull if isinstance(pull, dict) and pull.get("url") else None


def ours(url: str, cwd: str) -> bool:
    """Whether the PR belongs to this repository: another one's branches and main are not here."""
    hit, origin = PR_URL.match(url), git(["remote", "get-url", "origin"], cwd) or ""
    return bool(hit and re.search(r"[/:]" + re.escape(hit.group(1)) + r"(\.git)?/?$", origin, re.I))


# --- the pull requests of this session ---------------------------------------------------------------

def remember(folder: str, pull: dict) -> None:
    os.makedirs(folder, exist_ok=True)
    path = os.path.join(folder, digest(pull["url"]) + ".json")
    with open(path + ".tmp", "w", encoding="utf-8") as fh:
        json.dump(pull, fh)
    os.replace(path + ".tmp", path)


def remembered(folder: str) -> list[dict]:
    """The ones that are not finished, newest first."""
    pulls = []
    for name in os.listdir(folder) if os.path.isdir(folder) else []:
        if name.endswith(".json"):
            with open(os.path.join(folder, name), encoding="utf-8") as fh:
                pulls.append(json.load(fh))
    pulls = [p for p in pulls if not p.get("finished")]
    return sorted(pulls, key=lambda p: int(p["url"].rsplit("/", 1)[1]), reverse=True)[:MOST_PULLS]


def leftovers(pull: dict, cwd: str) -> list[str]:
    """What is still here of a merged PR, each as a plain statement."""
    found, branch, head = [], pull.get("headRefName") or "", pull.get("headRefOid") or ""
    commit = (pull.get("mergeCommit") or {}).get("oid") or ""
    if commit and pull.get("baseRefName") == "main" and git(["merge-base", "--is-ancestor", commit, "refs/heads/main"], cwd) is None:
        found.append(f"local `main` does not have the merge commit {commit[:9]} yet")
    ref = f"refs/heads/{branch}"
    tip = git(["rev-parse", "--verify", "-q", ref], cwd)
    if not tip or branch == "main" or pull.get("isCrossRepository"):
        return found  # a fork's branch may share its name with one of ours
    if tip != head and git(["merge-base", "--is-ancestor", tip, head], cwd) is None:
        return found + [f"KEEP the branch `{branch}`: it has commits that cannot be shown to be in the pull request"]
    path, main = "", os.path.dirname(git(["rev-parse", "--path-format=absolute", "--git-common-dir"], cwd) or "")
    here = {os.path.realpath(p) for p in (git(["rev-parse", "--show-toplevel"], cwd), os.environ.get("CLAUDE_PROJECT_DIR")) if p}
    for line in (git(["worktree", "list", "--porcelain"], cwd) or "").split("\n"):
        if line.startswith("worktree "):
            path = line[len("worktree "):]
        elif line == f"branch {ref}":
            if main and os.path.realpath(path) == os.path.realpath(main):
                found.append(f"the main checkout {path} is still on `{branch}`: switch it to main unless it holds changes that are not yours")
            elif os.path.realpath(path) in here:
                found.append(f"`{branch}` is checked out in {path}, where this session runs: leave it first, or keep it and say so")
            else:
                found.append(f"`{branch}` is checked out in {path}")
    return found + [f"the local branch `{branch}`"]


# --- the moments -------------------------------------------------------------------------------------

def tell(event: str, text: str) -> None:
    print(json.dumps({"hookSpecificOutput": {"hookEventName": event, "additionalContext": text}}))


def listed(items: list[str]) -> str:
    return "\n".join(f"  - {x}" for x in items)


def after_command(payload: dict, cwd: str, folder: str) -> None:
    command = (payload.get("tool_input") or {}).get("command") or ""
    if "gh" not in command or not re.search(r"\bpr\b", command):
        return
    try:
        requests = pr_commands(command, cwd)
    except CannotTell:  # a command this reader cannot split has either failed or is not worth a guess
        return
    texts = []
    if any(r["verb"] == "create" for r in requests):
        answer = payload.get("tool_response")
        text = str(answer.get("stdout") or "") if isinstance(answer, dict) else str(answer or "")
        urls = [m.group(0) for m in PR_URL.finditer(text)]
        if urls and ours(urls[-1], cwd):  # its own address is the last thing it prints
            remember(folder, {"url": urls[-1]})
            forget_old(os.path.dirname(folder))
            texts.append(ASK.format(url=urls[-1]))
    for r in requests:
        if r["verb"] != "merge" or not os.path.isdir(r["cwd"]):
            continue
        pull = view(([r["pr"]] if r["pr"] else []) + (["--repo", r["repo"]] if r["repo"] else []), r["cwd"])
        if not pull:
            texts.append("finish_guard.py could not read the pull request from GitHub: check with `gh pr view` whether it merged.")
        elif ours(pull["url"], cwd):
            merged = pull.get("state") == "MERGED"
            remember(folder, {**pull, "told": merged})
            if merged:
                texts.append(f"{pull['url']} is merged. Go on now with the `kimeria-finish` skill from its step 2, as far as the "
                             f"author's yes went. Still here:\n{listed(leftovers(pull, cwd)) or '  - nothing in git'}")
    if texts:
        tell(payload.get("hook_event_name") or "PostToolUse", "\n\n".join(texts))


def after_prompt(cwd: str, folder: str) -> None:
    news = []
    for pull in remembered(folder):
        if pull.get("state") != "MERGED":  # a merge is final, so it is asked about only until then
            pull = {**pull, **(view([pull["url"]], cwd) or {})}
            pull["finished"] = pull.get("state") == "CLOSED"
        if pull.get("state") == "MERGED" and not pull.get("told"):
            pull["told"] = True
            news.append(pull["url"])
        remember(folder, pull)
    if news:
        tell("UserPromptSubmit", f"Merged since this session last looked: {', '.join(news)}. Answer the author's message first. "
                                 "Then load the `kimeria-finish` skill and do what is left from its step 2 on, as far as the "
                                 "author's yes went; if they were never asked, ask the one question now.")


def at_stop(cwd: str, folder: str) -> int:
    held = []
    for pull in remembered(folder):
        if pull.get("state") != "MERGED":
            continue
        left = leftovers(pull, cwd)
        remember(folder, {**pull, "finished": True})  # held once at most: what stays after that was decided
        if left:
            held.append(f"{pull['url']} is merged, and this is still here:\n{listed(left)}")
    if not held:
        return 0
    print("Reminder from tools/finish_guard.py.\n\n" + "\n\n".join(held) + "\n\nFollow the `kimeria-finish` skill, its checks "
          "before anything is deleted included. If something has to stay, or the author wants it to, leave it and say so. "
          "This is asked only once.", file=sys.stderr)
    return 2


def main() -> int:
    try:
        payload = json.load(sys.stdin)
        cwd, event = payload.get("cwd") or os.getcwd(), payload.get("hook_event_name")
        if payload.get("agent_id"):  # a subagent neither opens nor finishes a pull request
            return 0
        if event in ("PostToolUse", "PostToolUseFailure") and "gh" not in str((payload.get("tool_input") or {}).get("command")):
            return 0
        if not os.path.isdir(cwd) or git(["rev-parse", "--git-common-dir"], cwd) is None:
            return 0  # outside a repository, or in a folder that was just cleaned up
        folder = os.path.join(common_dir(cwd), "claude-agent-pulls", digest(payload.get("session_id") or "none"))
        if event in ("PostToolUse", "PostToolUseFailure") and payload.get("tool_name") == "Bash":
            after_command(payload, cwd, folder)
        elif event == "UserPromptSubmit":
            after_prompt(cwd, folder)
        elif event == "Stop" and not payload.get("stop_hook_active"):
            return at_stop(cwd, folder)
    except Exception as exc:  # said, but a reminder never stops the work
        print(f"finish_guard.py: {type(exc).__name__}: {exc}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
