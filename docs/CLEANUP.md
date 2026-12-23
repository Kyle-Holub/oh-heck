# The code cleanup plan

A review in December 2026 read every class that measures badly (bare numbers, long methods, parallel arrays, several jobs
in one class). This file turns it into work orders that can each be done by someone who has read nothing else. It is
temporary: delete an order when it ships, and the file with the last one.

**The aim is code a colleague can read, with nothing changed on screen, in sound, in timing or in the rules.** If an order
turns out to make a class no easier to read, skip it and say so. Fewer lines is not the aim, and neither is more classes.

## How the work runs

1. The reviewer (the main session) hands out one order at a time, at most three at once, never two from the same row of the
   "Shared files" list. Each worker has its own git worktree and branch.
2. The worker does the order, runs the checks, commits locally and reports. It does not push, merge or edit another order.
3. The reviewer reads the diff, runs `tools/dev/compare.sh` again, merges the batch, looks at the preview and ships one
   build per batch.

## Rules for every order

Read `CLAUDE.md` (Conventions) and `docs/READABILITY.md` first, then the whole class, then the order.

**Do**
- Make only the changes the order lists, with the names it gives. If something needs a name it doesn't give, choose a plain
  one that says what the number does, and list it in the report.
- Put things in this order in a class: constants, fields, constructor, methods. Group constants by what they tune.
- Give each new class a one-block `/* */` comment at the top if its name doesn't say it all, and move over the part of the old
  class's comment that is about it.
- Copy arithmetic exactly. Keep the order of operations, the `f` suffixes and the int or float type of a constant: `a * b / c`
  and `a * (b / c)` round differently. A new constant takes the literal as written, never the result of a sum you did.
- Where a quoted number turns up again in a place the order missed, use the name if it plainly means the same thing and leave it if it
  plainly doesn't. Say which in the report.
- Where an order's sum for a new constant would give a different result from the code, keep the code's sum, and say so in the report.
- Where `midX` or `midY` would change the order of a sum, leave the sum as it is.
- Use what exists: `Painter` (`tint`, `centred`, `turned`, `hanging`, `glowAt`, `lighting`, `faded`, `box`, `midX`, `midY`), `Quad`, `Pulse`, `Tween`.

**Don't**
- Change what is drawn, or the order it is drawn in, even where two orders look the same.
- Add, drop or reorder a call to a random number generator, or a sound.
- Make new objects or strings each frame. Small objects made once (in a constructor, or when a layout changes) are fine.
- Add interfaces, base classes, options, or a helper used only once that hides nothing.
- Name `0`, `1`, `2`, `/ 2`, or `% n` and `i * step` in a scatter formula. A name like `OFFSET_2` or `POINT_SIX` is worse than the number.
- Fix a bug you notice. Report it.

**Stop and report, changing nothing more, if** the code doesn't match the order (it quotes the code as it was), a quoted
number appears somewhere the order doesn't mention and you can't tell whether it means the same thing, a file outside the order needs changing, or
`compare.sh` says `DIFFERENT` and undoing your last step doesn't show why.

**Checks, all of which must pass**
- `tools/dev/test.sh` says `TESTS PASSED`; `tools/dev/complexity.sh` passes; `python3 tools/dev/imports.py` leaves nothing to tidy.
- `tools/dev/compare.sh main quick` after each step, `tools/dev/compare.sh main` at the end. It must say `IDENTICAL`. Never edit
  the tool, the recorder or its tolerance. Comparisons queue for each other, so waiting is normal.
- "Seen by" under each order says how much of the class those runs reach. Where it names a gap, read that code twice and say in
  the report how you checked it.

**Report**: what changed, names you chose, the last line of each check, the class's length before and after, anything you
stopped at or noticed, and one sentence on what is easier to read now.

## Step 0: shared pieces (done)

Several classes repeated the same few things. These are in already, so every order uses the same ones:

- `ohheck.ui.Pulse`: `record Pulse(float middle, float swing, float rate)`, with `at(float t)` giving
  `middle + swing * MathUtils.sin(t * rate)` and `at(float t, float offset)` giving `middle + swing * MathUtils.sin(t * rate + offset)`. A named
  constant like `Tween`, for the two dozen places that write `0.8f + 0.2f * MathUtils.sin(time * 2f)` inline.
- `ohheck.ui.Quad`: a four-cornered picture built up a corner at a time: `corner(float x, float y, float colour, float u, float v)`, then
  `draw(SpriteBatch batch, Texture texture)`, which starts it afresh. Replaces the `float[20]` in five classes.
