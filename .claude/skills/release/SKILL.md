---
name: release
description: Cut an Oh Heck! release - branch release/alpha-X.Y.Z from develop, let CI build the shrunk APK (the release's one build), and merge it into main. The next version's branches are made later by its first change (the ship skill). Use when the user asks to cut, make or publish a release, or to merge into main.
---

# Cut a release

A release takes everything shipped to `develop/alpha-X.Y.Z` to `main`, which always holds the newest
release. It runs one build: the shrunk APK of the release branch. Branches are never deleted (the user
does that).

1. **Develop is finished.** Every change is merged into `develop/alpha-X.Y.Z` (the `ship` skill) and its
   dev build succeeded (`python3 tools/dev/shots.py build develop/alpha-X.Y.Z` prints it). Nothing is
   waiting on `feature/alpha-X.Y.Z` that isn't in develop.
2. **Cut the release branch** from develop and push it:
   `git checkout -b release/alpha-X.Y.Z develop/alpha-X.Y.Z && git push -u origin release/alpha-X.Y.Z`
   - The "Android dev build" workflow builds it with R8 shrinking on (release branches only) and
     publishes it as the next `dev-NNNN`. `python3 tools/dev/shots.py build release/alpha-X.Y.Z` waits
     for it (with `oh-heck-dev-NNNN.apk` and `oh-heck-desktop.jar`) and prints its number and the APK's
     size.
3. **Merge into main**, from main, in a command of its own (the merge gate hook reads it):
   `git checkout main && git pull origin main && git merge --no-ff release/alpha-X.Y.Z -m "Release alpha-X.Y.Z [shots-reviewed]"`
   - The message is `Release alpha-X.Y.Z`, `[shots-reviewed]` (the screenshots were reviewed when each
     change shipped) and the attribution lines; the gate's parser trips on long messages, so merge with
     the short one and amend it with `git commit --amend -F <file>` before pushing.
   - `git push origin main`. Nothing builds on main.
4. **Don't start the next version now.** Its `feature/` and `develop/` branches, and the
   `OhHeckGame.VERSION` bump, come with its first change (the `ship` skill, step 1), so they ride on a
   build that change needs anyway.
5. **Report** the release's build number, the APK size and main's new head; send a push notification
   (e.g. "alpha-1.1.2 released as dev-0174"). Old branches stay; remind the user they can delete them
   on GitHub.
