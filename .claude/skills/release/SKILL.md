---
name: release
description: Cut an Oh Heck! release - tag main as alpha-X.Y.Z and let CI build the shrunk APK (the release's one build). The next version starts with its first change (the ship skill). Use when the user asks to cut, make or publish a release.
---

# Cut a release

A release is a tag on `main`, named after `OhHeckGame.VERSION`. The tag runs one build: the shrunk APK.

1. **Main is finished.** Every change for the version is merged (the `ship` skill) and the newest game
   change's dev build succeeded. `git checkout main && git pull`, and `VERSION` is the version
   to release, not yet a tag (`git ls-remote --tags origin alpha-X.Y.Z` prints nothing).
   The head commit's message must not say `[skip ci]`: GitHub would skip the tag's build too.
2. **Tag it and push the tag:**
   `git tag -a alpha-X.Y.Z -m "Release alpha-X.Y.Z" && git push origin alpha-X.Y.Z`
   - The "Android dev build" workflow builds it with R8 shrinking on (tags only) and publishes it as
     the next `dev-NNNN`. `python3 tools/dev/shots.py build alpha-X.Y.Z` waits for it (with
     `oh-heck-dev-NNNN.apk` and the screenshots) and prints its number and the APK's size.
   - Never move or reuse a pushed tag. If the build fails for want of a fix, ship the fix with the next
     version number.
3. **Don't start the next version now.** The `VERSION` bump comes with its first change (the `ship`
   skill, step 1), so it rides on a build that change needs anyway.
4. **Report** the release's build number and the APK size; send a push notification
   (e.g. "alpha-1.1.2 released as dev-0174").
