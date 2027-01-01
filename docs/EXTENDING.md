# Adding to the game

Read this only when adding one of these, or changing the art or sounds.

| To add | Make |
|---|---|
| A difficulty | A `Difficulty` constant |
| A player's habit | A `Style` constant |
| A player | A `Player` with the next unused id |
| A rule | A field of `RuleSet`, in its code, with a toggle on the custom game setup's Rules page |
| A preset | A `GameMode` constant |
| A campaign chapter | A `Chapter` constant |
| A trick shot | An entry in `TrickShots` (its test checks it can be solved; the arena's `ShotSearch <shot id> [tries]` finds deals) |
| A badge | A `Badge` constant |
| A card back or felt | A `Cosmetic` constant, its art in `tools/deck_art.py` |
| A reaction to table events | A `TableFlow.Listener` |
| A table state | A `TableState` constant |
| A pause-menu choice | A `MenuItem` constant |
| A setting | An `OptionItem` on its page in `OptionsScreen` (a new category is one more page) |
| A menu screen with categories | A screen using `SideTabs` |
| A screenshot-run stop | A step in `Tour` (see `SCREENSHOTS.md`) |

## Art and sound

- Images, fonts, launcher icons and the store's icon and feature graphic come from `python3 tools/build_art.py` (`--check` lists
  what differs). It needs `pip install -r tools/requirements.txt` and the fonts-dejavu-core and fonts-texgyre packages.
- Sounds come from `python3 tools/make_sounds.py`.
- Never edit what they make by hand; commit it with the change to the tools.
- The hand-lettered word images (`titleText.png` and the like) are source files. The store's screenshots
  (`android/store/screenshots`) are picked by hand from a 1920x1080 screenshot run.
