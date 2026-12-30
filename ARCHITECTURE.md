# How Oh Heck! is put together

The few things the code can't show. For anything else, read the class.

`core` is the game, `android` its launcher, `lwjgl3` the desktop runs that CI checks it with, `core/src/arena` the bots'
test bench and `tools` the scripts that draw the art and check changes.

## Packages (`core/src/main/java/ohheck`)

Each uses only those above it, never one below. Anything may use `util` and `anim`. Those down to `anim` have no libGDX.

| Package | What's in it |
|---|---|
| `rules` | A whole game (`Match`) and the rules it is played by (`RuleSet`) |
| `parley` | A parley, by its own rules, and who plays it across from you |
| `players` | The roster and the bots |
| `campaign` | Chapters, stages, trick shots, badges and progress |
| `records` | Saved games, the log of finished games |
| `util`, `anim` | Reporting trouble; tweens and the game loop's clock |
| `platform` | Settings, sound, how a launcher runs the game |
| `ui`, `fx` | What every screen shares; effects |
| `table` | The card table, and the parley's |
| `screens` | Every screen |
| `ohheck` | `OhHeckGame`, which connects it all |

## Rules the code can't show

- Bots decide only from a `TableView`, never the `Match`.
- `TableFlow` runs the table's states; each `TableState` holds its own behaviour. The rest of the table hears of events as its `Listener`s.
- What a placard draws comes from `TricksShown`, not `Match.tricksWon`.
- Seating, bots and the deck draw from separate random streams (`TableStreams`), so a change to one leaves the others alone.
- `Settings` and `Records` are the only ways to saved data.

Each workflow in `.github/workflows` and script in `tools/dev` explains itself in its first lines. The screenshot run is in
`docs/SCREENSHOTS.md`, adding content and art in `docs/EXTENDING.md`, the campaign's intent in `docs/CAMPAIGN.md`.
