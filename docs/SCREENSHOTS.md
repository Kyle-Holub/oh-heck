# The screenshot run

Read this only to change `ScreenshotLauncher`, `Tour`, `GameRecorder` or `Autoplay`, or when shots changed that shouldn't have.

- `ScreenshotLauncher` plays a seeded game at fixed steps and saves a picture the first time each wanted state appears.
  `WANTED` lists state prefixes as screens report them in `stateTag()`, and `settleFrames` how long to wait in each.
  It fails, naming the states, if a wanted picture was never taken.
- `Tour` is the timed script: each step waits in a state, then does one thing. `compare.sh` covers a new screen once `Tour` stops at it.
- `./gradlew lwjgl3:screenshots -Pshots=options,tip` takes only those; on CI, a commit-message line `[shots: options,tip]`.
  A third argument sets the window size (`1920x1080` for the Play Store).
- It draws only every fourth frame of a state and the frames it captures, so nothing may move while drawing.

## When the seeded game or its effects move

- **The game went differently** (new players, new bot behaviour): find a new seed where the scripted player wins, so the
  fireworks show, and update `Tour.options`.
- **Only sparks or motes moved:** effects draw from `MathUtils.random`, seeded afresh at each new state and as the `Tour` leaves
  each stop (`Repeatable`). One call more or fewer in a frame moves every spark after it until the next state. Drawing uses
  some too, so drawn frames are counted from the start of each state.
- **A new stop** changes only its own shot, unless it keeps on show longer a screen that later shots carry on from.
- The run leaves out the build number and stays at one day (`Dates.stayAt`).
