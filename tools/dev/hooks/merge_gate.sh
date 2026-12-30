#!/bin/bash
# A Claude Code PreToolUse hook (see .claude/settings.json): before a `git merge` into a
# main, the branch being merged must
#   1. compile and pass its tests (tools/dev/test.sh, run on that branch), and
#   2. have a preview whose screenshot report (compare.txt, made by CI) shows nothing
#      CHANGED or MISSING, unless the merge message says [shots-reviewed]: the changes were looked at
#      and are meant, and
#   3. if it is a refactor/ branch, have passed CI's Compare: nothing a player sees or hears differs. The gate waits
#      for a run still going.
# A change to Markdown alone skips both checks; one that changes no game files (core,
# lwjgl3, android, assets) skips the preview and Compare.
# Exit 2 blocks the command and tells Claude why. Anything else passes through.
input=$(cat)
cmd=$(printf '%s' "$input" | python3 -c 'import json,sys; print(json.load(sys.stdin).get("tool_input",{}).get("command",""))' 2>/dev/null)
printf '%s' "$cmd" | grep -qE '(^|[;&|[:space:]])git[[:space:]]+(-C[[:space:]]+[^[:space:]]+[[:space:]]+)?merge([[:space:]]|$)' || exit 0
printf '%s' "$cmd" | grep -qE 'merge[[:space:]]+--(abort|continue|quit)' && exit 0

ROOT=${CLAUDE_PROJECT_DIR:-$(git rev-parse --show-toplevel)}
cd "$ROOT" || exit 0
into=$(git branch --show-current)
# (the merge may come after a checkout in the same command)
target=$(printf '%s' "${cmd%%git merge*}" | grep -oE 'checkout[[:space:]]+(-q[[:space:]]+)?[^[:space:];&]+' | tail -1 | awk '{print $NF}')
[ -n "$target" ] && into=$target
case "$into" in main) ;; *) exit 0 ;; esac

# the branch being merged: the last word after "merge", up to the end of that command, that isn't an option or a message
# (a message may hold anything: its quotes are read as the shell reads them, and a heredoc in it is left out)
branch=$(printf '%s' "$cmd" | python3 -c '
import re, shlex, sys
c = sys.stdin.read()
part = re.split(r"\bgit\s+merge\b", c, 1)[1]
part = re.sub(r"<<-?\s*(\W?)(\w+)\1.*?\n\s*\2\b", "", part, flags=re.S).replace("\\\n", " ")
words = shlex.shlex(part, posix=True, punctuation_chars=";&|\n")
words.whitespace, words.whitespace_split, words.commenters = " \t", True, ""
out, skip = [], False
for w in words:
    if re.match(r"[;&|\n]|\d*[<>]", w): break
    if skip: skip = False; continue
    if w in ("-m", "-F", "--message", "--file", "-s", "--strategy", "-X"): skip = True; continue
    if w.startswith("-"): continue
    out.append(w)
print(out[-1] if out else "")' 2>/dev/null)
[ -z "$branch" ] && { echo "merge gate: couldn't tell which branch is being merged; name it explicitly" >&2; exit 2; }
sha=$(git rev-parse --verify -q "$branch^{commit}") || { echo "merge gate: no branch $branch" >&2; exit 2; }

# a change to Markdown alone (CLAUDE.md, docs) runs no code: nothing to test or preview
git diff --name-only "$into...$sha" | grep -qv '\.md$' || exit 0
# a change outside the game (CI, dev tools) shows nothing new on screen: tests only, no preview
game=$(git diff --name-only "$into...$sha" | grep -E '^(core|lwjgl3|android|assets)/')

# 1. tests, on the branch being merged
tree="$ROOT/build/dev/gate-tree"
git worktree remove --force "$tree" >/dev/null 2>&1
git worktree add -q --detach "$tree" "$sha" || { echo "merge gate: couldn't check out $branch" >&2; exit 2; }
out=$(OHHECK_TREE="$tree" "$ROOT/tools/dev/test.sh" 2>&1)
status=$?
git worktree remove --force "$tree" >/dev/null 2>&1
if [ $status -ne 0 ]; then
	echo "merge gate: $branch doesn't pass its tests, so it can't go into $into:" >&2
	printf '%s\n' "$out" | tail -25 >&2
	exit 2
fi

# 2. the preview's screenshot report
[ -z "$game" ] && exit 0
repo=$(git remote get-url origin | sed -E 's#^.*github\.com[:/]##; s#\.git$##')
asset=$(gh api "repos/$repo/releases?per_page=100" --jq "[.[] | select(.draft and .target_commitish==\"$sha\")][0].assets[]? | select(.name==\"compare.txt\") | .id" 2>/dev/null)
if [ -z "$asset" ]; then
	echo "merge gate: no screenshot report for $branch at ${sha:0:8}. Push it and wait for its Preview run (tools/dev/shots.py review $branch), then merge." >&2
	exit 2
fi
report=$(gh api -H 'Accept: application/octet-stream' "repos/$repo/releases/assets/$asset")
changed=$(printf '%s\n' "$report" | grep -cE '^(CHANGED|MISSING)')
if [ "$changed" -gt 0 ] && ! printf '%s' "$cmd" | grep -q '\[shots-reviewed\]'; then
	echo "merge gate: $branch changes or loses $changed screenshot(s) against the newest dev build:" >&2
	printf '%s\n' "$report" | grep -E '^(CHANGED|MISSING)' >&2
	echo "Look at them (tools/dev/shots.py review $branch fetches them, with before/after pictures, into build/dev/shots). If every change is meant, merge again with [shots-reviewed] in the merge message and say what changed; if not, fix it." >&2
	exit 2
fi

# 3. a refactor/ branch: CI's comparison with main
case "$branch" in refactor/*|origin/refactor/*) ;; *) exit 0 ;; esac
for _ in $(seq 40); do
	compared=$(gh api "repos/$repo/actions/workflows/compare.yml/runs?head_sha=$sha&per_page=1" --jq '.workflow_runs[0] | .conclusion // .status // "missing"' 2>/dev/null)
	case "$compared" in
	success) exit 0 ;;
	queued|in_progress|waiting|pending|requested|'') sleep 10 ;;
	*) break ;;
	esac
done
echo "merge gate: Compare for $branch at ${sha:0:8} is '$compared', not 'success', so it can't go into $into. A refactor/ branch changes nothing a player sees or hears: fix what the run's log names, or move a change that is meant to a feature/ branch." >&2
exit 2
