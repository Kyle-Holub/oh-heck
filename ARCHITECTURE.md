# How Oh Heck! is put together

A map for anyone changing the game: where things live, how they connect, and the tools around
them. It names owners, not behaviour; for what a screen shows or how it moves, read its class.
The README covers playing and building it; `docs/CAMPAIGN.md` holds the campaign's design, and
`docs/READABILITY.md` what made code hard to read.

## Modules

| Module | What it is |
|---|---|
| `core` | Everything shared: the rules, the computer players and the records (plain Java), and the game itself (libGDX). |
| `android` | The Android launcher, icons, signing. |
| `lwjgl3` | `ScreenshotLauncher`, the scripted screenshot run CI uses, and `GameRecorder`, which records whole games for `compare.sh`, on libGDX's desktop backend. The game ships only for Android. |
| `core/src/arena` | The arena: bots against bots, for measuring AI changes, and `ShotSearch`. Not part of the game. |
| `tools` | Python scripts that generate the art, fonts, icons and sounds in `assets/`; `tools/dev` for checking changes. |

## Packages (`core/src/main/java/ohheck`)

Each package uses only those above it in this list, never one below, so there are no
cycles; `ohheck.util` and `ohheck.anim` depend on nothing, and anything may use them. The
first six have no libGDX and test in plain JUnit.

