---
name: kimeria-finish
description: Finishes an Edgard in Kimeria pull request - merge, bring main up to date, remove what the work made (worktrees, branches, processes, scratch files) and archive its finished sessions, with the checks that keep other people's work safe. Use whenever the author asks in any words or language to merge, pull, clean up or archive, when a PR of this session has merged, and before running gh pr merge.
---

# Finishing a pull request

Project-owned, a thin procedure (D298). The author should not have to dictate these steps: once a PR is open, ask **one**
question that names them (merge, update main, tick what the merge proves, clean up, archive), and one yes covers all of them for that PR. If the
author names only some of the steps, do only those. No yes, no merge.

## 1. Merge

1. Everything is pushed: `git status --short` shows nothing of yours, and the PR's `headRefOid` equals your `HEAD`.
2. The PR text is true for that head, and closes only issues whose every box is ticked: check
   `gh pr view <n> --json closingIssuesReferences`. GitHub reads "close", "fix" or "resolve" before a number even when negated.
3. The account is the one AGENTS.md names ("Git in this repo").
4. Read `gh pr checks <n>` once. On the author's yes merge at once, also with checks red or running, and say which: this is
   the author's rule. If a real test failed and the author has not been told, tell them first and ask.
5. `gh pr merge <n> --squash --match-head-commit <headRefOid>`.

Go on only when `gh pr view <n> --json state,headRefOid,mergeCommit` says `MERGED`. Otherwise stop and delete nothing.

## 2. Bring main up to date

If this session runs inside the worktree that goes away, leave it first. If it cannot (the worktree is the session's own
project folder), keep the worktree and its branch and say that they go when the session is archived. Then look at the main checkout, which the author
and other sessions share (`git status --short`, `git branch --show-current`):

| The main checkout | Do |
| --- | --- |
| on `main` | `git pull --ff-only` |
| on your merged branch, nothing modified that is not yours | `git switch main && git pull --ff-only` |
| on your merged branch, with changes that are not yours | leave it there: `git fetch origin main:main`, and tell the author |
| on another branch | leave it there: `git fetch origin main:main` |
| git refuses (a file would be overwritten, main has diverged) | stop and say so; no stash, no reset |

## 3. Clean up what this work made

Only what this session, or an agent or session it started, made. Not being sure who made something is a reason to leave
it and name it. Another pull request of the same task that is still open keeps everything it needs.

- **Worktrees first.** The agent or session that used it has **finished**, and its work is in **this** pull request: a clean
  worktree of a session that is still running is not a leftover. `git -C <dir> status --short --ignored` shows nothing but build output: `git worktree remove` deletes
  ignored files (a key, `local.properties`, notes) without a word. With a detached HEAD its commit must be in `origin/main` or
  the merged PR. Then `git worktree remove <dir>`, never `--force`.
- **The local branch.** After a squash it looks unmerged, so prove it first, after
  `git fetch origin pull/<n>/head` (GitHub may hold a newer head than this machine): `git merge-base --is-ancestor <branch> <headRefOid> && git branch -D <branch>`. If that fails, the branch holds commits that were
  never merged: keep it and report them.
- **The remote branch** is deleted by GitHub on the merge; `git fetch --prune` drops its trace.
- **Processes** you started (servers, Gradle runs, browsers), by process id, never by name.
- **Scratch files** by their full path: served builds, frames, notes, a `.playwright-mcp` folder in the checkout.

## 4. The issue

The question names this step too. By [kimeria-issue](../kimeria-issue/SKILL.md), section 5: tick what the merge proves, with a comment that names the evidence;
leave "check in the running game" to a person. If the merge closed an issue with open boxes, say so and offer to reopen it.

## 5. Archive

The finished sessions this one started, and no others: idle, nothing uncommitted or unpushed, no ignored file of
value in their worktree (archiving may remove it), their PR merged or closed, or only a report as their result. In the Claude desktop app `list_sessions` with `linked: true` shows them and `archive_session` archives.
This session itself only when the author said so, as the very last step, after the report.

## Report

What was merged and at which commit, the state of the checks at that moment, where main is now, what was removed and
archived, and what stayed and why. Never "everything is clean" when something was left.
