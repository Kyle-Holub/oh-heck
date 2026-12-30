---
name: arena
description: Measure an Oh Heck! AI change in the seeded arena - run the bots against main's, read the win rates against each level's band, check every rule set and the duel, regenerate the bid tables when the odds move, and report before and after. Use whenever bots, bidding, play, Style, Difficulty, RuleSet or anything a bot reads changes, and before shipping such a change.
---

# Measure an AI change in the arena

The arena plays bots against bots on seeded, duplicate deals (seats rotate, so luck cancels
out). Code that leaves the bots alone gives byte-identical results; a bot change shows exactly
what moved. `tools/dev/arena.sh` compiles this tree and a reference commit (main's newest by
default), runs both, and diffs them. Report the numbers it printed, not just "passed".

## 1. Before you change anything

On the feature branch, before editing, run `tools/dev/arena.sh` once and keep the output
(`build/dev/arena-ref.txt` holds main's numbers). It must say `ARENA IDENTICAL`; if it
doesn't, something already moved the bots - find out what before going on.

## 2. While iterating

`tools/dev/arena.sh main quick` (players 20, levels 60) is a smoke check in
about a minute. Use it to compare ideas; don't judge a change on quick numbers alone.

## 3. Judge the change

Run the full checks and read the `<` (main) and `>` (this tree) lines of each diff:

| Run | Command | What to read |
|---|---|---|
| Roster and levels | `tools/dev/arena.sh` | each player's `wins` vs 3 Normal, and the `Easy`, `Normal`, `Hard (all four)` summaries |
| Every rule set | `tools/dev/arena.sh main variants` | each level under all 24 rule sets (`== UP/8`, `== UP_AND_DOWN/13/big/blind` ...) plus each champion twist (`== UP/8/momentum`, `== UP/8/pick` ...), broken trumps (`== UP/8/broken`) and chapter 3's house rules (`== UP/8/blind/broken`) |
| Duels | `tools/dev/arena.sh main duel` | the levels and the roster one-on-one under the duel's rules (only if duels or anything they use changed) |
| Three-handed | `tools/dev/arena.sh main trio` | the levels and the roster against two plain Normal players (only if three-handed play or anything it uses changed) |
| Seats | `java -cp "$DEV/arena-new:$CP" ohheck.players.Arena seats 300` (slow, about 30 minutes on 4 cores) | each campaign table's lineup in every seating, on the same deals: each player's wins at left, across and right, and the `fixed edge` the old fixed seat gave them (only if seating or campaign lineups changed) |

A chapter's own duel adds its house scoring and twist to the duel rules: pass its code after the count, e.g.
`java -cp "$DEV/arena-new:$CP" ohheck.players.Arena duel 200 UP/5/big/short/momentum/pick` (after `source tools/dev/env.sh`
and `compile_tree "$ROOT" "$DEV/arena-new"`).

Win-rate bands, as wins against three plain Normal players (`players`). These are today's
numbers with some room; tighten them if a level should feel different:

| Level | Band | Today |
|---|---|---|
| Easy (Edmund, Barnaby, Nathaniel, Horatio) | 3-15% | 5-13% |
| Normal (Rupert, Phillip, Cornelius, Oswald) | 14-30% | 17-25% |
| Hard (Wilfred, Virgil, Mortimer, Percival) | 33-52% | 36-47% |

Three-handed, as wins against two plain Normal players (`trio`). Fewer rivals squeeze the levels
together, so these are today's numbers with some room, not the four-seat bands scaled:

| Level | Band | Today |
|---|---|---|
| Easy | 12-26% | 16-23% |
| Normal | 24-40% | 28-33% |
| Hard | 44-65% | 49-59% |

Rules (from CLAUDE.md):
- Every player stays in their level's band, and the levels stay in order (Easy < Normal < Hard).
- **Player ids are permanent:** never renumber or reuse one.
- **Don't make Easy harder.** An Easy player's wins must not rise, even inside the band.
- A change aimed at one rule set must not drag another out of its band: check `variants`.
- A player's habit (`Style`) should still show: its `exact`, `over`/`under` columns should keep
  their character (Barnaby overbids, Edmund underbids, and so on).

Other experiments, run like `seats` above or as `./gradlew core:arena -Parena="<experiment> N [rules code]"`: `levels N` (the levels
against each other), `vs N` (head to head), `effort N` (Hard at half, normal and double thinking).

## 4. When the bid odds move

`BidTable.java`, `DuelBidTable.java`, `KeepBidTable.java` and `TrioBidTable.java` are generated; never edit them by hand, and never open or
print them: they are up to 8,000 tokens of numbers each. `git diff --stat` shows whether one moved.
- `./gradlew core:arena -Parena="learn 20000"` regenerates `BidTable.java`.
- `./gradlew core:arena -Parena="learn-duel 20000"` regenerates `DuelBidTable.java`.
- `./gradlew core:arena -Parena="learn-keep 20000"` regenerates `KeepBidTable.java` (chapter 1's duel, `UP/5/momentum/keep`).
- `./gradlew core:arena -Parena="learn-trio 20000"` regenerates `TrioBidTable.java`.

Without Gradle: `source tools/dev/env.sh && compile_tree "$ROOT" "$DEV/arena-new" && java -cp
"$DEV/arena-new:$CP" ohheck.players.Arena learn 20000`. Then re-run step 3: the new table is part
of the change.

## 5. After the change

- Bots playing differently can change the scripted screenshot game; if the screenshot run
  stops finding its states, replace the seed (see `docs/SCREENSHOTS.md`).
- The practice round's hands 3-4 use real bots: `tools/dev/test.sh` must still pass
  `PracticeRoundTest` (the weak hand wins nothing, the dealer always has a barred bid).
- Run `tools/dev/test.sh all` (BotTest is slow but covers the bots).

## 6. Report

In the reply and the commit message, quote the before and after lines that moved (players
and level summaries, and any rule set that left its band), say which bands they sit in, and
whether Easy got harder (it must not). If the change wasn't meant to touch the bots, the whole
report is the line `ARENA IDENTICAL to main`.