| Package | What's in it |
|---|---|
| `ohheck.rules` | Cards, `Match`, `Seat`, `ScoredHand`, `Trick`, `Move`, `MatchCodec`, `RuleSet`, `HandOrder`, `GameMode`, `HandSort`, `TableView` |
| `ohheck.players` | The roster (`Player`), `Seating`, `Difficulty`, `Style`, the bots, `BidTable`, `DuelBidTable`, `KeepBidTable`, `TrioBidTable` |
| `ohheck.campaign` | `Chapter`, its `Stage`s behind `Door`s, `Campaign` (progress), `FinalThree` (who leaves the final table), `Briefing`, `TableChallenge` (a table's extra seal, counted from the match), `TrickShot`/`TrickShots`, `Badge`/`Feats`, `Cosmetic`, `SealsSeen`, `PracticeRound`/`PracticeCoach` |
| `ohheck.records` | `SavedGame`, the `GameLog` of finished games (`LoggedGame`) with its `Summary`, and `Records`, which keeps them and the campaign's progress |
| `ohheck.util` | `Log`, where code without a screen reports trouble it recovered from; `FrameTimes`, the frame times Dev mode shows (`FrameReadout`) and copies from Options; `Blur`, the soft card art the title's out-of-focus cards use, made when a deck is dressed |
| `ohheck.anim` | `Ease`, `Tween`, `Phases`, `Kick` (camera shake and zoom), `FixedSteps` (the game loop's clock) |
| `ohheck.platform` | `Settings` (preferences), `RecordPrefs`, `Audio` (with `MuffledMusic`, the music and its muffled copy), `GameOptions` (how a launcher runs the game) |
| `ohheck.ui` | What every screen shares: `BaseScreen`, `Painter`, `MenuChrome`, `Assets`, `Palette`, `CardArt`, `TipPanel`, `Wording`, `Numbers`, `SideTabs`, `GameHost`... |
| `ohheck.fx` | Effects: `Sparks`, `Fireworks`, `Motes`, `FallingCards`, `Corridor`... |
| `ohheck.table` | `Table`, a game at the card table, and its parts |
| `ohheck.screens` | Every screen: title, options, the table, Hall of Fame, the campaign and trick shots |
| `ohheck` | `OhHeckGame`, which makes everything and connects it; `Screens`, the back stack |

## The rules and the players (no libGDX)

- `Match` is a whole game: whose turn, the trick, a `Seat` each (hand, bid, tricks, score, streak, bags, and how a hand
  is scored) and a `ScoredHand` for every hand finished. Moves go in as `Move`s through
  `apply` (or `placeBid`, `pickTrump`, `playCard`); anything illegal throws. `moves()` lists every
  move made. A bid not yet made is `Match.NO_BID`, never null. `save()` / `load()` go through `MatchCodec`.
- `RuleSet` is the rules a game is played by, a value written as a short code (`UP/8`,
  `UP_AND_DOWN/13/big`) into saves and high scores. It decides which card wins, what may be bid and
  played, turn order and the score. `GameMode` names the fixed sets and Custom. Code playing a game
  asks `match.rules()`; code without one asks `RuleSet.STANDARD`.
- `TableView` is what a player may know at a moment (`Match.view(seat)`). Bots decide from it alone.
- `Difficulty` holds everything that differs by level: its bot, the table's odds, how strongly habits show.
- Bots: `Bot.of(level, rng)` gives `EasyBot`, `NormalBot` (bids from `BidTable`) or `HardBot` (Monte Carlo
  over imagined deals: `DealSampler`, `Playout`). Each `Style` writes its own habit and `StyledBot` applies
  it on top. `BotScenarioTest` checks obvious moves and that each habit shows.
- `Player` is the roster, each with a **permanent id**: look players up with `Player.byId`, never
  renumber or reuse an id. `Seating` is who sits where, saved as "4,10,1" (two ids at a three-handed table, one in a duel).

## The game (libGDX)

- `OhHeckGame` makes the shared things and the screens; screens see it only as `GameHost`.
  `Screens` keeps the back stack and fades each screen in.
- `BaseScreen.render` is the game loop: `update(step)` in fixed steps of 1/60 s (`FixedSteps`), then
  `draw()` once, so the game plays the same at any frame rate and in CI. It also owns the 800×480
  world, touch handling and `stateTag()` for the screenshot run.
- `Painter` holds the drawing tools (`centred`, `glowAt`, `turned`, `hanging`, `line`, `tint`...): use them, not
  `batch.draw` with worked-out corners and pivots. Helpers that draw take a `Painter`, not a screen. `Assets` loads
  and disposes every texture and font (`CardFaces` holds the dressed deck, `Prepared` does slow picture work in the background, `DrawnTextures` makes the few drawn in code). `Wording` builds the game's sentences. Text drawn every frame
  comes from caches (`Numbers`, cached lines), never new strings.
- Motion is named with `ohheck.anim`: a constant `Tween` next to what it moves.

### The table (`ohheck.table`)

- `TableFlow` runs the state machine:
  `[VERSUS] → PICK_DEALER → SHUFFLE → DEAL → TURN ⇄ TRICK → HAND_END → RESULTS → [HALFWAY] → (SHUFFLE | GAME_OVER)`.
  Each `TableState` constant holds its own behaviour and what the screen does in it. The flow makes moves
  as `Move`s, asks bots through a `Thinker` (in the background in play, at once in tests), and tells its
  `Listener`s what happens (`Autoplay`, `TableEffects`, `TableSounds`, `TableSession`). Tested in `TableFlowTest`.
- `Table` is a game at the table, not a screen; `TableScreen` passes it steps and touches. Its parts
  read it through `TableScene` and act through `TableActions`:
  - `TableSession`: what differs by kind of table, a class each: `CustomSession` and `CampaignSession` (its duel and three-handed game too), both saved
    and logged (`SavedSession`), `PracticeSession` and `TrickShotSession`. `TableKind` names them;
    a campaign table's challenge words (the note `ChallengePopup` pops up from its button above Menu, and the results line) come from `ChallengeView`.
  - `TableRenderer` draws in layers, with `TableDrawing` (the counters, the placards and your hand), `TrumpSpot` (the trump and the widow), `MomentumCoins`, `PlayerPanel` (its bid and tricks by `TrickIcons`), `Counters`, `TrickView`,
    `DealAnimation` and `TableOverlays`, which holds the panels, a class each (`TableButtons`, `PauseMenu`, `HandResults`, `GameEndPanels`...).
  - `CardSprites`: every card is a `TableCard` whose `CardSprite` glides to the target the table sets; `CardDrawing` draws them back to front.
  - `TableInput` takes touches; the pause menu's choices are `MenuItem`s; buttons are found in `OverlayTargets`.
  - `TableLayout`: where everything goes for the screen's shape.
  - `TricksShown` (gdx-free, tested) says how many tricks each placard shows: read it, not `Match.tricksWon`, for anything drawn there.
  - `TableEffects` (with `TrumpCrack`, trumps breaking, `DroppedSign`, the sign beside the trump, and `Payoff`, how big a made bid's burst is), `LeaderCrown`, `PointsFlight` (the points flying off the score card), `BadgeDrop` (new badges on the game-over panel), `GameEnd` (the ending's order, gdx-free and tested), `PracticeGuide` (the practice round's tips), `ShotGuide` (a trick shot's intro and result).
- Your seat is played by your taps, or by `Autoplay` in the screenshot run (the `Table` holds it only then).

### Other screens and the campaign (`ohheck.screens`)

- `TitleScreen`, `PlayMenuScreen` (`TutorialAsk` offers the practice round, `MenuPicture` is the menu tipping away, `ResumeView` the Continue card over a `BlurredTable`), `OptionsScreen` (a page per tab, each a list of `OptionItem`s;
  built twice, as the options and as the custom game setup), `HallOfFameScreen` (a `HallPage` per tab).
- `CampaignScreen` shows the map (`MapView`, drawn with `ChapterMap`: the road by `BrassRoad`, the tilted sheet by `MapSheet`) or the open chapter (`ChapterView`), with `SealWhirl` the way in; each view has its own modes, taps and Back.
  A chapter has a hall of doors (`StageHall`, against the wall `HallDressing` draws, with each door's `DoorSeals`, the `PadlockDrop` off a newly unlocked one and the `OpenDoorway` dived through) and a `NoticeBoard` (its `House` rules with the champion's rule, Flourishes, seal tally, the `Roster`, the champion's habit in a `HabitEnvelope`), its `BoardPaper` dressed in the chapter's `BoardLook`, that it turns from to face the doors. With
  `BriefingView` drawing a chapter's `Briefing`s (a stage's through `StageBriefing`), and `CorridorWalk`
  (over `Corridor`, lit by `Torches`, which ends at the `ChampionsDoor`) the way to the duel. A rival's habit shows, on the board and in the Hall of Fame, once `GameLog.winsAgainst` counts two wins against them.
  A `TrickShot` is played at the table (`TableScreen.trickShot`); `ChapterClearedScreen` shows what a cleared chapter unlocked, turning over a `PrizeCard` for each prize.
  `TableScreen.campaign` plays the tables and the showdown (a `Stage.DUEL` in code); `TableScreen.finalThree` the three-handed game after the final table.
- Facts on screen (scores, odds, names, hand counts) come from the rules and the roster, not copied text.

## Saving

`Settings` wraps the device's preferences. `Records` keeps the saved game (`SavedGame`, the latest game
played), the game log (`GameLog`: a line per finished game, in a file of its own, from which the high
scores and statistics are worked out when the Hall of Fame opens) and the campaign behind one persist switch, writing to a `Records.Store` (`RecordPrefs` on the device; in-memory
in `RecordsTest`). Each format reads only its current version; anything else is reported through `Log`
and set aside. Each has a test that it reads back what it writes.

## Randomness

`Table` draws seating, the bots and the deck from separate streams (`TableStreams`), each from
`GameOptions.random(seed, salt)`, so a change that draws more numbers from one stream leaves the
others alone and the screenshot run's seeded game stays the same game. If a change does alter that
game (new players, new bot behaviour), find a new seed where the scripted player wins (so the
fireworks show) and update `Tour.options`.

Effects draw from libGDX's shared `MathUtils.random`. The screenshot run and `GameRecorder` seed it afresh at every new
state and as the `Tour` leaves each stop (`Repeatable`), so the same code draws the same sparks every time; one more or one
fewer call to it in a frame moves every spark after it until the next state, and shows as `CHANGED`. Drawing a frame uses
some too, so the screenshot run counts which frames it draws from the start of each state. A new stop then changes only its
own shot, unless it keeps a screen on show longer that later shots carry on from: that screen's mist and motes have moved on. A fixed-step run also leaves out the build
number and stays at one day (`Dates.stayAt`).

## The screenshot run

`ScreenshotLauncher` plays a seeded game with `Autoplay` in your seat, at fixed steps, and saves a
picture the first time each wanted state appears:

- `WANTED` lists state prefixes as screens report them in `stateTag()`; `settleFrames` sets how long to
  wait in a state before capturing it.
- `Tour` moves the run from screen to screen as a timed script: each step waits in
  a state for its time, then does one thing.
- The run fails, naming the states, if any wanted picture was never taken.
- `./gradlew lwjgl3:screenshots -Pshots=options,tip` captures only those; on CI, add a commit-message
  line `[shots: options,tip]`. A third argument sets the window size (`1920x1080` for the Play Store).
- It draws only every fourth frame of a state and the frames it captures (`GameOptions.drawsNextFrame`), and
  writes the PNGs on other threads. So a screen must not move anything while drawing: what changes
  over time goes in `update`, or the pictures stop matching the game.

## CI (`.github/workflows`)

| Workflow | When | What |
|---|---|---|
| `tests.yml` | every push | tests, `androidApi`, `complexity.sh`, the merge gate's test and the screenshot run's build |
| `compare.yml` | `refactor/**` | `compare.sh` against the commit of `main` the branch started from: fails unless `IDENTICAL` |
| `preview.yml` | `feature/**`, `refactor/**` | the screenshot run compared with the newest dev build's, as draft release `preview-N` with `compare.txt`, changed shots and `phone-view.png` |
| `android.yml` | `main`, when the game or its build files change; releases, started by `shots.py release` | signed APK as pre-release `dev-NNNN`, only if the commit's `tests.yml` run passed, with the screenshots and the game changes since the last version; release builds are shrunk |
| `cleanup.yml` | `main`; by hand | deletes the `feature/` or `refactor/` branch just merged, if all of it is in `main`; by hand, the merged branches named |
| `notes.yml` | by hand | rewords a published build's notes |
| `arena.yml` | by hand | arena experiments |

`actions/setup` prepares Java and Gradle for all of them. Each job name has its own Gradle cache. GitHub shows a
branch only its own caches and `main`'s, so a new branch starts from `main`'s. A newer push to a branch cancels its Tests
and Preview runs still going, never a dev build.

## Developer tools (`tools/dev`, `.claude`)

Scripts that check a change without Gradle (libGDX comes from Maven Central, checked against `gradle/verification-metadata.xml`;
where Maven Central is blocked, `env.sh` builds it from its GitHub source, enough for `test.sh` and `arena.sh` but not `compare.sh`):

- `test.sh` compiles and runs the tests (`all` adds BotTest; a word runs matching classes).
- `complexity.sh` fails if a method's cognitive complexity is over 15, a method takes over 5 parameters, a `?:` is nested, a parameter or field is left unused, an object is cast or a change of case names no `Locale` (PMD, pinned by checksum); the Tests
  workflow runs it.
- `compare.sh [ref] [quick]` checks that a change meant to alter nothing alters nothing: it plays this tree and `ref`
  (main) through the same runs and compares every picture, sound and state, saying `IDENTICAL` or which frames differ,
  with before/after pictures in `build/dev/compare/`. `GameRecorder` makes the recordings: `Tour` goes through every
  screen, `Season` plays campaign games to their endings, and each `Wander` taps around at random from its own seed. A new
  screen is covered once `Tour` stops at it.
- `arena.sh [ref] [quick|variants|duel]` runs the seeded arena here and on `ref` and diffs them.
- `shots.py` fetches and compares screenshot runs: each shot `same`, `CHANGED` or `MISSING`;
  `review [branch]` fetches a branch's newest preview report (the changed and new shots at full size, their
  before/after pictures, `compare.txt`, the phone view), waiting for it if it is still running;
  `build main` waits for its dev build; `release` makes a release and waits for it.
