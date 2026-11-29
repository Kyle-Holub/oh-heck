---
name: release
description: Cut an Oh Heck! release - branch release/alpha-X.Y.Z from develop, let CI build the shrunk APK, merge it into main, then start the next version's feature/ and develop/ branches with OhHeckGame.VERSION bumped. Use when the user asks to cut, make or publish a release, or to merge into main.
---

# Cut a release

A release takes everything shipped to `develop/alpha-X.Y.Z` to `main`, which always holds the newest
release, and opens the next version. Branches are never deleted (the user does that).

1. **Develop is finished.** Every change is merged into `develop/alpha-X.Y.Z` (the `ship` skill) and its
   newest dev build succeeded: `gh api repos/<owner>/<repo>/releases?per_page=5` shows a `dev-NNNN` whose
   `target_commitish` is develop's head, with the APK and the desktop jar. Nothing is waiting on
   `feature/alpha-X.Y.Z` that isn't in develop.
2. **Cut the release branch** from develop and push it:
   `git checkout -b release/alpha-X.Y.Z develop/alpha-X.Y.Z && git push -u origin release/alpha-X.Y.Z`
   - The "Android dev build" workflow builds it with R8 shrinking on (release branches only) and
     publishes it as the next `dev-NNNN`. Wait for that run to succeed and for the release to carry
     `oh-heck-dev-NNNN.apk` and `oh-heck-desktop.jar`; note the build number and the APK's size.
3. **Merge into main**, from main, in a command of its own (the merge gate hook reads it):
   `git checkout main && git pull origin main && git merge --no-ff release/alpha-X.Y.Z -m "Release alpha-X.Y.Z [shots-reviewed]"`
   - The message is `Release alpha-X.Y.Z`, `[shots-reviewed]` (the screenshots were reviewed when each
     change shipped) and the attribution lines; the gate's parser trips on long messages, so merge with
     the short one and amend it with `git commit --amend -F <file>` before pushing.
   - `git push origin main`.
4. **Start the next version** (alpha-X.Y.(Z+1)), from main:
   1. `git checkout -b feature/alpha-X.Y.(Z+1) main`, bump `OhHeckGame.VERSION`, commit
      `Start alpha-X.Y.(Z+1)` with a `[shots: title]` line (only the title shows the version), push, and
      wait for its Preview (`python3 tools/dev/shots.py review feature/alpha-X.Y.(Z+1)`: the title
      changes, nothing else is captured).
   2. `git checkout -b develop/alpha-X.Y.(Z+1) main`, then in a command of its own
      `git merge --no-ff feature/alpha-X.Y.(Z+1) -m "Merge feature/alpha-X.Y.(Z+1): start alpha-X.Y.(Z+1) [shots-reviewed]"`,
      and push it: its first dev build is the new version's.
   3. From here on, work happens on `feature/alpha-X.Y.(Z+1)`, and ships into `develop/alpha-X.Y.(Z+1)`.
5. **Report** the release's build number, the APK size, main's new head and the new version's first dev
   build; send a push notification (e.g. "alpha-1.1.2 released as dev-0174; alpha-1.1.3 started").
   Old branches stay; remind the user they can delete them on GitHub.
