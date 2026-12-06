---
name: ship
description: Take a finished Oh Heck! change from a feature/ or refactor/ branch to a published dev build - verify, push, review the preview screenshots, merge into develop, confirm the APK and desktop jar. Use when the user asks to ship, merge, release or "get it on my phone".
---

# Ship a change

1. **On the version's branch.** Work is on `feature/alpha-X.Y.Z`, the one working branch for
   the current `develop/alpha-X.Y.Z` (start it from develop if it doesn't exist; after a
   merge, keep using it). Never commit to `develop/`, `release/` or `main` directly.
   - **First change after a release:** when main's `OhHeckGame.VERSION` is already released
     (main's head is its `Release alpha-X.Y.Z` merge), the next version has no branches yet.
     Make `feature/alpha-X.Y.(Z+1)` from main and bump `OhHeckGame.VERSION` in this change;
     at step 4 make `develop/alpha-X.Y.(Z+1)` from main (`git checkout -b`) and merge into it.
2. **Verify** with the `verify` skill: tests, the arena if code the bots run changed, and the
   screenshots. Push and let the Preview run finish.
3. **Review the report.** `python3 tools/dev/shots.py review <branch>`. Every `CHANGED`
   shot must be one you meant; look at its picture. Check `phone-view.png` for anything
   the player has to see.
4. **Merge.**
   `git checkout <develop branch> && git pull && git merge --no-ff <branch> -m "Merge <branch>: <what it does>"`
   - The merge gate hook (`tools/dev/hooks/merge_gate.sh`) runs first: it tests the branch
     and reads the preview's `compare.txt`. If screenshots changed it blocks the merge
     until the message has `[shots-reviewed]` - add it only after step 3, and list in the
     message what changed on screen.
   - End the message with the attribution lines the session asks for.
5. **Push and confirm the build.** `git push`, then
   `python3 tools/dev/shots.py build <develop branch>`: it waits for the `dev-NNNN` release of
   the merge commit with `oh-heck-dev-NNNN.apk` and `oh-heck-desktop.jar`, and prints its tag.
6. **Report** in a few lines: the dev build number, what changed for the player, what
   the checks showed (tests, arena, screenshots), and anything left over.
