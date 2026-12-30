# Oh Heck!

A trick-taking card game (also known as *Oh Hell*): bid the exact number of tricks you'll take, then take exactly that many. You play against three computer opponents, drawn from a cast of twelve with their own levels and habits (the difficulty setting decides how likely you are to meet the experts), over 8 hands of 1 to 8 cards (or 8 down to 1, in Options).

Built with [libGDX](https://libgdx.com/) for Android. The original 2017 Java Swing version is preserved on the `release/alpha-1.0.6` branch.

## Playing on Android

Oh Heck! is installed from this repository's [Releases](https://github.com/Kyle-Holub/oh-heck/releases), not the Play Store. Every change to the game merged into `main`, and every release, builds the app and publishes it as a "Dev build" pre-release. **New players: see [docs/INSTALL.md](docs/INSTALL.md)** for step-by-step setup. In short:

1. Install [Obtainium](https://github.com/ImranR98/Obtainium/releases).
2. Add the app with this repository's URL and turn on **Include prereleases**.
3. Install **Oh Heck!**. Obtainium offers each new build as an update.

## Controls

- **Bidding:** tap a number.
- **Playing:** the cards you may play are raised. Tap one to play it, or drag it onto the table.
- **Menu:** the Menu button (or the phone's back gesture) pauses the game. Games in progress are saved, so you can continue later.

## Development

[ARCHITECTURE.md](ARCHITECTURE.md) says how the code fits together, [docs/EXTENDING.md](docs/EXTENDING.md) how to add to it and
[docs/SCREENSHOTS.md](docs/SCREENSHOTS.md) how the screenshot run works.

```sh
./gradlew core:test        # rules, computer players, saved games, the table's flow (thousands of simulated games)
./gradlew lwjgl3:screenshots   # play the scripted game on the desktop backend, saving screenshots to build/screenshots
./gradlew android:assembleDebug   # needs the Android SDK; skipped automatically without one
```

### The computer players' arena

When changing how the computer players bid or play, measure it in the arena: it plays thousands of games in duplicate (each deal four times, the player under test in every seat, so card luck cancels out) and reports points per hand, exact bids by round and win rates. It isn't part of the build or the tests.

```
./gradlew core:arena                         # each level at a table of its own, by round
./gradlew core:arena -Parena="vs 400"        # each level against the one below
./gradlew core:arena -Parena="effort 100"    # Hard's strength and speed at half, normal and double thinking
./gradlew core:arena -Parena="players 200"   # each of the twelve players against three plain Normal ones
./gradlew core:arena -Parena="learn 4000"    # regenerate core/src/main/java/ohheck/players/BidTable.java
```

The Normal players bid from `BidTable`: how often each card took a trick in simulated games, by hand size, trump or not, rank, how many cards of its suit the holder had, and their place in the bidding. Regenerate it (twice, since each round learns from the play of the last) after changing how they play. Without a computer, the same experiments can be run on GitHub: Actions, then **Arena**, then **Run workflow**; the results appear in the run's summary.

GitHub runs the tests on every push. Changes to the game pushed to `main` also build the APK (signed with the key in the repository's secrets), publish it as a dev build for Obtainium, and play a scripted game whose screenshots are attached to it. Pushes to `refactor/*` or `feature/*` only play the scripted game, attaching the screenshots to a private draft release, to check a change before it ships.

| Path | Contents |
| --- | --- |
| `core/src/main/java/ohheck/rules`, `players`, `records` | The rules, the computer players and the roster, saved games and statistics. No graphics |
| `core/src/main/java/ohheck/table` | The card table: `Table` (played on `screens/TableScreen`), its states and timing (`TableFlow`), layout, drawing, taps, and `Autoplay` (the scripted screenshot run) |
| `core/src/main/java/ohheck/screens`, `ui`, `fx` | The other screens (title, options, roster, high scores and statistics), what screens share, and the effects |
| `core/src/test/java` | Tests for the rules, the players, saving, the table's flow, taps and layout, and the wording |
| `android` | Android launcher, icon and manifest |
| `lwjgl3` | The scripted screenshot run used on GitHub, on libGDX's desktop backend |
| `assets` | Images, music, sound effects, fonts and the rules text |
| `tools/` | Scripts that draw the cards, icons and frames (`make_art.py`), the app icon (`make_icon.py`) and bake the fonts (`make_fonts.py`); `build_art.py` runs them all |

All artwork, music and sound effects are by Kyle Holub. Fonts: Cinzel (The Cinzel Project Authors) and EB Garamond (The EB Garamond Project Authors), SIL Open Font License; see `assets/fonts/Cinzel-OFL.txt` and `assets/fonts/EBGaramond-OFL.txt`, with the suit signs from DejaVu Sans (see `assets/fonts/DejaVu-LICENSE.txt`).
