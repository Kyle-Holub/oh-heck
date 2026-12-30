---
name: ship
description: Take a finished Oh Heck! change from a feature/ or refactor/ branch to a published dev build - verify, push, review the preview screenshots, merge into main, confirm the APK and screenshots. Use when the user asks to ship, merge or "get it on my phone".
---

# Ship a change

1. **On a branch of its own.** Work is on `feature/<topic>` (or `refactor/<topic>`), made from an
   up-to-date `main`. Never commit to `main` directly.
   - **First change after a release:** when `OhHeckGame.VERSION` is already a tag
     (`git ls-remote --tags origin alpha-X.Y.Z` prints it), bump `VERSION` in this change.
2. **Verify** with the `verify` skill: tests, the arena if code the bots run changed, and the
   screenshots. Push and let the Preview run finish.
3. **Review the report.** `python3 tools/dev/shots.py review <branch>`. Every `CHANGED`
   shot must be one you meant; look at its picture. Open `phone-view.png` only when one of them is
   of the card table.
4. **Merge.**
   `git checkout main && git pull && git merge --no-ff <branch> -m "Merge <branch>: <what it does>"`
   - If the game changed, `<what it does>` is its line in the release notes: say it as a player would see it.
   - The merge gate hook (`tools/dev/hooks/merge_gate.sh`) runs first: it tests the branch
     and reads the preview's `compare.txt`. If screenshots changed it blocks the merge
     until the message has `[shots-reviewed]` - add it only after step 3, and list in the
     message what changed on screen.
   - End the message with the attribution lines the session asks for.
5. **Push and confirm the build.** `git push`, then
   `python3 tools/dev/shots.py build main`: it waits for the `dev-NNNN` release of
   the merge commit with `oh-heck-dev-NNNN.apk` and the screenshots, and prints its tag.
   A change outside the game (CI, dev tools, docs) builds nothing: skip the wait.
   GitHub deletes the merged branch by itself, so start the next change on a new one.
6. **Report** in a few lines: the dev build number, what changed for the player, what
   the checks showed (tests, arena, screenshots), and anything left over.
