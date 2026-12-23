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
- Use what exists: `Painter` (`tint`, `centred`, `turned`, `hanging`, `glowAt`, `lighting`, `faded`, `box`, `midX`, `midY`), `Quad`, `Pulse`, `Tween`.

**Don't**
- Change what is drawn, or the order it is drawn in, even where two orders look the same.
- Add, drop or reorder a call to a random number generator, or a sound.
- Make new objects or strings each frame. Small objects made once (in a constructor, or when a layout changes) are fine.
- Add interfaces, base classes, options, or a helper used only once that hides nothing.
- Name `0`, `1`, `2`, `/ 2`, or `% n` and `i * step` in a scatter formula. A name like `OFFSET_2` or `POINT_SIX` is worse than the number.
- Fix a bug you notice. Report it.

**Stop and report, changing nothing more, if** the code doesn't match the order (it quotes the code as it was), a quoted
number appears somewhere the order doesn't mention and might mean something else, a file outside the order needs changing, or
`compare.sh` says `DIFFERENT` and undoing your last step doesn't show why.

**Checks, all of which must pass**
- `tools/dev/test.sh` says `TESTS PASSED`; `tools/dev/complexity.sh` passes; `python3 tools/dev/imports.py` leaves nothing to tidy.
- `tools/dev/compare.sh main quick` after each step, `tools/dev/compare.sh main` at the end. It must say `IDENTICAL`. Never edit
  the tool, the recorder or its tolerance. Comparisons queue for each other, so waiting is normal.
- "Seen by" under each order says how much of the class those runs reach. Where it names a gap, read that code twice and say in
  the report how you checked it.

**Report**: what changed, names you chose, the last line of each check, the class's length before and after, anything you
stopped at or noticed, and one sentence on what is easier to read now.

## Step 0: shared pieces (done by the reviewer first)

Several classes repeat the same few things. These go in before any order starts, so all orders use one version:

- `ohheck.ui.Pulse`: `record Pulse(float middle, float swing, float rate)`, with `at(float t)` giving
  `middle + swing * MathUtils.sin(t * rate)` and `at(float t, float offset)` giving `middle + swing * MathUtils.sin(t * rate + offset)`. A named
  constant like `Tween`, for the two dozen places that write `0.8f + 0.2f * MathUtils.sin(time * 2f)` inline.
- `ohheck.ui.Quad`: a four-cornered picture built up a corner at a time: `corner(float x, float y, float colour, float u, float v)`, then
  `draw(SpriteBatch batch, Texture texture)`, which starts it afresh. Replaces the `float[20]` in five classes.
- `Painter.midX(Rectangle)` and `Painter.midY(Rectangle)`, static, for `r.x + r.width / 2`.
- Constants and fields that sit between methods move to the top, in every class no order touches (`Palette`, `OptionsScreen`,
  `StatsPage`, `GameDetails`, `BadgesPage`, `BidPopup`, `BaseScreen`, `Painter`, `Wording`).
- Small fixes: the chips `ScoresPage` builds for `StatsPage` and `GameDetails` move to `ChipRow`; `ScoreCard.draw` hands the rows' old
  places to a `placesBefore` method; `Counters.tally` hands each mark's place to its own method.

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
| Trial | 1, 2 | one build |
| Menus | 3, 4, 5 | one build |
| Chapter | 6, 7, 8, 9 | one build |
| Effects | 10, 11, 12, 13 | one build |
| Table | 14, 15, 16, 17 | one build |
| Table's shows | 18, 19, 20, 21, 22 | one build |
| Loading | 23, 24 | one build |

The trial decides how the rest goes. If its orders come back clean, hand out the next batch as written. If not, fix the orders
(or this list of rules) before handing out more.

# The orders

Lines of the form `code` → `NAME` give the constant for a number quoted as it stands in the code now.

## 1. ChapterMap (trial)

**Problem:** three jobs in one class: the map's perspective, the brass road, and the medallions. The road's dots are four arrays
that share an index, and the middle of a marker is worked out in nine places.

**Do**
- New `screens/BrassRoad` (package-private, final), made with the `Painter`. It takes `TRAIL_FROM`, `ROAD`, `GROOVE`, `STEP`, `PER_SEGMENT`,
  `GROOVE_SHADE`, `BRASS_DULL`, `aheadFrom` and `nearMarker`, `spline`, `point`, `visible`, `walked`, `segment`, `aheadEnd`. Its methods: `lay(Rectangle[] markers, float w, float top)`
  (the second half of `layout`), `draw(Campaign progress, float inked, float ahead)` (was `drawTrail`) and `tip(float ahead, Vector2 tip)` (was `roadTip`).
- The arrays become `private record Dot(float x, float y, int leg, boolean hidden)` in a `List<Dot>`, cleared and refilled by `lay`.
  `MAX_DOTS` goes: five legs of 120 can't reach it.
- `AT` and `TRAIL_FROM` become `record Spot(float across, float up)`, nested in `ChapterMap`: `SPOTS` (all five) and `BrassRoad`'s `COMES_FROM`. `spline` becomes
  `curve(float p0, float p1, float p2, float p3, float t)`, called once for `across` and once for `up`.
- New `screens/MapSheet`: a map lying flat or tilted, seen through the eye. It takes `FOCAL`, `STRIPS`, `mapX`, `mapY`, `tiltCos`, `tiltSin`, `mapDistance`, `mapColour`,
  `strips` and `corner` (using `Quad`). Methods: `at(float midX, float midY)`, `tilted(float tilt, float distance)`, `lit(float light)`, each returning `this`, and
  `draw(Texture map, float w, float h)`. `drawMap` and `drawGauntletMap` each become one chained call; the second is `tilted(0, MapSheet.FOCAL).lit(1)`.
- `ChapterMap` keeps the markers, labels and lamp, and passes `drawTrail` and `roadTip` on to the road. Use `Painter.midX` and `midY` for every middle.

