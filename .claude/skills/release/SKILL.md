---
name: release
description: Cut an Oh Heck! release - one command builds main's shrunk APK, publishes it and tags it alpha-X.Y.Z. The next version starts with its first change (the ship skill). Use when the user asks to cut, make or publish a release.
---

# Cut a release

A release is `main`'s head, built shrunk, published and then tagged `alpha-X.Y.Z` (`OhHeckGame.VERSION`) by
the "Android dev build" workflow. Nothing in it needs the user, and nobody pushes tags by hand.

1. **Main is finished.** Every change for the version is merged (the `ship` skill) and the newest game
   change's dev build succeeded.
2. **Release it:** `python3 tools/dev/shots.py release`. It starts the build of `main` on GitHub, waits for it
   and prints its `dev-NNNN` and the APK's size.
   - The build refuses a version already tagged: then `VERSION` still needs its bump, in a change of its own.
   - It publishes only if the Tests run of `main`'s head passed. If that run failed by chance (a download),
     rerun it (`gh run rerun <id> --failed`), then release again.
   - If the build fails, nothing is tagged: fix it, ship the fix and run it again.
3. **Check the tag:** `git ls-remote --tags origin alpha-X.Y.Z` prints `main`'s head.
   - Read the notes it published (`gh api repos/{owner}/{repo}/releases/tags/dev-NNNN --jq .body`). To reword them,
     run `notes.yml` on `main` with `inputs[build]` and `inputs[notes]` (all but the first line): sessions can't edit releases.
4. **Don't start the next version now.** The `VERSION` bump comes with its first change (the `ship`
   skill, step 1), so it rides on a build that change needs anyway.
   To mend an old release, branch from its tag.
5. **Report** the release's build number and the APK size; send a push notification
   (e.g. "alpha-1.1.2 released as dev-0174").