- `hooks/merge_gate.sh` blocks a merge into `main` unless tests pass and the preview has
  nothing `CHANGED` or `MISSING`, or the merge message says `[shots-reviewed]`; a `refactor/` branch must also have passed
  `compare.yml`, which it waits for. `hooks/merge_gate_test.sh` tests how it
  reads merge commands.
- `wording.py` lists the game's player-facing strings and flags the habits the `humanize` skill fixes.

`./gradlew core:androidApi` (`gradle/android-api.gradle`) fails when the code calls anything newer than `minSdkVersion`, allowing
what D8 backports (`gradle/d8-backports-24.txt`, listed by D8 itself). Raising `minSdkVersion` needs that list made again.

`.claude/skills` holds `arena`, `verify`, `ship`, `release` and `humanize`.

## Branches and releases

`main` is the only lasting branch. Each change has a short-lived branch from it, `feature/<topic>` (previewed), merged back
when finished (a dev build). A release builds `main`'s shrunk APK, and once it is published the workflow tags the commit with
`OhHeckGame.VERSION` (`alpha-X.Y.Z`); it refuses a version already tagged. The first change after a release bumps `VERSION`. To mend an old release, branch from its tag.
Versions up to 1.1.10 had `feature/`, `develop/` and `release/` branches of their own.

