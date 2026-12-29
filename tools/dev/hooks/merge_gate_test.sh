#!/bin/bash
# Checks that the merge gate reads the branch out of a merge command whatever its message says. No branch here exists,
# so the gate must name the right one as missing. Used by CI and by hand.
cd "$(dirname "$0")/../../.." || exit 1
failed=0
expect() { # expect <what the gate must say, nothing if it must let the command pass> <command>
	local said
	said=$(python3 -c 'import json,sys; print(json.dumps({"tool_input": {"command": sys.argv[1]}}))' "$2" \
		| CLAUDE_PROJECT_DIR=$PWD tools/dev/hooks/merge_gate.sh 2>&1)
	[ "$said" = "$1" ] && return
	printf 'For:\n%s\nexpected: %s\nbut got:  %s\n\n' "$2" "$1" "$said"
	failed=1
}
MISSING="merge gate: no branch feature/none"
TO_MAIN="git checkout main && git pull && git merge --no-ff"

expect "$MISSING" "$TO_MAIN feature/none"
expect "$MISSING" "$TO_MAIN feature/none -m 'Merge feature/none: one; two & three | four' && git push"
expect "$MISSING" "$TO_MAIN -m \"Merge feature/none: one; two\" feature/none; git push"
expect "$MISSING" "$TO_MAIN feature/none -m \"it's one; two\" 2>&1 | tail -3"
expect "$MISSING" "$TO_MAIN feature/none -m 'checkout other; then more'"
expect "$MISSING" "$TO_MAIN feature/none -m 'first line; and

another' -m third
git push"
expect "$MISSING" "$TO_MAIN feature/none -m \"\$(cat <<'EOF'
Merge feature/none: the \"big one; it's\" two

Session: x
EOF
)\" && git push"
expect "" "git checkout feature/other && git merge main -m 'one; two'"
expect "" "git status; git log"

[ $failed -eq 0 ] && echo "The merge gate reads every command right."
exit $failed
