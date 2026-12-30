---
name: verify
description: Check a change to Oh Heck! before calling it done - compile and run the tests, compare the bots in the arena if code the bots run changed, and review the screenshots if anything on screen moved. Use after every change, before committing a finished piece of work.
---

# Verify a change

Run the checks that fit what changed, and report what they printed (not just "passed").

1. **Always: tests.** `tools/dev/test.sh` (add `all` for the slow BotTest too, after any
   change in `ohheck.players` or `ohheck.rules`). It compiles everything without Gradle
   and fetches libGDX itself. `TESTS PASSED` or stop and fix. Then
   `tools/dev/complexity.sh`: a method it names gets split (its parameters gathered, or its nested `?:` unpicked) before committing.
2. **Code the bots run changed: the arena.** It takes minutes, so run it only when the
   bots are likely to play differently. Look at the diff
   (`git diff main -- core/src/main/java/ohheck/players core/src/main/java/ohheck/rules core/src/arena`):
   - **Run it** when the diff changes `ohheck.players`, the arena, or existing code in
     `ohheck.rules` that a game in play goes through: dealing, bidding, legal plays,
     trick winners, scoring, `RuleSet` fields, `Match` moves or `TableView`.
   - **Skip it** when the diff only touches other packages (table, screens, campaign,
     audio, platform), or adds to `ohheck.rules` something no bot calls (a new query
     like `Match.secondHalf`, saving, sorting, names, text). Say it was skipped and why.
   - When run, a change that shouldn't touch the bots must print `ARENA IDENTICAL`.
     An AI change will differ: measure it with the `arena` skill (bands, every rule set,
     the duel, regenerated bid tables) and quote the before/after lines.
3. **A tidy-up that should change nothing on screen: a `refactor/` branch.** CI's Compare plays it and `main` through the
   same games on every push, and the merge gate waits for it to pass, so don't run the full `tools/dev/compare.sh` here too.
   Use `tools/dev/compare.sh main quick` while working. If CI names frames, run the script by hand for their pictures in
   `build/dev/compare/`: a difference is a bug in the tidy-up, even a small one. Never loosen its tolerance to pass.
4. **Anything drawn changed: screenshots.** Commit and push the feature branch (add a
   `[shots: state,state]` line to the commit message for a quick run), wait for the Preview
   run, then `python3 tools/dev/shots.py review` (it waits for the run itself).
   - `same` needs nothing. `MISSING` is a shot the last build had and this one lost.
   - Open every `CHANGED` shot's `compare-<state>.png` (before above, after below) in
     `build/dev/shots/`, and the full-size shot beside it when detail matters, and say whether it is the
     change you meant. An unexpected one is a bug - fix it before going on.
   - `build/dev/shots/phone-view.png` is the card table at a phone's size, for judging size, contrast and readability. It is
     a large image, so open it only when a `CHANGED` shot is of the table, and once.
5. **Saved formats changed:** `SavedGameTest`, `GameLogTest`, `RecordsTest` and `SaveTest`
   show the new format reads back what it writes (older formats are not read at all).
6. **Player-facing text changed:** check it against the `humanize` skill and run
   `python3 tools/dev/wording.py <changed files>`; fix or justify each flag.
7. `python3 tools/dev/imports.py` before committing (tidies imports).
