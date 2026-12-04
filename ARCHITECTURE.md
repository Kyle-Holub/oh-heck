# How Oh Heck! is put together

A map for anyone changing the game. The README covers playing and building it; this covers
where things live, how they connect, and the tools around them.

## Modules

| Module | What it is |
|---|---|
| `core` | Everything shared: the rules, the computer players and the records (plain Java), and the game itself (libGDX). |
| `android` | The Android launcher, icons, signing. The app the phone runs. |
| `lwjgl3` | The desktop launcher (the Windows jar) and `ScreenshotLauncher`, the scripted screenshot run CI uses. |
| `core/src/arena` | The arena: bots against bots, for measuring AI changes. Not part of the game. |
| `tools` | Python scripts that generate the art, fonts and icons in `assets/`. |

## Packages (`core/src/main/java/ohheck`)

Each package uses only those above it in this list, never one below, so there are no
cycles; `ohheck.util` and `ohheck.anim` depend on nothing, and anything may use them. The
first six have no libGDX and test in plain JUnit.

| Package | What's in it |
|---|---|
| `ohheck.rules` | Cards, `Match`, `Trick`, `Move`, `MatchCodec`, `RuleSet`, `HandOrder`, `GameMode`, `TableView` |
| `ohheck.players` | The roster (`Player`), who sits where (`Seating`), levels (`Difficulty`), habits (`Style`), the bots, `BidTable`; the arena lives here too |
| `ohheck.campaign` | The campaign: `Chapter` (mode, table rivals, duel champion, `Twist`), `Campaign` (progress, saved), `TrickShot`, `TrickShots` and `TrickShotPlay` (puzzles), `Badge` and `Feats` (what a game earns), `Cosmetic` (card backs, card faces and felts, each `Part` won with a chapter's seals), `PracticeRound` and `PracticeCoach` (the scripted round that teaches a new player, dealt with `Match.scripted`) |
| `ohheck.records` | `SavedGame`, `Stats`, `HighScores`, and `Records`, which keeps them and the campaign's progress |
| `ohheck.util` | `Log`, where code without a screen reports trouble it recovered from |
| `ohheck.anim` | Motion over time: `Ease` (the curves), `Tween`, `Phases`, `Kick` (camera shake and zoom) and `FixedSteps` (the game loop's clock) |
| `ohheck.platform` | The device: `Settings` (preferences) and `RecordPrefs` (where the records are kept), `Audio`, `GameOptions` (how a launcher runs the game) |
| `ohheck.ui` | What every screen shares: `BaseScreen`, `Painter`, `MenuChrome`, `Assets`, `Palette`, `CardArt`, `PostProcessor`, `Wording`, `Numbers`, `Scroller`, `TapAreas`, `SideTabs` (the tab column of Options and Records) and `GameHost` |
| `ohheck.fx` | Effects: `Sparks`, `Fireworks`, `Motes`, `Glints`, `FallingCards` (with `SparkleField`, its sparkles and mist), `Corridor` |
| `ohheck.table` | `Table`, a game at the card table, and its parts |
| `ohheck.screens` | Title, Options, the table (`TableScreen`), Roster, High scores, the campaign and trick shot screens, and the screenshot tour |
| `ohheck` | `OhHeckGame`: makes everything and connects it; `Screens`, the way between screens |

## The rules and the players (no libGDX)

- `Match` is a whole game: hands, bids, tricks, scores, whose turn. Moves are made with
  `placeBid`, `pickTrump` and `playCard`, or as `Move`s (`Move.Bid`, `Move.PickTrump`, `Move.Play`) through `apply`;
  anything illegal throws. `moves()` lists every move made (`ReplayTest` plays them back onto a
  fresh match). Bots answer with a `Move` (`Bot.chooseMove`). A bid not yet made is
  `Match.NO_BID` (`hasBid(seat)`), never null. `save()` / `load()` go through
  `MatchCodec`, its text format (which also checks a loaded game is consistent).
- `RuleSet` is the rules a game is played by: which way the hands run (`HandOrder`: up, down,
  or up and down), the biggest hand (8, or 13 for a marathon, whose 13-card hand deals the
  whole deck and so has no trump: `trump()` is null, and the table shows a dotted outline),
  whether a made bid scores big (8, plus 4 for the first trick bid, doubling with each trick after), and whether bids are blind (made unseen,
  shown together: `Match.bidSeenBy` hides them from the other seats and from their bots until bidding
  ends; the dealer's limit still holds, so `TableView` carries the dealer's barred bid), and whether trumps must be broken (no trump led
  until one has been played on another suit, unless the leader holds only trumps: `Match.trumpsBroken`, read from the hand's history and
  carried in `TableView` and the playouts; the trump card cracks when it happens). It also says which card wins, what may be bid and played, and the score.
  A `Match` holds its rules (`rules()`) and `TableView` carries them to the bots. A rule set is
  a value written as a short code (`UP/8`, `UP_AND_DOWN/13/big`) into saves and high scores.
  `GameMode` names four fixed sets (Classic, High Stakes, Poker Face, Marathon) and Custom, which plays
  the rules the player chose; `GameMode.of(rules)` names any rule set. Turn order is `RuleSet.nextSeat`, and
  `Trick` decides when a trick is complete and who takes it, for `Match` and for the Hard
  bot's imagined games alike. Code without a game in hand asks `RuleSet.STANDARD`.
  `HandSort` how your hand is laid out (trumps first, then by suit or by rank). `BidTable` has rows for every hand size: 1 to 8 learned from standard games, 9 to 13 from games counting down from 13 (whose last-dealt 13-card hand has no trump).
- `TableView` is what a player may know at a moment (`Match.view(seat)`). Bots decide from
  it alone and can only read it. A bot that imagines games (the Hard bot) fills its own
  views with a `TableView.Builder`.
- `Difficulty` holds everything that differs by level: its bot (`bot(rng)`), the
  table as an Options setting (each computer seat's chance of each level, `chanceAt`), and how strongly habits show. A new
  level is one more constant, plus its words for the Options note in `Wording`.
- Bots: `Bot` (`Bot.of(level, rng)`), `EasyBot` (Normal that loses count, slips on bids and plays loosely), `NormalBot`
  (bids the best expected score under the game's rules from the learned `BidTable`, reading
  the earlier bids except when bids are blind; plays with card memory), `HardBot` (Monte Carlo over
  imagined deals: `DealSampler` imagines the unseen cards, `Playout` plays each one out). Each `Style` writes its own habit (`bid` and `play` in its constant) and
  `StyledBot` applies it on top of the level's bot. A new habit is one more `Style` constant. Every bot's bid passes through `Bot.neverZeroWithTheTrumpAce`. `BotScenarioTest` asks every player positions with an obvious move (a zero bid never leads an ace, the trump ace is never bid as zero, a made bid ducks when it can...) and checks each habit shows where it should.
- `Player` is the roster of twelve: name, level, style, trait, and a **permanent id**.
  Look players up with `Player.byId`, never by position. Never renumber or reuse an id,
  because saves and statistics refer to players by id. `Player.draw` seats a table, using
  the difficulty setting's odds, as a `Seating`: you in `Seating.YOU`, a player's id in each
  other seat (`at(seat)`), saved as "4,10,1".
- `BidTable` is generated by the arena (`learn`). Don't edit it by hand.

## The game (libGDX)

- `OhHeckGame` makes the shared things (sprite batch, `Assets`, `Audio`, `PostProcessor`,
  `Settings`, `Records`) and the screens. `Screens` keeps the back stack (`open` / `back` /
  `replaceAll`) and brings each new screen up out of a short dark tint (`FADE`); the
  screenshot run leaves the tint out so it captures screens settled.
  Long-lived screens are made once through `kept(...)`; the table (`TableScreen`) is made per
  game (`TableScreen.fresh` / `TableScreen.resume`). Screens don't depend on it: they get a
  `GameHost`, which `OhHeckGame` implements: the shared things and the way to the other
  screens. A
  `FramePacer` drops to 30 fps while nothing moves.
- `BaseScreen` is the base for every screen. Its `render` is the game loop: it moves the
  screen on in fixed steps of `STEP` (1/60 s) by calling `update(step)` as many times as the
  frame's time allows (`FixedSteps` carries the rest to the next frame; a stall counts for
  at most 0.1 s), then calls `draw()` once. So the game plays out the same at any frame rate
  and in CI. Screens implement `update` and `draw`, never `render`; game time is the step
  times the game speed. It also has the 800×480 world stretched to the screen's
  shape, touch handling (`tap`, `drag`, `touchDown/Up`), `stateTag()` for the screenshot
  run, and steps the screenshot tour after each update (timed by `tourClock()`).
- `Painter` holds the drawing tools: the fonts (`ui`, `serif`), text placed and aligned,
  frames and buttons, the gold bid numerals (`numeral`), and soft additive glows (`glow`, with
  `Palette.EMBER`, `LAMP` or `SPARKLE`). A screen has one (`paint`);
  helpers that draw for a screen take a `Painter`, not the screen. `MenuChrome` draws the
  settings-style header bar with Back (`header`, `HEADER_H`) and section headings
  (`heading`), for the screens that have them.
- `Assets` loads every texture and font. Each loader registers what it makes, so
  `dispose()` releases everything.
- `Wording` builds the game's sentences (who won, hints, hand results, the statistics rows)
  and is tested in `WordingTest`. Text drawn every frame comes from caches, not new strings:
  `Numbers.text` / `signed` for numbers, `Wording`'s cached ordinals and hand results, and
  each screen keeps lines that only change with the game.
- Motion is described with `ohheck.anim`: a `Tween` is a length, a delay and an `Ease`
  (`OUT`, `IN`, `SMOOTH`...); `Phases` splits a span into named parts; `Kick` shakes and
  zooms the camera. Name each movement as a constant tween next to what it moves.

### The table (`ohheck.table`)

- `TableFlow` runs the table's state machine:
  `[VERSUS] → PICK_DEALER → SHUFFLE → DEAL → TURN ⇄ TRICK → HAND_END → RESULTS → [HALFWAY] → (SHUFFLE | GAME_OVER)`;
  a game that goes up and down stops once at `HALFWAY` after its biggest hand (`Match.halfwayNext`): the bell, the innkeeper's
  chalk slate of standings and a fresh deck (`HalfwaySlate`, about six seconds, a tap skips it);
  a new game opens on `PICK_DEALER` (`DealerPick`: a light runs round the placards and stops on the
  dealer), a resumed one does not; a duel first shows the champion's
  VS screen. A trump that beats an ace holds the trick still for a
  moment (`TableFlow.inHitStop`); `GameEnd` raises the podium (player cards) from last place up before the
  scores, except in a duel; a tap finishes it, and the scores then wait for a tap (Continue or Main menu). A duel wears its chapter's look (`Cosmetic`, its champion's deck included) while it lasts; `Assets` holds only the dressed deck's sheets.
  Screen jolts (shake, zoom) are an `ohheck.anim.Kick` read into `BaseScreen`'s camera; `CardWipe` is the
  curtain of card backs into a custom game; a campaign table fades in from the light of the door it was entered by. `TableScreen.practice` plays the practice round:
  `PracticeGuide` reads the table's moment, asks the `PracticeCoach` for a tip, spotlights what it points at and
  holds the table until it is tapped; in the scripted hands only the planned card or bid can be chosen. Each
  `TableState` constant holds its own behaviour (`entered`, `update`, `skip`) and what the
  screen does in it (the overlay, what a tap does, whether it is still moving, the
  screenshot tag).
  The flow holds the timing, makes moves as `Move`s, and asks the bots through a `Thinker`:
  `Thinker.background()` in play, so a slow Hard bot never stalls a frame (the table waits
  while it thinks), and `Thinker.AT_ONCE` in tests and the screenshot run. It tells its
  `Listener`s when things happen. Each listener
  overrides only what it reacts to: your seat (`YourSeat`), the screen's `Effects`,
  `TableSounds` and `GameRecorder` (statistics and high scores). A new reaction is a new
  listener. It's tested in `TableFlowTest`.
- `YourSeat` is who plays your seat: `YourSeat.PERSON` (your taps) in play, `Autoplay` in
  the screenshot run (the same taps, from a bot). The table asks it the little that
  differs (its clock, the paused menu, whether bots think at once), never which it is.
- `Table` is a game at the card table, not a screen: it seats the players, starts or resumes the match, moves it on
  each step and answers your actions. `TableScreen` (`ohheck.screens`) is the screen it's played on: it passes
  steps to the table and touches straight to `TableInput`. Under the table:
  - `TableRenderer`: everything seen, drawn in layers (felt, counters and placards, cards, the moment's panel, the
    tip, the flourishes, the menu or hint, the sign, the arrival); it keeps the drawing parts below.
  - `TableSession`: what differs by kind of table (who sits down under which rules, saving, the duel's cloth, where
    the table leads afterwards), and the practice round's say (holding the table for a tip, holding back moves it
    isn't teaching, its finale). `TableCast` names who sits there (or just their positions, in practice).
  - `TableEffects`: the flourishes (camera kick, hit glow, set edges, tension, the location sign, the end's shower
    or fireworks, the arrival). `TableSounds`: the sounds, the touch feedback included.
  The parts don't hold the table: they read it through `TableScene` (the flow, the layout, the touches in
  `TableInput`, the cast, the game's end in `GameEnd`, the clock, and what practice allows) and act through
  `TableActions` (your bid and card, skipping on, hints, the ways off the table), both implemented by `Table`.
  `TableInput` takes its touches: tapping or dragging a card, bidding, moving the table on, and the pause menu,
  whose choices are `MenuItem`s (tested in `TableInputTest` against a fake table). Your hand's order and where each
  card can be touched live in `TableLayout`.
  - `CardSprites`: every card on the table is a `CardSprite` with a pose (place, size,
    turn, face up or down) that it glides to when its target changes, so a card flies from
    a fan or your hand to the trick, a gathered trick goes to its winner, and your hand
    closes up. Each frame `update` sets the targets from the table and `draw` draws them
    (`CardSpriteTest`).
  - `TableDrawing`: counters, trump card, players' panels, where your hand's cards go.
  - `TrickView`: the trick's timings and the winner's glow. `DealAnimation`: the deal's
    timings and the shuffle.
  - `TableKind`: what sort of game the table plays (custom, practice, campaign table, duel) and what
    follows: saving, statistics, the podium, the opening and when the location sign drops.
  - `TableOverlays`: bid panel, hand results, the menu, hints; with `TipBubble` (a practice tip, drawn by `ui.TipPanel`), `DealerCoin` (the
    dealer pick's coin, timed by `DealerPick`), `VersusBanner`
    (a duel's opening), `HalfwaySlate` (the halfway bell) and `GameEndPanels` (the podium and the game-over panel). Each panel's
    inner offsets are named next to its size. Each button it draws is placed in
    `OverlayTargets`, which `TableInput` and `Autoplay` ask what a tap hit.
  - `TableLayout`: where everything goes, for the current screen shape (`TableLayoutTest`).
  - `DeckShower` sprays a deck's cards across the screen when you lose; `GameEnd` orders
    the ending (the shower, or fireworks if you won, then the scores) and is tested in
    `GameEndTest`.
- Your hand is dealt in the order it comes off the deck and ripples into sorted order once trump turns.
  On the hand-results card (scores only) a Tricks button opens `TrickReview`: each trick's winning card in order (seven a
  row, so thirteen fit), and tapping one lays out the whole trick with who played each card; its open state
  lives in `OverlayTargets` (`review`).
- `PlayerPanel` draws a player's placard from a `SeatState` (name, score, bid, tricks,
  turn...). `Counters` draws the hand tally (one mark per hand, in gates of five) and the
  bid tracker. `BidPopup` is the "Make Your Bid" panel, drawn the same at the table and in trick shots;
  `ScoreCard` is the end-of-hand results card.

### Other screens (`ohheck.screens`)

`TitleScreen` (Play, Hall of Fame, Options, Quit, over `FallingCards`, the 3D shower; Play flies the camera through it into the Play menu), `OptionsScreen` (a tab per `OptionsPage`, scrolling when it's long, each a list of
`OptionItem`s: `toggle`, `choice`, `link`, or a custom item like `DifficultyOption`; built twice:
`options` (pages Game, Sound, Display and Practice), and `setup`, the screen before a custom game, whose
Table and Rules pages pick the difficulty and the game mode, where changing any rule makes the
game Custom, and whose header deals the game), `PlayMenuScreen` (where to play, as a row of
cards: Continue, Campaign, Custom game; a first visit asks "New to Oh Heck?" and can start the
practice round), `HallOfFameScreen` (from the title's Hall of Fame: a `HallPage` per tab, its rows scrolling
under an optional `ChipRow` of choices, clipped with `Painter.clipTo`: `ScoresPage`, custom games' high scores per
game mode; `StatsPage`, statistics for all games, the campaign's or custom games', the campaign's progress first;
an `ItemsPage` for the badges; `CollectionPage`, the card backs and the champions' card faces on carousels and the felt across the whole screen (picked here, put on as the Hall closes); `RivalsPage`, the roster with how often
each has beaten you; Reset statistics sits in the header on the statistics tab).

Facts the screens show come from the rules, not copied text: the Options difficulty note is
`Wording.tableDescription` (from the matchmaking odds), the practice round's points and
hand counts come from `PracticeRound.RULES`, and the tally from the
game's rules.

### The campaign

The title's **Play** opens the Play screen: **Campaign**, **Custom game** (set up, then saved as it
goes), High scores, and Continue when a custom game is in progress.
The campaign (`CampaignScreen`, with `BriefingView` drawing its briefings and `SealWhirl` the way from the map into a chapter, `StageHall` the hall of doors and the dive through one, `Padlock` the locks on medallions and doors) opens looking out into mist and sparkles, then the eye drops through them onto a map inlaid in a walnut tavern table (`ChapterMap`, the map drawn by
`make_art.py`), a tavern for each chapter marked by a brass medallion along a brass road, polished where travelled (locked
medallions dark bronze with a padlock that jiggles; an unlock breaks it with sparks), under a lamp held over the current
chapter that moves on to the next when it opens. A tapped tavern draws the eye into its medallion as the map goes dark, the medallion twists away like a whirlpool into
sparkles and fog, and its chapter fades in through the fog: a hall of four arched doors, one per
stage, opening with a misty dive through the door; the duel's door leads instead down the torchlit 3D `Corridor`
(`ohheck.fx`; a tavern passage in chapters 1 and 2, stone after) to a door ajar in the champion's light (its felt's
sparkle colour), which swings open into that light. The four stages in order: table play (a normal game against the chapter's rivals), trick shots
(`TrickShotScreen`, a fixed deal with every hand face up, a restart and every card gliding (`CardGlide`)
into place; its title, lesson and goal pop up on the felt until tapped, the goal stays in the header, and the end
names the result (the lesson again if missed, a word on the final table once a chapter's last shot is made), with
Review to step back through each trick; Back returns to the shot picker; each seat's placard names its player and shows the bid with the table's icons, the one to set
outlined; naming the trump and the widow swap have their own panels. A `TrickShot` plays under the chapter's
final-table rules and seats (`Match.dealt` with an `Opening`: streaks, scores, last hand's top bidder, the widow,
sudden death), and `TrickShotPlay` answers with each player's habits at Normal strength), open once the table is won as practice, a final table (the champion sits in for a rival, under the house rules
plus the champion's twist), and a duel against its champion
(`RuleSet.DUEL`: two players, a short deck of nine to ace, five hands, momentum doubling a
bid made after two made running). Each stage won earns one of the chapter's six seals (`Campaign.seals`: the table,
each trick shot, the final table, the duel); 2 seals win its felt, 4 its card back and 6 its champion's card faces
(`Cosmetic.Part`, chosen in the Hall of Fame's Collection; the felt also tints every sparkle through `Palette.SPARKLE`).
The map shows each tavern's seals, the hall each door's; back in the hall a new seal is stamped down
(`StageHall.stamp`), and one that unlocks a part opens `ChapterClearedScreen.openUnlocks`. Winning the duel clears the
chapter: the game-over panel's **Claim prizes** opens `ChapterClearedScreen`, which turns over in turn whatever the duel's
seal unlocked and the champion's badge, with fireworks, then puts the new parts on. `TableScreen.campaign` plays a `Stage` (table, final table or duel), each
opened by winning the one before (`Campaign.open`); campaign games are saved like custom ones and count in the statistics (`Stats.Kind.CAMPAIGN`), though only
custom games keep high scores; every game can earn badges (`BadgeKeeper`, `Feats`), shown in the Hall of Fame. A duel seats the champion at
the top (`TableLayout.spot`). Each chapter's champion brings a `Twist` to the final table and the duel: momentum in
chapter 1, winner picks trump in chapter 2 (`RuleSet.pickTrump`: a hand opens in `Match.Phase.PICKING_TRUMP`
when someone made a bid last hand, and the highest made bid names the trump suit from a panel of suits), hands won
in chapter 3 (`RuleSet.handsWon`: a made bid scores one, and a tie for first after the last hand plays on in
one-card sudden-death hands, `Match.suddenDeath`, until it breaks), and the widow in chapter 4 (`RuleSet.widow`: two
cards set aside face down; in `Match.Phase.SWAPPING` the highest made bid of last hand sees them and may swap one
card, `Move.SwapWidow`). The
duel adds the house hand order, scoring and the twist to `RuleSet.DUEL`. A chapter's intro is told in `Briefing`s of tap-through
tips over the hall, in the practice round's `TipPanel`, each ringing the door it is about (Back turns back a page; the
players' cards are laid over the hall, and tapping one shows their quirk in the tip), each the first time only (`Settings.seeFirstTime`): a welcome to the chapter's tavern (named for its suit) and its rules on entering; the
players and what trick shots are for once its table is won; the champion's rule at the trick shot door, which then opens
on a picker, one card per shot. The final table and the duel open with one page of panels, its text in a box beneath and
Play in the corner. The Chapter info button (top right) replays the parts of the intro already seen. All are worded from the rules and the roster. The
campaign's first look at the map shows a few tips over it, in the same `TipPanel` as the practice round's. A new player learns in the practice round (above); finished
from the first Play, it turns into the Chapter 1 card and opens the campaign. Options, Start fresh forgets everything (preferences,
records, campaign) and replays the intro, as for a new player. The plan the campaign follows is `docs/CAMPAIGN.md`.

### Saving

`Settings` wraps the device's preferences: the options and whether you know how to play. Kept in the
same preferences by `RecordPrefs`: the saved game (`SavedGame`, one text: the latest game played, custom or campaign; Continue resumes it), statistics and
high scores (`HighScores`, stored by field name, ten kept per game mode). Statistics are
kept per difficulty only, in measures that hold for any rules (places, bids made, points a
hand), so every mode counts toward them.
`Records` keeps statistics, high scores and the saved game behind one persist switch,
writing to a `Records.Store` (`RecordPrefs` on the device); it has no libGDX and is tested in
`RecordsTest` with an in-memory store. `Stats` lists each saved number once (`FIELDS`);
`StatsTest` checks every statistic is saved and comes back.
Each format reads only its current version (`SavedGameTest`, `StatsTest`, `HighScoresTest`,
`SaveTest`); anything else, an older save included, is reported through `Log` and set aside.

## Randomness

`Table` uses separate random streams for seating, the bots and the deck
(`TableStreams`), each from `GameOptions.random(seed, salt)` like the title's and the campaign's
falling cards and mist. A change that draws more random numbers from one stream leaves the
others alone, so the screenshot run's seeded game stays the same game. If a change does
alter that game (new players, new bot behaviour), find a new seed where the scripted player
wins (so the fireworks show) by replaying the rules with the same streams, and update
`ScreenshotLauncher`.

## The screenshot run

`lwjgl3/src/main/java/ohheck/lwjgl3/ScreenshotLauncher.java` plays a seeded game with a bot
in your seat (`Autoplay`), at fixed time steps, and saves a picture the first time each
wanted state appears:

- `WANTED` lists state prefixes, as screens report them in `stateTag()` (for example
  `options`, `tip:trump`, `bid:3`, `gameover`).
- `settleFrames` sets how many frames to wait in a state before capturing it.
- `ScreenshotLauncher.Walk` moves the run from screen to screen as a timed script: title,
  high scores, statistics, options, roster, the practice round's first tips, then the game. Each step
  waits in a state for its time, then does one thing (open a screen, scroll, next page).
- Each captured frame is 0.1 s of game time (`fixedStep`), which the screens take as six
  steps of 1/60 s, exactly as on a device.
- `./gradlew lwjgl3:screenshots -Pshots=options,tip` captures only those and stops.
  On CI, add a line starting `[shots: options,tip]` to the commit message.

## CI (`.github/workflows`)

All four share `.github/actions/setup` (JDK 17, the Gradle cache, and xvfb for the
screenshot run).

| Workflow | When | What |
|---|---|---|
| `tests.yml` | every push | rules and table tests, and the desktop build |
| `preview.yml` | `feature/**`, `refactor/**` | the screenshot run, compared with the newest dev build's, put on a private draft release `preview-N` (newest three kept) with `compare.txt`, before/after pictures of changed shots and `phone-view.png` |
| `android.yml` | `develop/**`, `release/**` | signed APK published as pre-release `dev-NNNN` (Obtainium picks these up; newest three per branch kept); side by side, the desktop jar and screenshots are made and attached. Develop builds skip R8 shrinking (`-Pshrink=false`) to publish in about a minute; release builds shrink |
| `arena.yml` | by hand only | arena experiments, deliberately kept off the build |

## Developer tools (`tools/dev`, `.claude`)

Scripts that check a change without Gradle (they fetch libGDX from the newest dev build's
desktop jar into `build/dev`, and find JUnit in a Gradle install or cache):

- `test.sh` compiles everything and runs the tests (`all` adds BotTest; a word runs only
  the matching test classes).
- `arena.sh [ref] [quick|variants|duel]` runs the seeded arena on this tree and on `ref` (develop's newest
  by default) and diffs them: identical unless the bots changed.
- `shots.py` fetches screenshots, compares two runs, and makes the phone view. Each shot is
  `same`, `random` (differs only where the run is random: sparkles, fireworks, the title
  shower, the motes round the trump card) or `CHANGED`. `review [branch]` does it all for a
  branch's newest preview against the newest dev build. The phone view shows the table
  shots at the size a phone shows them, for checking that things can be seen.
- `imports.py` tidies imports.
- `hooks/merge_gate.sh` is a Claude Code hook (`.claude/settings.json`): a `git merge` into
  `develop/` or `main` is blocked unless the branch passes its tests and its preview's
  `compare.txt` shows nothing `CHANGED`, or the merge message says `[shots-reviewed]`.

`.claude/skills` holds four skills: `arena` (measuring a bot change), `verify` (which checks fit a change), `ship` (branch
to published dev build) and `release` (develop to main, and the next version started).

## Branches and releases

Each version has one working branch, `feature/alpha-X.Y.Z` (previewed), reused for every
change; each finished change is merged into `develop/alpha-X.Y.Z` (published as dev builds).
A release is a `release/alpha-X.Y.Z` branch cut from develop (a shrunk build), merged into
`main`, so `main` is the newest release. Then the next version's `develop/` and `feature/`
branches start, with `OhHeckGame.VERSION` bumped. Builds don't make branches: each is a
`dev-NNNN` pre-release (newest three kept) and each preview a draft `preview-N` (newest three).

## The arena

`./gradlew core:arena -Parena="<experiment> N [rules]"`, where an optional rules code
(`UP/8/blind`, `UP_AND_DOWN/13/big`) plays the experiment under those rules:

| Experiment | What it does |
|---|---|
| `levels N` | the levels against each other |
| `vs N` | head to head |
| `duel N` | the levels and every roster player one-on-one under the duel's rules |
| `learn-duel N` | regenerates `DuelBidTable.java`, the bid odds for duels, leaving `BidTable` alone |
| `variants N` | Easy, Normal and Hard across all 24 rule sets (progression, 8 or 13 cards, big and blind bids), each champion twist, broken trumps and chapter 3's house rules |
| `learn N` | regenerates `BidTable.java` |
| `effort N` | Hard's strength at half, normal and double thinking |
| `players N` | each of the twelve against three plain Normal players |

`ohheck.campaign.ShotSearch <shot id> [tries]` (in the arena sources) finds deals for a trick shot: it deals under
the shot's chapter and opening, writes the others' bids, walks every line of yours and prints the deals that pass.

Duplicate deals rotate seats, so luck cancels out. Run it after any AI change.

## The art

`python3 tools/make_sounds.py` writes the tavern sounds. Every button a `Painter` draws (and every bid button and
open campaign card) gives a soft whoosh on a tap; going back (a Back button, marked with `Painter.back`, or Esc on
the desktop) and a bid the dealer may not make sound a tankard set down on wood (`assets/sfx/tankard.wav`).
Options, Sound turns the sounds off (Button
sounds) and, separately, the light vibration. The same script makes the table's accents in that old-tavern palette
(felt thump, knock, coin, wax stamp, riffle, paper, drum, heavy door, medal, latch...); `Audio.play`
plays them and `Audio.buzz` gives the haptic vocabulary (tick, tap, thud, double, heartbeat). At the
table `TableSounds` times them to the game: a card's sound waits for it to land, the score card ticks
as it counts. Screen changes whoosh (`Screens`), option toggles latch, a tavern's map rustles as the campaign opens, a stage door opens with a heavy door.

`python3 tools/build_art.py` rebuilds everything generated: the images in `assets/images`
(`make_art.py`, with the court cards from `court_art.py` and the champions' themed decks from `deck_art.py`), the bitmap fonts (`make_fonts.py`)
and the launcher icons (`make_icon.py`). `--check` builds into a temp folder and lists
anything that differs from what's committed. It needs `pip install -r tools/requirements.txt`
(pinned, so the output matches byte for byte) and the fonts-dejavu-core and fonts-texgyre
packages. The six hand-lettered word images from the original game (`titleText.png` and
the like) are source files, not generated. Commit the generated files with the change to
the tools.