**Names**
- `0.15f * MathUtils.sin(opened * MathUtils.PI)` → `POP`
- `width * 0.6f` → `JOIN_OVERLAP` (in `BrassRoad`)
- `segment(i, 1.5f, -2, GROOVE, GROOVE_SHADE)` → `GROOVE_X`, `GROOVE_Y`
- `SEAL * SEAL * 0.25f` → `MARKER_REACH_SQUARED`, holding all three factors
- `0.3f * alpha` → `LAMP_STRENGTH`; `0.35f * alpha` → `EMBER_STRENGTH`; `0.6f * alpha` → `FLIGHT_GLOW`
- `cy + SEAL / 2 + 34` → `NUMERAL_RISE`; `cy - SEAL / 2 - 12` → `LOCKED_DROP`; `cy - SEAL / 2 - 10` → `STYLE_DROP`
- `cy + ARENA_RING + 24` → `NAME_RISE`; `cy - ARENA_RING - 4` → `SOON_DROP`
- font sizes: `1.5f` (three uses, two of them text) → `TITLE_TEXT`; `0.95f` → `NOTE_TEXT`; `1.2f` → `STYLE_TEXT`

**Must not change:** the road draws every groove before any brass; labels stay a separate call from medallions.
**Seen by:** well (tour, and most wanders).

## 2. HalfwaySlate (trial)

**Problem:** `drawSlate` does the slate, the rows and the marks in 32 lines, with about 30 bare numbers.

**Do**
- Split `drawSlate`: it works out where the slate is and draws it with its title, then calls `drawRows(Match m, List<Integer> ranked, float t, float rowsTop)` and
  `drawMarks(float shown, float rowsTop, int rows)`. The slate's left edge becomes the field `slateX`. The body of the row loop becomes
  `writeRow(Match m, int seat, float rowY, float written)`.
- `layout.h / 2 + SLATE_H` appears three times: a private method `offScreen()`.

**Names**
- `0.45f * Math.min(SLATE_IN.progress(t), 1 - SLATE_OUT.progress(t))` → `ROOM_DIM`
- `w / 2 + SLATE_W / 2 + 70` → `DECK_BESIDE`; `layout.centreY() - SLATE_H / 2 + 40` → `DECK_RAISED`
- `(BELL_H + 40) * in` → `BELL_HANGS`; `(BELL_H + 60) * out` → `BELL_LEAVES`
- `MathUtils.sin(t * 9f)` → `SWING_RATE`; `Math.exp(-t * 1.6f)` → `SWING_DIES`; `0.5f * in * (1 - out)` → `BELL_GLOW`
- `y + SLATE_H - 30` → `TITLE_DROP`; `y + SLATE_H - 78` → `ROWS_DROP`; `x + 70` → `NAMES_X`; `x + SLATE_W - 50` → `SCORES_INSET`
- `writing.set(left - 4, rowY - ROW_H + 8, (right - left + 8) * p, ROW_H)` → `CHALK_SPILL` for the 4 (and `2 * CHALK_SPILL` for the second 8), `ROW_SINK` for the first 8
- `paint.serif(1.5f, CHALK)` → `TITLE_TEXT`; `paint.serif(1.35f, CHALK)` → `ROW_TEXT`
- `float markX = x + 30` → `MARKS_X`; `rowsTop - 26` → `CROWN_DROP`; `- 30, MARK, MARK)` → `TANKARD_DROP`; `MARK * 0.75f` → `CROWN_H`
- `(1 - in) * 60` → `DECK_SLIDE`; `stack(cx, y, 52, 0)` → `Card.COUNT`; `ch * 0.34f` → `BAND_OF_DECK`; `open * 50` → `WRAPPER_PARTS`; the 2 in `cw / 2 + 2` → `BAND_OVERHANG`

