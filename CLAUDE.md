# Working on Oh Heck!

Read `ARCHITECTURE.md` first: it maps the modules, the table's state machine, saving,
the screenshot run, CI, the arena and the art tools.

## Conventions

- **Keep it simple (KISS):** write the simplest code that does the job. A plain method or
  class beats a new interface, pattern or layer; add an abstraction only when two real uses
  need it today, not for a future that may not come. Delete what isn't used, and prefer
  fewer files and fewer hops between them to clever generality. When a change makes the
  code simpler, that's a reason to make it.
- **Readable to a colleague** (why: `docs/READABILITY.md`): one job per method; a screen
  with more than two modes names them in an enum worked out in one place; no `?:` inside
  another `?:`; a question asked of several `TableState`s is a flag on `TableState`; pass
  a `Rectangle` or `Pose`, not long runs of floats (5 parameters at most); name tuning
  numbers as constants; split a method whose `boolean` picks between two jobs.
  `tools/dev/complexity.sh` fails any method over 15, any over 5 parameters, any nested `?:`,
  unused parameters or fields, casts to a class, and `toLowerCase()`/`toUpperCase()` without a `Locale`.
- **No casts:** keep an object's real type where it is made, or use `instanceof` with a name. Only numbers are cast.
- **Branches:** `main` is the only lasting branch. Each change gets a short-lived branch from it,
  `feature/<topic>` (CI previews the screenshots), merged back once finished (CI publishes a dev
  build). Don't commit straight to `main`, and don't merge anything half done: it goes out as a
  build. A release is one command (the `release` skill); GitHub
  tags it `alpha-X.Y.Z`. No step waits for the user.
- **Packages:** follow the map in `ARCHITECTURE.md`. A package may use those above it in
  the map, never one below (no cycles); anything may use `ohheck.util` and `ohheck.anim`. `ohheck.rules`, `ohheck.players`, `ohheck.records`,
  `ohheck.util` and `ohheck.anim` stay libGDX-free, so they run in plain JUnit. Put new game logic and timing
  there, or in small gdx-free classes like `GameEnd`, and test it.
- **Screens depend on `GameHost`**, not `OhHeckGame`; helpers that draw take a `Painter`,
  not a screen; table parts read `TableScene` and act through `TableActions`; taps find
  buttons in `OverlayTargets`. A menu screen with categories uses `SideTabs`.
- **Saved data has no backward compatibility:** `SavedGame`, `Stats`, `Match.save` and high
  scores read only their current format. Anything unreadable (an older save included) is
  reported through `Log` and set aside. Test that each format reads back what it writes.
- **Player ids are permanent.** Look players up with `Player.byId`. A new player gets the
  next unused id.
- **AI changes:** measure them with the `arena` skill (`players`, `levels`, `variants`, `duel`)
  before and after, and keep each level's win rate in its band. Don't make Easy harder. Bots play every rule set:
  check a change across them with `variants` (or any experiment followed by a rules code).
- **Game loop and motion:** screens implement `update(step)` and `draw()`, never `render`;
  timing goes in `update`, so it runs in fixed steps. Name each movement as a `Tween`
  (`ohheck.anim`), and move table cards by setting `CardSprites` targets. Don't make new
  strings or objects every frame: use `Numbers` and cached lines.