## The arena

`./gradlew core:arena -Parena="<experiment> N [rules]"`; an optional rules code plays it under those rules.
Duplicate deals rotate seats, so luck cancels out.

| Experiment | What it does |
|---|---|
| `levels N` | the levels against each other |
| `vs N` | head to head |
| `players N` | each roster player against three plain Normal players |
| `variants N` | every level across all rule sets and each champion's twist |
| `duel N` | the levels and every roster player one-on-one under duel rules |
| `trio N` | the levels and every roster player three-handed, against two plain Normal players |
| `seats N` | each campaign line-up in every seating |
| `effort N` | Hard's strength at half, normal and double thinking |
| `learn N` / `learn-duel N` / `learn-keep N` / `learn-trio N` | regenerate `BidTable.java` / `DuelBidTable.java` / `KeepBidTable.java` / `TrioBidTable.java` |

`ShotSearch <shot id> [tries]` finds deals for a trick shot under its chapter's rules and opening.

## The art and sound

`python3 tools/build_art.py` rebuilds every generated image, font and launcher icon, and the Play Store's
icon and feature graphic in `android/store` (`--check` lists
what differs from what's committed; needs `pip install -r tools/requirements.txt` and the
fonts-dejavu-core and fonts-texgyre packages). `python3 tools/make_sounds.py` writes the sounds,
which `Audio` plays. The store's screenshots (`android/store/screenshots`) are picked by hand from a
1920x1080 screenshot run. The hand-lettered word images (`titleText.png` and the like) are source files.
Commit generated files with the change to the tools.