**Must not change:** `LENGTH`, `ROWS_FROM`, `ROW_EVERY`, `rows` and `marksAt`, which the sounds are timed by.
**Seen by:** well (tour's halfway screens; season).

## 3. PlayMenuScreen

**Problem:** three things share one screen: the cards, the tutorial question, and the menu held as a picture that pitches away.

**Do**
- New `screens/TutorialAsk`: the panel that offers the practice round. It takes the `Ask` enum, `askFor`, `ASK_IN`, `RISE`, every `ASK_` constant and the four `TITLE`/`LINE` strings,
  `askPanel`, `teachButton`, `skipButton`, `drawAsk` (as `draw(float w, float h)`), `tapAsk` (as `tap(float x, float y)`), and has `askIfNew()`, `askForHelp()`, `skipTutorial()`,
  `restart()` (sets its clock to 0, for `show`), `update(float step)`, `showing()`, `opening()` (showing and not yet done), `dismiss()` and `stateTag()` ("ask" or "skipped").
  The screen keeps its public `askIfNew`, `askForHelp` and `skipTutorial`, each a one-line call: `OhHeckGame` and the tour use them.
- New `screens/MenuPicture implements Disposable`: the menu drawn once into a buffer and shown tilted. It takes `snapshot`, `snapped`, `FOCAL`, `STRIPS`, `snap`, `drawTilted`, `corner`
  (using `Quad`). Methods: `forget()`, `taken()`, `take(Viewport viewport, Runnable menu)`, `draw(float tilt, float lift, float w, float h)`, `bottom(float tilt, float lift, float h)` (the sum now
  assigned to `bottom` in `draw`) and `dispose()`.
- `drawMenu` (34 lines): count the cards in `cardsShown()`; move the matrix and card drawing for one card to `growCard(Choice c, Rectangle r, float p, float away)`.
- `draw` hands its second half to `drawPitch()`. `icon` becomes a `switch` expression.

**Names**
- `0.6f * pitch` → `PITCH_DARK`; `pitch * 4` → `EDGE_IN`; `-h * 0.6f` → `HAZE_BELOW`
- `shadow(x, y, 6, alpha)` → `CARD_LIFT`; `y + CARD_H / 2 - 12` → `ICON_DROP`; `y + CARD_H - 50, CARD_W, 28` → `TITLE_DROP`, `TITLE_H`
- `py + ph - 24` → `TITLE_DROP` (in `TutorialAsk`); `py + ph - 80` → `LINE_DROP`; `py + 20` → `BUTTONS_RISE`; `ASK_BUTTON_W, 46` → `BUTTON_H`; `ASK_BUTTON_W / 2 - 8` → `BUTTONS_APART`
- `CARD_W * 98 / 73` → `CARD_W * Assets.CARD_H / Assets.CARD_W`

**Must not change:** the order in `tap`: pitching, asking, back, resume, help, cards.
**Seen by:** tour and wanders, 95%.

## 4. ResumeView

**Problem:** the card, the game's details and the blurred table behind are one class; names, scores and "is it you" are three arrays.

**Do**
- `names`, `scores`, `yours` and `rows` become `private record Row(String name, String score, boolean you)` in a `List<Row> standings`, filled by `describe`.
- New `screens/BlurredTable implements Disposable`: the table in progress, sharp and out of focus. It takes `sharp`, `blurred`, `spare`, `captured`, `DOWNSCALE`, `BLUR_PASSES`, `DIM`, `capture`, `allocate`, `buffer`,
  `whole`, and `drawBackdrop` as `draw(float in, float focus, float w, float h)`; `forget()` sets `captured` to false. `ResumeView` keeps `capture()`, `drawBackdrop` and `dispose()` as calls to it.
- `leave`, worked out twice, becomes a private method `leaving()`.
- `tap` always returns true and its caller ignores it: make it `void`.
- `drawDetails` splits off `drawStandings(float top, float a)`; `drawCard` splits off `placeCard(float open, float leave, float w, float h)`.

**Names**
- `card.width * 0.25f` → `GLOW_BESIDE`; `card.height * 0.15f` → `GLOW_BELOW`; `card.width * 1.5f` → `GLOW_W`; `card.height * 1.3f` → `GLOW_H`; `0.35f * open * a` → `GLOW_STRENGTH`
- `card.height / 2 - 12` → `ICON_DROP`; `card.height - 50, card.width, 28` → `TITLE_DROP`, `TITLE_H`; `top - 62 - EMBLEM` → `FACE_DROP`
- `cx, top - 132` → `HEADING_DROP`; `cx, top - 150` → `WHERE_DROP`; `cx, top - 180` → `WHEN_DROP`; `y = top - 200` → `ROWS_DROP`
- `left - 6, y, right - left + 12` → `ROW_SPILL` (and `2 * ROW_SPILL`); `y + ROW_H - 5` → `ROW_TEXT_DROP`; `0.14f * a` → `YOUR_ROW_GLOW`; `card.y + 22` → `BUTTON_RISE`
- `paint.ui(0.85f` → `NOTE_TEXT`; `a * 0.8f` → `NOTE_FADE`; `BIG_H * 73 / 98` → `BIG_H * Assets.CARD_W / Assets.CARD_H`

**Must not change:** the two `MathUtils.random()` calls in each burst of `playOn`, x before y.
**Seen by:** tour and wanders.

## 5. CollectionPage

**Problem:** the three shelves repeat each other's title, pop and caption sums, and 43 bare numbers hide the layout.

**Do**
- `shelfTitle(String title, float cx, float top)` for the three `paint.centred(paint.serif(1.3f, Palette.GOLD_LIGHT), …, cx, top - 6)` lines.
- `popped(Picker p)` for `1 + POP_SIZE * (1 - POP.progress(time - back.since))` and its twin for the felt.
- `drawFaces` (25 lines) hands its loop to `dealRun(float cx, float cy, boolean has)`; `drawFeltSwatch` hands the cloth itself to `drawCloth(float x, float y, float sw, float sh)`.
- `drawChosenBack` hands the shine to `drawShine(float x, float y, float cw, float ch, float near)`.
- `LOCKED_FELT` moves up with the other constants. `Picker` stays an inner class.
- `private static final Pulse GLOWING = new Pulse(0.75f, 0.25f, 3f)` replaces `pulse()`.

**Names**
- `page.width * 0.28f` → `BACKS_X`; `page.width * 0.72f` → `FELT_X`; `paint.serif(1.3f` → `TITLE_TEXT`; `top - 6` → `TITLE_DROP`
- `rowW * 1.4f, FACE_H * 1.6f` → `RUN_GLOW_W`, `RUN_GLOW_H`; `0.6f * pulse()` → `RUN_GLOW`; `0.8f * pulse()` → `CLOTH_GLOW`
- `cx - cw * 1.5f, y - ch * 0.3f, cw * 3f, ch * 1.55f` → `BACK_GLOW_BESIDE`, `BACK_GLOW_BELOW`, `BACK_GLOW_W`, `BACK_GLOW_H`
- `cx - sw * 1.1f, y - sh * 0.3f, sw * 2.2f, sh * 1.6f` → `CLOTH_GLOW_BESIDE`, `CLOTH_GLOW_BELOW`, `CLOTH_GLOW_W`, `CLOTH_GLOW_H`
- `cw * 0.35f` → `SHINE_W`; `0.6f * near` → `SHINE_STRENGTH`; `x - 3, y - 3, sw + 6, sh + 6` → `RIM_W` (and `2 * RIM_W`)
- `shadow(x, y, 6` → `CARD_LIFT`; `shadow(x, y, 8)` → `CHOSEN_LIFT`; `y + 9` → `CAPTION_RISE`; `y - 26` → `NEEDS_DROP`; `float since = -10` → `LONG_AGO`
- `FACE_H * 73 / 98` → `FACE_H * Assets.CARD_W / Assets.CARD_H`, and the same for `BACK_H * 73 / 98`

**Seen by:** 87%. The gap is owning looks: read `owned` branches twice.

## 6. StageHall

**Problem:** 416 lines and four jobs: the row of doors, their seals, the padlock springing off, and the open doorway the camera dives through.
Three arrays share the door's index.

**Do**
- New `screens/DoorSeals`: the seals at a door's foot. It takes `SEAL_ICON`, `SEAL_GAP`, `RING`, `RING_GAP`, `RULE_W`, `RULE_H`, the `Stamp`, `drawSeals`, `drawSeal`, `sealX` and `drawRing`. Methods: `show(Chapter c)`,
  `stamp()`, `update(float dt)`, `draw(Campaign progress, Door d, float cx, float cy, float alpha)`. `StageHall.stamp()` stays as a call to it.
- New `screens/OpenDoorway`: a door swung open and the dive through it. It takes `DOOR_LENGTH`, `DIVE`, `DOOR_FLASH`, `DIVE_SCALE`, `DOOR_SWING`, `DOORS`, `PAN`, all `DOORWAY_` constants, `doorway`, `opening`, `zoom`, `doorwayFit`, `zoomSpot`, `screenCentre`,
  `door`, `doorFor`, `drawOpeningDoors`, `softenEdges`, the part of `update` that flies, and the part of `draw` that sets the zoom.
  `ChapterView` reads `StageHall.DIVE` and `StageHall.DOOR_FLASH`: point it at `OpenDoorway`.
- New `screens/PadlockDrop`: a padlock springing off. It takes `SPRING`, `DROP`, `SPRING_RISE`, `SPRING_TURN`, `DROP_FALL`, `READY_GLOW`, `unlocking`, `unlockFor`, `unlockSprung`, `dropPadlock` and `readyGlow`.
- `arches`, `notes` and `lockLines` become `private static final class Arch { final Rectangle at; String note, lockLine; }`, one per step.
- `draw` (37 lines): one door's turn in the loop becomes `drawDoor(int i, float x, float base, float w)`; `face` splits into `openFace` and `lockedFace`.
- The parameter `progress` of `draw` hides the field: set the field, then use only that. Same for `time`.

**Names**
- `(top - PLAQUE_H) / 2 - 14` → `ROW_DROP`; `(1 - rise) * 30` → `RISE`; `rise * 0.45f` → `LOCKED_AURA`; `PLAQUE_H * 0.46f` (twice) → `ICON_AT`; `a.height * 0.45f` → `DIVE_AT`
- `0.8f + 0.2f * MathUtils.sin(time * 2f)` → `Pulse NEXT_GLOWS`; `0.65f + 0.35f * MathUtils.sin(time * 3f)` → `Pulse LOCK_GLOWS`; `2.5f * alpha * pulse` → `LOCK_GLOW`
- `top - 40` → `NUMERAL_DROP`; `top - 66` → `TITLE_DROP`; `x + 16, y + LOCK_ALONE_Y, PLAQUE_W - 32, 20` → `TEXT_INSET` (it is 16 already) and `LOCK_LINE_H`
- `shade = 0.42f` → `UNWON_SHADE`; `alpha * 0.85f` → `UNWON_ALPHA`; `0.45f * alpha` → `RULE_ALPHA`; `1 - 0.45f * open` → `LEAF_SHADE`; `3 * DOORS.progress(doorFor)` → `FACE_FADES`

**Must not change:** the matrix set before `dressing.drawWall` and put back after `drawHangings`; the opening door is drawn in its place in the row.
**Seen by:** 90%; ringed seals and the padlock drop are in the tour, but check `sealX` for a door with a ring by hand.

## 7. HallDressing

**Problem:** the bunting's shape is four fields set before each use, and `drawBunting` draws both rope and flags.

**Do**
- `swagLeft`, `swagRight`, `swagY`, `swagSag` stay fields, set by a new `stretch(float left, float right, float top, boolean rightSide)`.
- `drawBunting` calls `stretch`, `drawRope()`, then `drawFlag(Chapter c, int k, int flags, float time)` for each flag not lost.
- The end pennants in `drawRail` become `endPennants(Chapter c, float w, float y, Rectangle[] doors, float time)`.

**Names**
- `top * 0.6f` → `LAMP_Y`; `FLAG * 0.38f` → `FLAG_EMBLEM_AT`; `PENNANT_H * 0.4f` → `PENNANT_EMBLEM_AT`; `SIGN * 0.45f` → `SIGN_EMBLEM`; `chains ? 0.7f : 1` → `CHAINS_CLOSER`
- `(k * 37 % 11 - 5) * 0.8f` is a scatter formula: leave it.

**Seen by:** well (every hall and board).

## 8. BriefingView

**Problem:** tips over the hall and a stage's row of cards are different views in one class; `panel` and `smallCard` lay the same card twice.

**Do**
- New `screens/StageBriefing`: a stage's cards, box of text and button. It takes `stageText`, `stageSize`, `goButton`, `STAGE_CAPTION_H`, `SMALL_W`, `SMALL_H`, `ICON`, `PANEL_GAP`, `GILT`, `FIT_PAD`, the `STAGE_TEXT` constants, `drawStage`, `panel`, `fit`, `stageTextSize`,
  `championBadge`, `icon`, `smallCard`. Methods: `show(Briefing b)`, `goAt(float x, float y)`, `draw(float laid, float w, float h)`. `BriefingView` keeps the tips and what is showing.
- `layCard(float cx, float cy)` for the shadow and face both kinds of card draw.
- `panel` splits: choose the icon in `iconOf(Briefing.Picture picture)`, then `iconCard` (was `smallCard`) or `figureCard`.

**Names**
- `boxTop = 12 + STAGE_CAPTION_H` → `BOX_RISE` (every bare 12 in `drawStage`); `(1 - laid) * 30` → `CARDS_RISE`; `top - 22 + rise` → `HEADING_DROP`; `boxTop + top - 50` → `HEADING_ROOM`
- `float bw = 180` → `BUTTON_W`; `w - 60 - bw - 16` → `2 * EDGE` and `BOX_GAP`; `assets.panel, 30, 12` → `EDGE`; `boxW - 44` → `2 * TEXT_INSET`; `STAGE_CAPTION_H - 44` → `BUTTON_H`; `STAGE_CAPTION_H - 18` → `TEXT_DROP`
- `52, 12 + STAGE_CAPTION_H` → `EDGE + TEXT_INSET`
- `shadow(x, y, 4)` → `CARD_LIFT`; `fit(2.6f, p.figure()` → `FIGURE_TEXT`; `paint.ui(0.85f` → `NOTE_TEXT`; `paint.ui(0.7f` → `NOTE_TEXT_WRAPPED`; `stageSize -= 0.05f` → `STAGE_TEXT_STEP`

**Must not change:** the backdrop is drawn twice on purpose, to be darker.
**Seen by:** well (tour's briefings).

## 9. SealWhirl

**Problem:** `draw` works out and draws the dark, the seal, the fog, the glow and the sparkles with 33 bare numbers.

**Do**
- Split `draw` into `darken`, `drawSeal(float size)`, `drawFog()`, `drawGlow(float size)` and the existing `swirl`, called in that order. `twist`, `cx`, `cy` stay fields.
- Use `Quad` in `twirl` and `corner`. `ZOOM_SCALE` to `HALO` are re-grouped: zoom, twist, fog, swirl.

**Names**
- `glowSize * 2` → `GLOW_W`; `0.35f * glow` → `GLOW_STRENGTH`; `MathUtils.degRad * 0.8f` → `SPARKLES_TURN`; `out * size * 1.6f` → `FLUNG`
- `0.55f + 0.45f * MathUtils.sin(t * 7 + i)` → `Pulse TWINKLE`
- The `lane` and `angle` lines are scatter formulas: put them in `lane(int i, float spread)` and `angle(int i, float lane, float whirl)` with their numbers as they are.

**Seen by:** well ("entering" frames).

## 10. ChampionsDoor

**Problem:** 85 bare numbers in layers of glow, so no layer says what it is.

**Do**
- Split `drawLeakingLight` into `crackLight` and `floorLight`; `drawFarLight` into `farPool`, `farHaze`, `farHalo` and `farFlare`, in today's drawing order.
- `scatter` and `eitherSide` steps (`0.618f` and the like) stay as they are.
- `drawMotes`, `drawFog` and `drawSparks`: the first lines of each loop become one small method per quantity where a name helps (`moteRisen(i)`, `wispLife(i)`, `sparkLife(i)`).

**Names**
- `light.r * 0.1f, light.g * 0.1f, light.b * 0.1f` → `ROOM_DARK`; `lerp(champion, 0.45f)` → `MIST_TINTED`; `0.55f + 0.45f * open` → `ROOM_SHUT` and `ROOM_OPENED`
- `0.28f + 0.2f * open` → `LEAF_SHUT` and `LEAF_OPENED`
- `strength * 0.2f` → `POOL_GLOW`; `strength * 0.22f` → `HAZE_GLOW`; `strength * 0.75f` → `HALO_GLOW`; `strength * 0.6f` → `FLARE_GLOW`; `halo * 3.2f` → `HALO_SPREAD`; `HALO * 4.8f` → `POOL_W`; `pool * 0.06f` → `POOL_FLAT`
- `doorway.width * 1.2f, doorway.height * 1.2f` → `HAZE_FILLS`; `halo * 0.12f` → `FLARE_THIN`; `halo * 0.08f` → `FLARE_THIN_UP`
- `spill * 2.4f, doorway.height * 0.4f` → `SPILL_W`, `SPILL_H`; `doorway.height * 1.1f` → `CRACK_H`; `doorway.height * 0.02f` → `SPILL_SINK`

**Seen by:** the corridor's frames in tour and wanders; the door fully open is only the last few frames of the walk, so run the full comparison.

## 11. Corridor

**Problem:** walls, wall hangings, beams and torches in one class of 323 lines; `art` is a number from 0 to 3 that a `switch` turns into a picture.

**Do**
- New `fx/Torches`: where the torches are, their light and their flames. It takes every `TORCH_` constant, `FLAME`, `FLAME_TINT`, `FLAME_BODY`, `FLAME_CORE`, `IRON`, `FLICKER_MIDDLE`, `torchLight` (as `lightAt(float x, float y, float z)`), `torchX`, `torchZ`, `flicker`,
  `torches` (as `draw(float cx, float cy, float camera)`), `torch`, `bracket`, `flame` and its own `time`, moved on by `update(float dt)`.
- `OnWall`'s last field becomes `Hanging hanging`, an enum `PAINTING_A, PAINTING_B, DOOR, SHELF`; `wallArt` becomes a `switch` expression on it.
- `corner` and `drawQuad` use `Quad`. The four-corner blocks stay written out: they show the shape.
- Constants grouped by what they are for: passage, rug, beams, light.

**Names**
- `0.1f * MathUtils.sin(time * 11f + i * 1.7f)` and `0.05f * MathUtils.sin(time * 23f + i * 4.1f)`: keep as they are, in `flicker`, already named
- `size * 0.1f, y - size * 0.55f, size * 0.2f, size * 0.55f` → `STEM_W`, `STEM_H` (the 0.1f is half of `STEM_W`: keep it written as `size * 0.1f`)
- `size * 4)` → `HALO_SPREAD`; `0.35f * unfogged` → `HALO_GLOW`; `0.9f * unfogged` → `BODY_GLOW`; `0.15f)` (beam underside, twice) → `BEAM_UNDER_V`; `0.2f);` and `0.32f);` → `BEAM_FACE_V`, `BEAM_TOP_V`

**Must not change:** the order in `draw`; `ChampionsDoor` uses `FOCAL`, `HALF_H` and `FOG`.
**Seen by:** both kinds of corridor, in tour.

## 12. FallingCards and SparkleField

**Problem:** `SparkleField` keeps each sparkle in eight arrays and each bank of mist in three. `FallingCards` declares fields between methods and
draws a card in one 31-line method.

**Do in `SparkleField`**
- `private static final class Sparkle { float x, y, z, drift, phase, rate, size, hue; }` and `Bank { float x, y, z; }`, in arrays filled once in the constructor. `place(int i, …)` becomes `place(Sparkle s, …)`.
- `draw` hands one sparkle to `drawSparkle(SpriteBatch batch, Sparkle s, float cx, float cy)`.

**Do in `FallingCards`**
- All fields to the top. `FAR_FIRST` becomes a lambda. `move` always returns true: make it `void`, and test the height in the loop.
- `Flake` gets `float glint`; `glintStrength` and its length check go (there are never more flakes than `MAX_CARDS`).
- `drawFlake`: move the colour to `shade(Flake f, float z)` and the noticing of a glint to `noticeGlint(Flake f, float blur)`. The locals `warmR`, `warmG`, `warmB` go: use the constants.
- `v`, `n`, `dq`, `gx`, `gy`: rename to `corner`, `facing`, `turn`, `gridX`, `gridY`. `drawQuad` uses `Quad`.
- `drawGlints` uses the same facing test as `drawFlake`: a method `showsFace(Flake f)`.

**Names**
- `CARD_H * 1.5f` → `GONE_BELOW`; `i < 22` → `AT_START`; `Math.min(0.94f` → `BRIGHTEST`; `d > 0.02f` → `SHARP`; `d < 0.98f` → `BLURRED`; `spec > 0.04f` → `GLINT_LEAST`; `, 40)` → `GLOSS`; `d * 3f` → `BLUR_IN`; `Math.min(0.7f` → `GLINT_MOST`
- `/ 420f` and `/ 950f` → `BLURS_NEAR`, `BLURS_FAR`; `300f + rng.nextFloat() * (FallingCards.FAR + 400f - 300f)` → `NEAREST`, `BEYOND`
- In `spawn` and `place`, `180f + rng.nextFloat() * 220f` and the like become `between(float least, float range)`, giving `least + rng.nextFloat() * range`.

**Must not change:** every `rng` call, in today's order, including `setToRandomDirection`; the sort before drawing.
**Seen by:** very well: any slip moves every card.

## 13. Glints, Motes, Sparks and DeckShower

**Problem:** small effects with tuning numbers inline; `DeckShower` keeps each flying card in nine arrays.

**Do**
- `DeckShower`: `private static final class Flying { Card card; float x, y, vx, vy, turn, spin; boolean launched, gone; }`, one array made in the constructor. `start` splits into `shuffle(Random rng)` and `aim(Flying f, Random rng)`; `update` hands one card to `fly(Flying f, float dt, …)`.
  `cw` and `ch`, worked out twice, become constants.
- `Motes.update`: one new mote is `spawn(Rectangle card)`. `draw` in `Motes` and `Sparks`: a halo then a core, as `drawMote` and `drawSpark`.
- `Glints.star`: the five layers become `edge`, `rim`, `halo`, `rays`, `core`. Use `paint.lighting`.

**Names**
- `Motes`: `super(70)` → `MOST`; `MathUtils.random() < 0.4f` → `OFF_THE_TOP`; `0.45f * a` and `0.75f * a` → `HALO_ALPHA`, `CORE_ALPHA`; `sz * 0.3f` → `CORE_OF_HALO`; the lifetimes, speeds and sizes in `born` and `lasting` → `LIFE_MIN`, `LIFE_MAX` and so on
- `Sparks`: `super(140)` → `MOST`; `140f, 420f` → `SPEED_MIN`, `SPEED_MAX`; `-60f, 60f` and `-20f, 20f` → `SPREAD_X`, `SPREAD_Y`; `size[i] * 2.4f` → `HALO`; `size[i] * 0.7f` → `CORE`; `a * 0.55f` → `HALO_ALPHA`; `0.15f, MathUtils.PI - 0.15f` → `LEVEL`
- `Glints`: `cw * 0.08f` → `EDGE_KEEP`; `15 * slot` → `SLOT_TURN`; colours in `star` → `EDGE_COLOUR`, `RIM_COLOUR`, `HALO_COLOUR`, `RAY_COLOUR`, `CORE_COLOUR`, with their strengths as the colours' alpha, drawn with `paint.tint(COLOUR, COLOUR.a * a)`. `hash01` stays.

**Must not change:** the order of random calls in `Motes`, `Sparks` and `start`: all cards are shuffled, then each is aimed.
**Seen by:** very well.

## 14. TableDrawing

**Problem:** four jobs, each with its constants and fields dropped in the middle of the class: the trump, the momentum coins, the bids being stamped
on the placards, and laying out your hand. `-99` stands for "long ago".

**Do**
- New `table/TrumpSpot`: the trump card or the picked suit, and the widow under it. It takes the `TRUMP_`, `PUFF`, `PICK_`, `PICKED_`, `WIDOW_` constants, `SUIT_SIGNS`, `RED_TINT`, `glints`, `trumpArea`, `motes`, `post`, `shownPick`, `pickedAt`, `updateMotes`, `trump` (as `draw(boolean gone)`), `faceUpTrump`,
  `pickedTrump`, `suitPuff`, `red` and `widow` (as `drawWidow()`). `TableState` reads `TableDrawing.PUFF_LEN`: point it at `TrumpSpot`.
- New `table/MomentumCoins`: it takes the `COIN_`, `STACK_H`, `DOUBLED` constants, `momentum` (as `draw()`), `coinsShown`, `coinStack` and an array of `private static final class Stack { int coins; float changedAt = LONG_AGO; }` in place of `shownCoins` and `changedAt`.
  `coinStack` splits into finding the place, `drawCoins` and `drawDoubled`.
- `shownBid`, `bidAt` and `revealed` become `private static final class ShownBid { int bid = Match.NO_BID; float at = LONG_AGO; boolean revealed; }`, one per seat; `noticeBids` hands one seat to `notice(Match m, int seat)`.
- `TableDrawing` keeps the tally, the tracker, the placards and the hand. `TableRenderer` calls the two new classes where it called `TableDrawing`, in the same order.

**Names**
- `{ -99, -99, -99, -99 }` → `LONG_AGO`; `layout.panelX(2) - 14 - x0` → `TRACKER_CLEAR`; `layout.h - 12` → `TALLY_DROP` (it is 12 already)
- `0.5f + 0.5f * MathUtils.sin(scene.time() * ALARM_FLICKER)` → `Pulse ALARM`; `0.45f + 0.15f * MathUtils.sin(now * 4)` → `Pulse PAID_GLOW`
- `1.2f + 0.6f * e` → `PUFF_TEXT`, `PUFF_GROWS`; `MathUtils.PI2 / PUFFS + 0.3f` → `PUFF_TURN`; `r + 10` → `PUFF_RAISED`; `drop * 3` → `PICK_FADES_IN`; `shadow(x, y, 3)` → `WIDOW_LIFT`

**Must not change:** `scoreShown` stays in `TableDrawing` (a test calls it); `noticeBids` runs in `arrange`, not while drawing.
**Seen by:** well, but check by hand: the widow, a picked trump and x2 all appear only in some rule sets (season and trick shots reach them).

## 15. CardSprites

**Problem:** six arrays share a card's index and belong to the card; setting where cards go and drawing them are separate jobs.

**Do**
- New `table/TableCard`: `final CardSprite sprite; Layer layer; int order; float glintW; boolean seen, dim, cuts;`, with the `Layer` enum. `CardSprites` holds a `TableCard[]`; `sprite(Card c)` becomes `card(Card c)`.
- New `table/CardDrawing`: `draw`, `sortForDrawing`, `streak`, `frame`, `glints`, `glintAlpha` and their constants. It is given the cards and `framed`. `CardSprites` keeps the targets and calls it from its `draw`.
- `framed` is the `TableCard` itself, or null, not an index.
- `update` hands the dealer's pose to `placeDealer(TableFlow flow, TableLayout layout)` and its last loop to `hideUnseen()`.
- `streak` uses `paint.lighting` and `paint.tint`.

**Names:** `reorderedAt = -99` → `LONG_AGO`; `0.5f * (1 - g / (float) (STREAK_GHOSTS + 1))` → `STREAK_ALPHA`

**Must not change:** `place` resets `dim` but not `cuts` or `glintW`; sorting is by layer, then order, and stable; nothing is allocated per frame.
**Seen by:** very well.

## 16. PlayerPanel

**Problem:** the icons' grid (rows, how many a row, how wide) is worked out again in four methods.

**Do**
- New `table/TrickIcons`: a placard's trick icons. It takes `ICON_GAP`, `ICON_ASPECT`, `ICON_MAX_W`, `ICON_ROOM_H`, `BID_FADE`, `rows`, `perRow`, `iconWidth`, `iconsWidth`, `gild`, `drawHourglass`, `drawTricks` and `was`. Its `measure(SeatState seat)` sets fields `iw`, `ih`, `rows`, `perRow` once; the drawing methods read them.
- `drawTricks` hands the choice of icon for one trick to `drawIcon(int i, SeatState seat, …)`.
- `draw` hands its first `if` chain to `drawFrame(SeatState seat, float x, float y)`. `drawTricks` need not be public.

**Names**
- `x + 10` and `x + W - 10` → `INSET`; `y + 6` → `ICONS_RISE`; `top - 9` → `NAME_DROP`; `x - 4, y - 4, W + 8, H + 8` → `TURN_FRAME` (and `2 * TURN_FRAME`); `W - 20` → `2 * INSET`
- `float chip = 26` → `CHIP`; `x + 16 + nameW` → `CHIP_X`; `paint.ui(1.3f` → `NAME_TEXT`; `bottom + 38` → `BAGS_RISE`; `bottom + 12` → `BAGS_LABEL_RISE`; `0.9f * seat.gilt` → `GILT_GLOW`
- `0.75f + 0.25f * MathUtils.sin(time * 4f)` → `Pulse YOUR_SAND`; `: 0.55f` → `STILL_SAND`

**Must not change:** `drawTricks` multiplies into the batch's current colour, which `draw` sets when you were set.
**Seen by:** well; two rows of icons show only in hands over seven cards (season).

## 17. GameEndPanels

**Problem:** the game-over panel and the rolling "New best!" are mixed, with fields between methods.

**Do**
- New `table/NewBest`: the new best rolling into place. It takes `ROLL_FROM`, `ROLL_STEP`, `ROLL_SPIN`, `BEST_FLASH`, `NEW_BEST_LENGTH` (as `LENGTH`), the `EMBOSS_` colours, `rolled`, `bestSpot` (as `spot()`), `bestLocksAt` (as `locksAt(int score)`), `rolling`, `emboss` and `drawNewBest` (as `draw`).
  `TableState` and `TableEffects` read these: `GameEndPanels` keeps `bestSpot()` and `bestLocksAt()`; `TableState` uses `NewBest.LENGTH`.
- `drawGameOver` splits into `drawHeading`, `drawPlaces(float px, float top, boolean newBest, float since)` and `drawEndButtons(float by)`.
- Drop the `GAME_OVER_` prefix from names once the class has only that panel.

**Names**
- `sx - 90, y - 50, 120, 80` → `FLASH_X`, `FLASH_Y`, `FLASH_W`, `FLASH_H`; `sx - 30, y - 12` → `SPOT_X`, `SPOT_Y`; `by + bh + 8` → `CHALLENGE_GAP`; `y + CHALLENGE_H - 4` → `RULE_DROP`; `met ? 1 : 0.5f` → `UNMET`
- `cy + 20` → `CHALLENGE_TITLE_RISE`; `cy - 4` → `CHALLENGE_NOTE_DROP`; `"New best!"` → `NEW_BEST`

**Seen by:** 84%. The gap is the dare (`drawChallenge`) and Try again; read both twice.

## 18. DealerCards

**Problem:** `drawCard` and `drawWinner` repeat the flight, turn, lift and tilt sums; `light` and `shown` are fields used as parameters.

**Do**
- Methods `flight(DealerPick pick, int seat, float t)`, `turn(DealerPick pick, int seat, float t)`, `lift(float flight, float turn)` and `tilt(int seat, float flight)`, used by both.
- `drawWinner` hands the glow and burst to `riseInSparks(DealerPick pick, float rise, float t)`.
- `drawChip`: the 26 is the placard's dealer chip.

**Names**
- `cw * 3` → `DECK_GLOW`; `0.3f + 0.7f * in` → `DECK_FROM` (as `DECK_FROM + (1 - DECK_FROM)` does not round the same, write `DECK_FROM + DECK_GROWS * in`); `sweep * 0.6f` → `SWEPT_SHRINK`; `4 + 20 * (size - 1)` → `CARD_LIFT`, `LIFT_PER_SIZE`
- `cw * 3.4f` → `WINNER_GLOW`; `0.55f + 0.15f * MathUtils.sin(t * 6)` → `Pulse WINNER_GLOWS`; `cw * 0.4f` → `BURST_FROM`; `eased) + 30 *` → `CHIP_ARC`; `MathUtils.lerp(CHIP, 26, eased)` → `CHIP_LANDED`; `Math.max(0.05f` → `CHIP_EDGE`

**Must not change:** the winner is drawn after the others; `drawChip` reads `at` as `drawWinner` left it.
**Seen by:** well (every new game with three or four players).

## 19. DealerCoin and VersusBanner

**Problem:** two short shows whose methods are fine but whose numbers have no names (29 and 51).

**Do**
- `DealerCoin.draw`: the part before landing becomes `drawFlying(DealerPick pick, Match match, float t)`. Drop the `DEALER_` prefix.
- `VersusBanner`: no new methods.

**Names in `DealerCoin`**
- `layout.centreY() + 20` → `RAISED`; `0.3f + 0.7f * appear` → `COIN_FROM`, `COIN_GROWS`; `MathUtils.lerp(DEALER_CHIP, 26, fly)` → `CHIP_LANDED`; `size * 3.2f` → `GLOW`; `0.5f * (1 - fly)` → `GLOW_STRENGTH`; `DEALER_CHIP / 2 - 18` → `NAME_BELOW`; `Math.max(0.03f` → `EDGE_ON`
- `shade * 0.78f, shade * 0.4f` → `BRASS_GREEN`, `BRASS_BLUE`; the scatter in `gatheringSparks` stays

**Names in `VersusBanner`**
- `layout.h * 0.9f` → `PARTS_BY`; `layout.w * 1.2f, layout.h * 1.4f` → `GLOW_W`, `GLOW_H`; `0.2f * shown` → `GLOW_STRENGTH`; `0.55f * arriving` → `ARRIVAL_FLASH`
- `mul(0.1f, 0.1f, 0.1f, 1)` → `DEEP`; `mul(0.42f, 0.42f, 0.42f, 1)` → `THEIR_SHADE`; `mul(0.15f, 0.15f, 0.15f, 1)` → `YOUR_SHADE`
- `layout.w * 0.7f` → `THEIR_X`; `layout.h * 0.28f` → `THEIR_Y`; `layout.w * 0.3f` → `YOUR_X`; `layout.h * 0.2f` → `YOUR_Y`
- `1.9f - 0.9f * stamped` → `STAMP_FROM`, `STAMP_PRESSES`; `parted * 0.6f` → `SEAL_GROWS`; `stamped * 3` → `SEAL_FADES_IN`; `size * 2.4f` → `SEAL_GLOW`; `theme.r * 1.15f` (and g, b) → `WAX_BRIGHTER`

**Seen by:** both, at every duel in tour, season and wanders.

## 20. TrickReview

**Problem:** counts kept as floats and cast back to int; one trick's cell drawn inline.

**Do**
- `PER_ROW` becomes an `int` and its three casts go. Check that `k / PER_ROW` and `count > PER_ROW` still mean the same.
- `drawWinners` hands one trick to `drawWinner(Match m, int k, Rectangle cell)`; `drawTrick` hands one card to `drawPlayed(…)`, if five parameters are enough.
- `title` caching moves to `nameHand(Match m)`.
- `button(OverlayTargets.Button which, float cx, float py, String label, NinePatch style)` for the two long button lines.

**Names**
- `ch + 64` → `ROW_GAP`; `py + ph - 26` → `TITLE_DROP`; `py + ph - 80` → `WINNERS_DROP`; `top - 26 - ch` → `CELLS_DROP`; `y + ch + 22` → `NUMBER_RISE`; `y - 10` → `WINNER_NAME_DROP`; `py + 18` → `BUTTON_RISE`; `pw - 20 - BUTTON_W / 2` → `BUTTON_INSET`
- `ch / 2 + 60` → `LINE_RISE`; `y + ch + 20` → `LED_RISE`; `y - 14` → `NAME_DROP`; `x - cw * 0.4f, y - ch * 0.3f, cw * 1.8f, ch * 1.6f` → `GLOW_BESIDE`, `GLOW_BELOW`, `GLOW_W`, `GLOW_H`

**Seen by:** the tour's review stops. Count the rows by hand for 7, 8 and 13 tricks.

## 21. TableEffects

**Problem:** eleven effects in one class; two are whole little shows of their own.

**Do**
- New `table/TrumpCrack`: trumps breaking. It takes the `CRACK` and `SHARD` constants, `crackFrom`, `crackTo`, `brokeAt`, `wasBroken`, `drawCrack` (as `draw()`), `crackLine`, and what `beforeDeal` and `played` do, as `mend()` and `watch(Match m)`, which returns whether it just broke so `TableEffects` plays the sound.
  `draw` splits off `drawFlash` with the shards.
- New `table/DroppedSign`: the sign that drops in beside the trump. It takes the `SIGN_` constants, `sign`, `signAt`, `dropSign` (as `drop(float now)`) and `drawSign` (as `draw(float now, float h)`), with `showing(float now)` for `animating`.
- `setAt = -99`, `hitAt = -99`, `brokeAt = -99` → `LONG_AGO`.

**Names**
- `scene.layout().centreY(), 110)` → `MADE_SPARKS`; `Assets.CARD_W * 2.4f` → `HIT_GLOW_W`; `Assets.CARD_H * 2f` → `HIT_GLOW_H`; `0.9f * (1 - t / HIT_FLASH)` → `HIT_GLOW`; `0.55f * (1 - t / SET_EDGES)` → `SET_GLOW`; `paint.serif(1.3f` → `SIGN_TEXT`
- `batch.setColor(0.12f, 0.08f, 0.06f, 0.85f)` and `batch.setColor(1f, 0.92f, 0.7f, flash)` → colours `CRACK_DARK`, `CRACK_LIT`; `(1 - flash) * 14` → `SHARD_SPREAD`; `(1 - flash) * 240` → `SHARD_SPIN`; `SHARD * 0.6f` → `SHARD_FLAT`

**Must not change:** the order in `update`, and that sparks burst only through the shared `Sparks`.
**Seen by:** well; broken trumps need the rule on (chapter three, some wanders).

## 22. Autoplay and PauseMenu

**Problem:** `Autoplay.yourTurn` (31 lines) and `PauseMenu.draw` (30) each do two or three steps in a row.

**Do:** split each at its natural seams into methods named for the step, no new classes. Name the bare numbers in `PauseMenu.draw`. If the split doesn't read better, skip this order.

**Seen by:** the tour is played by `Autoplay`, so any change shows at once; the pause menu is a tour stop.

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
