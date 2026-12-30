# Working on Oh Heck!

Read a doc only when its line applies: `ARCHITECTURE.md` (short) for how the packages fit, `docs/EXTENDING.md` to add content (a rule,
player, badge, setting, table state...) or change art or sound, `docs/SCREENSHOTS.md` to change the screenshot run,
`docs/CAMPAIGN.md` to change the campaign's design.

## Conventions

- **Keep it simple (KISS):** write the simplest code that does the job. A plain method or
  class beats a new interface, pattern or layer; add an abstraction only when two real uses
  need it today, not for a future that may not come. Delete what isn't used, and prefer
  fewer files and fewer hops between them to clever generality. When a change makes the
  code simpler, that's a reason to make it.
- **Readable to a colleague:** one job per method; a screen with more than two modes names them in an enum worked out in
  one place; a question asked of several `TableState`s is a flag on `TableState`; pass a `Rectangle` or `Pose`, not long
  runs of floats; name tuning numbers as constants; split a method whose `boolean` picks between two jobs.
  `tools/dev/complexity.sh` checks the rest (its first lines list it).
- **No casts:** keep an object's real type where it is made, or use `instanceof` with a name. Only numbers are cast.
- **Branches:** `main` is the only lasting branch. Each change gets a short-lived branch from it,
  `feature/<topic>` (CI previews the screenshots), or `refactor/<topic>` when nothing a player sees or hears
  should change (CI also compares it with `main`), merged back once finished (CI publishes a dev
  build). Don't commit straight to `main`, and don't merge anything half done: it goes out as a
  build. A release is one command (the `release` skill); GitHub
  tags it `alpha-X.Y.Z`. No step waits for the user.
- **Packages:** a package uses only those above it in `ARCHITECTURE.md`'s list. `rules`, `parley`, `players`, `campaign`, `records`, `util` and
  `anim` stay libGDX-free. Put new game logic and timing there, or in small gdx-free classes like `GameEnd`, and test it.
- **Screens depend on `GameHost`**, not `OhHeckGame`; helpers that draw take a `Painter`,
  not a screen; table parts read `TableScene` and act through `TableActions`; taps find
  buttons in `OverlayTargets`.
- **Saved data has no backward compatibility:** `SavedGame`, `Stats`, `Match.save` and high
  scores read only their current format. Anything unreadable (an older save included) is
  reported through `Log` and set aside. Test that each format reads back what it writes.
- **Player ids are permanent.** Look players up with `Player.byId`. A new player gets the
  next unused id.
- **Bots:** anything that changes how they play is measured with the `arena` skill before and after. Don't make Easy harder.
- **Game loop and motion:** screens implement `update(step)` and `draw()`, never `render`;
  all movement and timing goes in `update`: nothing may move in `draw`. Name each movement as a `Tween`
  (`ohheck.anim`), and move table cards by setting `CardSprites` targets. Don't make new
  strings or objects every frame: use `Numbers` and cached lines.
- **Comments:** only one `/* */` block at the top of a class, saying plainly what the
  class is for, and only when its name doesn't already say it. No comments inside a
  class: no `//` notes, no section dividers, no commented-out code. If code seems to
  need a comment, rename or restructure it until it doesn't; a rule the code can't show
  (a saved format's order, a platform limit) goes in the class comment.
- **No javadoc:** never write `/** */`, `{@link}`, `{@code}`, `@param` or HTML in comments.
  Name things so the signature says what a method takes and returns.
- **Generated files:** never edit by hand. Never open or print a `*BidTable.java` either (up to 8,000 tokens of numbers each, exempt
  from the comment rules): the `arena` skill regenerates them.
- **Docs:** ordinary features edit no docs. `ARCHITECTURE.md` changes only when a package or module is added, removed or given
  another job; `docs/CAMPAIGN.md` only when the campaign's design does. Never add class lists or behaviour to either.
- **Text and spacing:** the game font has no Unicode minus sign. Use "-".
- **Player-facing text** follows the `humanize` skill whenever a change adds or edits it.
- **Facts shown on screen** (scores, odds, player names, hand counts) come from the rules
  and the roster, not copied text.
- **Rules in play:** code playing a game asks `match.rules()`.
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
  (or `/clear`) for the next one.
- **No code, no checks:** a change to Markdown alone (CLAUDE.md, docs) needs no tests,
  preview, screenshot review or dev build; commit it and merge it straight away. CI runs
  only Tests on it (a release needs them; don't wait) and the merge gate lets it through.
- **No game change, no build:** a change outside `core/`, `lwjgl3/`, `android/` and `assets/`
  (CI, dev tools, skills) needs its tests but no preview or dev build: the merge gate skips
  the screenshot check, and CI builds only when the game or its build files change (`android.yml` and `actions/setup` count), so no `[skip ci]`.
- **Batch small asks:** do several small fixes in one change and one ship, not one ship each.
- **Screenshots:** look only at `CHANGED` shots, once each. `phone-view.png` is a large image: open it only when a `CHANGED` shot is
  of the card table, once. Prefer the `[shots: ...]` quick run.
- **Waiting:** wait on a preview or dev build with one blocking command, not repeated checks.
- **Reading:** read only the part of a file you need (`grep`, `sed -n`), not whole files. Of a failed CI run, read only the lines
  after "What went wrong"; if the cause needs a stack trace, `gh run rerun <id> --failed --debug` prints them.
- **Effort:** use low reasoning effort and, where the user picks it, a cheaper model for
  mechanical work (merges, renames, regenerating art, screenshot reviews).

## Checking changes

**Ship every finished change without asking:** once a request's change is verified, merge
it into `main` and publish the dev build (the `ship` skill), then report
the build number. Once the build is out and the request is done, send a push notification
naming the build and what it brings (one line, e.g. "dev-0094 ready: Poker Face mode").
When the user asks for a release, follow the `release` skill.

Use the `verify` skill after every change (it says which checks a change needs) and the `ship` skill to merge.
A hook gates merges into `main`: tests, a screenshot report with nothing unreviewed, and for a `refactor/`
branch a passed Compare. Add `[shots-reviewed]` to the merge message only after looking.
