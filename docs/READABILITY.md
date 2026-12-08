# Why some of the code got hard to read

A review in December 2026 measured the code with PMD's cognitive complexity rule. Of about 1,770
methods, 52 scored 12 or more. The worst ones grew the same few ways. They are written down here so
the rules in `CLAUDE.md` make sense.

- **Motion worked out inline.** Animation code computed every quantity of a moment (size, glow,
  tilt, flip) with one ternary chain per quantity, in the middle of the drawing calls
  (`ChapterClearedScreen.drawPrize`). The reader rebuilds the timeline once per variable. Fix:
  work out the moment first, in a `switch` on its phase, then draw it.
- **One loop doing every job.** Each new effect (drag, hover, a refused card shaking, the ripple
  when the hand re-sorts, dimming) was added as one more branch in the same per-card loop
  (`CardSprites.hand` and `draw`), because that was the smallest change each time. Fix: one method
  per job, called in order.
- **Modes nobody names.** A screen gained modes one feature at a time (unfold, map, entering a
  seal, hall, door, corridor), each with a timer or a nullable field. No field says which mode is
  current, so every method works it out again from the timers, in its own order (`CampaignScreen`).
  Fix: a `Mode` enum worked out in one place.
- **State lists repeated at the use site.** `state() == A || state() == B || ...` copies the
  question "which states hide the trump card?" wherever it is asked. Fix: ask `TableState`.
- **Positional floats.** Drawing helpers grew one float parameter per new need (x, y, w, h,
  alpha, tilt, lift), so calls are rows of numbers with no names. Fix: pass the `Rectangle` or
  `Pose` the caller already holds.
- **Tuning numbers inline.** About 450 lines carry a bare float (0.3, 0.6, 38) that someone tuned
  by eye. Inline they look arbitrary; as a named constant they say what they tune.
- **Flags that switch jobs.** A `boolean` parameter added to reuse a method for a second job
  (`TipPanel.draw(..., ringed, ...)`) leaves both jobs mixed in one body. Fix: two methods.

KISS is a cause too, read too literally: "fewest files and hops" kept methods long. Smaller named
methods in the same class add no hops, so they are still KISS. They are also where a reason goes:
the no-comments rule stays, because a name is checked by the compiler every time the code changes
and a comment is not, so the method's name carries the why.