- `Painter.midX(Rectangle)` and `Painter.midY(Rectangle)`, static, for `r.x + r.width / 2`.
- Constants and fields that sit between methods move to the top, in every class no order touches (`Palette`, `OptionsScreen`,
  `StatsPage`, `GameDetails`, `BadgesPage`, `BidPopup`, `BaseScreen`, `Painter`, `Wording`).
- Small fixes: the chips `ScoresPage` builds for `StatsPage` and `GameDetails` move to `ChipRow`; `ScoreCard.draw` hands the rows' old
  places to a `placeBefore` method; `Counters.tally` hands each mark's place to its own method.

## Shared files

Orders in one row touch a common file, so only one of them is out at a time.

| File | Orders |
|---|---|
| `ChapterView` | 6 |
| `FallingCards`, `SparkleField` | 12 |
| `Corridor`, `ChampionsDoor` | 10, 11 |
| `TableState` | 14, 17 |
| `TableRenderer` | 14, 15 |

## Batches

| Batch | Orders | Ships as |
|---|---|---|
| Loading | 23, 24 | one build |

Orders 1 and 2 were the trial. Both came back clean, so the rest go out as written.

# The orders

Lines of the form `code` → `NAME` give the constant for a number quoted as it stands in the code now.

## 23. Assets

**Problem:** the constructor is 124 lines and the class also draws small textures by hand and cuts up card sheets. The list of pictures itself is fine.

**Do**
- New `ui/CardFaces implements Disposable`: the dressed deck's faces and their blurred copies. It takes `faces`, `blurred`, `faceSheet`, `faceSheetBlur`, `dressedFaces`, `dressFaces` (as `dress(Cosmetic c)`), `disposeFaces`. `Assets.face` and `blurredFace` call it.
- New `ui/DrawnTextures`: static `fadeDown()`, `whitePixel()` and `stroke(int w, int h)`.
- Shared loading helpers (`loose`, `smooth`, `rgba`, `blurred(Pixmap, …)`, `linear`) become static in a small `ui/Textures`, used by all three.
- In the constructor, order the lines as the fields are declared, and group both: table, cards, campaign, hall, tavern, menus, words, icons, frames, fonts. Name 13 and 4 as `Rank.values().length` and `Suit.values().length`.

**Must not change:** field names (used everywhere), which pictures load at the start and which on demand, filters and wrapping.
**Seen by:** very well. Also run the app's screenshot run once: a picture that fails to load stops it.

## 24. Audio

**Problem:** the music and its muffled copy are two nullable fields handled side by side through six methods.

**Do**
- New `platform/MuffledMusic implements Disposable`: the track and its low-passed copy, kept in step. It takes `music`, `muffled`, `muffle`, `muffleTarget`, the `MUSIC_` and `MUFFLE_FADE` constants, the second `try` of the constructor, `update`, `level` and `startMusic`, with `muffle(boolean on)` and `level(float volume)`.
- `Audio` keeps the effects, buzzes and settings. The effects' loading loop becomes `load(Effect e)`; the two disposing loops become one helper.
- `Effect` and `Buzz` at the top, constants before fields.

**Must not change:** a missing file is logged and the game goes on; the copy starts at the track's position.
**Seen by:** every sound and music call is in the comparison's log, but its music never plays by itself: read `update` and `startMusic` twice, and say it needs a listen on a phone.

# Left alone

Read, and not worth changing: they already read well, or splitting them would only move the reader about.

- **Clear as they are:** `ChapterView` and `MapView` (long, but one named mode at a time), `Table`, `OhHeckGame`, `HandResults`, `Stopwatch`, `DealerPick`, `TableView`, `HabitEnvelope`, `TitleScreen`, `OptionItem`, `DifficultyOption`, `TipBubble`.
- **Data, not logic:** `TrickShots`, `OptionsScreen.options`, `TableState`, `MenuItem`, `Style`, `Palette`.
- **Tested and compact:** `MatchCodec`, `Blur`, `Playout`, `Summary`, the bots.
- **Done in earlier builds:** `ChapterClearedScreen`, `PrizeCard`, `NoticeBoard`, `BoardPaper`, `Roster`, `Fireworks`, `Match`.
- **Barely reached by the comparison, and fine:** `ShotPanel` (28% of lines), `ChallengeView` (52%), `PracticeGuide` (62%).