- **Comments:** only one `/* */` block at the top of a class, saying plainly what the
  class is for, and only when its name doesn't already say it. No comments inside a
  class: no `//` notes, no section dividers, no commented-out code. If code seems to
  need a comment, rename or restructure it until it doesn't; a rule the code can't show
  (a saved format's order, a platform limit) goes in the class comment.
- **No javadoc:** never write `/** */`, `{@link}`, `{@code}`, `@param` or HTML in comments.
  Name things so the signature says what a method takes and returns.
- Generated files (`BidTable.java`, `DuelBidTable.java`, `KeepBidTable.java`, `TrioBidTable.java`) are exempt from the comment rules.
- **Docs:** `ARCHITECTURE.md` names where things live and the rules the code can't show;
  `docs/CAMPAIGN.md` holds the campaign's intent. Edit them only when a package, a class's
  role, a tool, a workflow or a design decision changes, never for what a screen shows,
  its wording or its motion.
- **Text and spacing:** the game font has no Unicode minus sign. Use "-".
- **Player-facing text** follows the `humanize` skill: define a term before using it, no colon
  punchlines or dashes, short verb-first labels, and facts from the code. Use it whenever a change adds or edits text.
- **Generated files:** `BidTable.java` comes from the arena's `learn`, `DuelBidTable.java` from `learn-duel`, `KeepBidTable.java` from `learn-keep`, `TrioBidTable.java` from `learn-trio`; the images, fonts and
  launcher icons come from `python3 tools/build_art.py` (`--check` to compare), the button sound
  from `python3 tools/make_sounds.py`. Regenerate
  them; don't edit by hand.
- **Facts shown on screen** (scores, odds, player names, hand counts) come from the rules
  and the roster, not copied text.
- **Extending:** a new difficulty is a `Difficulty` constant, a new habit a `Style`
  constant, a rule a field of `RuleSet` (in its code) with a toggle on the custom game setup's Rules page, a preset a
  `GameMode` constant, a campaign chapter a `Chapter` constant, a trick shot an entry in `TrickShots`
  (its test checks it can be solved), a badge a `Badge` constant, a card back or felt a
  `Cosmetic` constant, and a new reaction
  to table events a `TableFlow.Listener`, a new table state a `TableState` constant, a pause-menu choice a `MenuItem` constant, a setting an `OptionItem` on its page in `OptionsScreen`
  (a new category is one more page), and a screenshot-run stop a
  step in `ScreenshotLauncher.Walk`. Code playing a game asks `match.rules()`.
- **Seats:** you are `Seating.YOU`; who sits in the other seats is a `Seating`, not an
  `int[]`.

## Distribution

The app reaches players only as APKs on this repository's GitHub Releases: no Play Store,
no other host. Every push to `main` that changes the game, and every release, publishes a signed `dev-NNNN`
pre-release (`oh-heck-dev-NNNN.apk`, app id `io.github.kyleholub.ohheck.dev`), and only the
newest few and the releases' own are kept, so share the Releases page, never a direct APK link. Players install
with Obtainium (prereleases on) or by downloading the APK; `docs/INSTALL.md` is the
player-facing guide. Every build is signed with the same key so updates install over the
last one: never change the key or the app id.

## Token use

Every call re-reads the whole conversation, so a long session costs far more than its work.
Keep sessions short and context small:

- **One request per session.** Once a request ships, suggest the user start a fresh session
  (or `/clear`) for the next one; CLAUDE.md and `ARCHITECTURE.md` carry what a new session needs.
- **No code, no checks:** a change to Markdown alone (CLAUDE.md, docs) needs no tests,
  preview, screenshot review or dev build; commit it and merge it straight away. CI skips
  Markdown-only pushes and the merge gate lets them through.
- **No game change, no build:** a change outside `core/`, `lwjgl3/`, `android/` and `assets/`
  (CI, dev tools, skills) needs its tests but no preview or dev build: the merge gate skips
  the screenshot check, and CI builds only when the game or its build files change, so no `[skip ci]`.
- **Batch small asks:** do several small fixes in one change and one ship, not one ship each.
- **Screenshots:** look only at `CHANGED` shots and `phone-view.png`, once each; don't re-open a
  shot already checked. Prefer the `[shots: ...]` quick run.
- **Waiting:** wait on a preview or dev build with one blocking command, not repeated checks.
- **Reading:** read only the part of a file you need (`grep`, `sed -n`), not whole files.
- **Effort:** use low reasoning effort and, where the user picks it, a cheaper model for
  mechanical work (merges, renames, regenerating art, screenshot reviews).

## Checking changes

**Ship every finished change without asking:** once a request's change is verified, merge
it into `main` and publish the dev build (the `ship` skill), then report
the build number. Once the build is out and the request is done, send a push notification
naming the build and what it brings (one line, e.g. "dev-0094 ready: Poker Face mode").
When the user asks for a release, follow the `release` skill.

Use the `verify` skill after every change and the `ship` skill to merge; the scripts are in
`tools/dev` (see "Developer tools" in `ARCHITECTURE.md`):

- `tools/dev/test.sh` compiles and runs the tests, no Gradle needed.
- `tools/dev/complexity.sh` checks no method is over 15 in cognitive complexity or takes over 5 parameters, no `?:` is nested, no parameter or field is left unused, no object is cast, and every change of case names its `Locale`.
- `tools/dev/compare.sh` plays this tree and main through the same games and compares every picture, sound and state. Run it
  for a tidy-up that should change nothing on screen: it must say `IDENTICAL`.
- `tools/dev/arena.sh` compares the bots with main's: identical unless you meant to
  change them. Run it only when the diff changes code the bots run (the `verify` skill
  says which); skip it for changes elsewhere.
- UI changes: push a feature branch, wait for its Preview, then
  `python3 tools/dev/shots.py review`. Look at every `CHANGED` shot and at `phone-view.png`.
  For a quick run, add a commit-message line like `[shots: options,tip]`.
- A merge into `main` is gated by a hook (tests, plus a screenshot report with nothing
  unreviewed). Add `[shots-reviewed]` to the merge message only after looking.
- If a change alters the scripted game, the screenshot seed may need replacing (see
  "Randomness" in `ARCHITECTURE.md`).
