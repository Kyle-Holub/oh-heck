---
name: humanize
description: Write or rewrite Oh Heck!'s player-facing text (tips, briefings, popups, labels, button text, options, player habits, Flourish lessons, badges) so it reads like a person wrote it, not an AI. Use whenever a change adds or edits text the player sees, and when asked to humanize, reword, tidy or audit the game's wording. Audits list every line with a proposed rewrite for the user to edit before anything changes.
---

# Humanize the game's text

The rules below come from the user's own corrections to the practice-round tips (Dec 2026): each
"Before" was written by Claude, each "After" is what the user changed it to. Follow them for any
text a player reads.

## The rules

1. **Define a word before you use it.** No game term (trick, trump, set, bag, hook, widow) before the
   game has taught it. Quote a term in the sentence that defines it.
   - Before: "Predict how many tricks you'll win, then win exactly that many." (the welcome tip, before
     "trick" is taught)
   - After: "Predict how many of your cards are winners, and don't be low or high."
   - After: "Everyone plays one card in turn: that makes up a 'trick.'" / "a card turned up defines the
     'trump suit.'" / "Missing your bid, or 'getting set', is..."
2. **True to the game.** Read the code before stating how something works; never describe it from memory.
   Numbers, names and counts come from the rules and the roster, not typed in.
   - Before: "The first dealer is picked at random." After: "The first dealer is picked by high card."
3. **Say it where it matters, and once.** Chapter 1 explains the campaign; later chapters brief only
   what's new to them. Put a fact at the moment the player meets it, and don't
   repeat it in a second tip.
   - The hand-count tip moved from hand 1 to hand 2, when the hand first grows.
   - Getting set moved out of the scoring tip into its own tip, beside a player who just got set, so
     the scoring tip only covers making your bid.
4. **Plain joins, not colon punchlines.** Don't hinge a sentence on a colon or a dash to land a reveal.
   Use a comma, "so", "which is why", or two sentences. (A colon that only introduces a term being
   defined, or one-word labels like "Set: you won 2", are fine.)
   - Before: "That's everything: good luck!" After: "That's everything, good luck!"
   - Before: "The dealer's hook is how the game gets its name: Oh Heck!" After: "Someone always gets
     set, which is why the game is called Oh Heck!"
5. **Concrete beats abstract.** Show the pattern with real values.
   - Before: "1, then 2, then 3, and so on up to 8 in a full game." After: "Round 1, one card. Round
     2, two cards, and so on."
6. **Labels are short and start with a verb.** A door, a button or a goal is not a sentence. Shorten
   rather than wrap.
   - Before: "Make a bid higher than Nathaniel's". After: "Outbid Nathaniel".
   - Short must still be plain: a label can't lean on a word the game never defined. "Sweep a 3+
     card hand" became "Bid and win every trick" (its count line says "Hands of 3+ cards"), and
     "Lead at the bell" became "Lead after hand 13". A challenge goal must fit its popup beside the
     results' Tricks button: no wider than "Sweep a 3+ card hand".
7. **Everyday words.** "someone", not "somebody"; keep the small words that make a sentence natural
   ("can still score 10"). No "unique", "canny", "journey", "truly", "simply", no "plays otherwise".
8. **No flourishes for effect.** No closing fragments ("Hard to rattle." "Take it away."), no
   rule-of-three lists, no rhetorical set-up, no cheering.
9. **Characters and fonts.** No em or en dashes. The game font has no Unicode minus: write "-5".
10. **It must fit.** Check the line in the screenshot at phone size (`phone-view.png`); if it
    overflows, cut words before shrinking or wrapping.

## Writing new text

Apply the rules as you write, then run `python3 tools/dev/wording.py <changed files>` and fix or
justify every flag. Its flags are hints, not verdicts: rule 4 allows a defining colon.

## Auditing the rest

1. **List.** `python3 tools/dev/wording.py` prints every player-facing string with its file and
   line (`--flagged` for just the flagged ones; a path for one file). Skip the sources in "Already
   reviewed" below unless asked.
2. **Show, don't change.** Present one source (or one screen) at a time as a numbered list:
   where and when it shows, the current text, your proposed rewrite, and which rule it breaks.
   Leave a line alone when it already reads well, and say so. Numbers built from the rules stay
   built from the rules: show them with their current values.
3. **Let the user edit.** They answer by number, often with partial wording ("3. ...a card turned
   up defines the 'trump suit.'"). Fill in the rest to match, post the revised list once more, and
   change nothing until they say go.
4. **Apply.** Edit the strings; update tests that check wording (`BriefingTest`, `PracticeRoundTest`,
   `WordingTest`, `TableChallengeTest`, ...); verify and ship as usual (the `verify` and `ship` skills).
5. **Record.** Add the source to "Already reviewed" in this file, with the month, in the same change.

### Where the text lives

| Source | What it holds |
|---|---|
| `campaign/PracticeCoach.java`, `PracticeRound.java` | practice-round tips and results |
| `campaign/Briefing.java` | chapter, table, Flourish and showdown briefings |
| `campaign/TrickShots.java`, `TrickShot.java` | Flourish titles, lessons and results |
| `campaign/TableChallenge.java`, `table/ChallengeView.java` | table challenges |
| `campaign/House.java`, `Twist.java` | notice-board rules, champions' rules |
| `players/Player.java`, `Style.java` | player habits (trait) and habit words |
| `campaign/Badge.java`, `Cosmetic.java` | badges and unlockable looks |
| `ui/Wording.java` | sentences built in play (refusals, winners, results) |
| `screens/OptionsScreen.java` | option and custom-rule descriptions |
| `screens/*`, `table/*` | screen titles, buttons, notes and popups |

### Already reviewed

- `campaign/PracticeCoach.java`: the practice-round tips (Dec 2026)
- `campaign/TableChallenge.java`: challenge goals (Dec 2026)
- `campaign/House.java`: the scoring rows (Dec 2026)
- `screens/PlayMenuScreen.java`: the skipped-tutorial note (Dec 2026)
- `campaign/Briefing.java`: chapter 1 popups (Dec 2026)
- `campaign/TrickShots.java`: chapter 1 Flourish lessons (Dec 2026)
- `campaign/Twist.java`, `screens/OptionsScreen.java`: Momentum (Dec 2026)
- `campaign/Briefing.java`: chapters 2-4, now only what's new to each chapter (Dec 2026)
- `campaign/TrickShots.java`: chapters 2-4 Flourish lessons (Dec 2026)
- `campaign/Twist.java`, `screens/OptionsScreen.java`: Hands won and the widow (Dec 2026; the options keep a shorter widow line to fit its row)
- `campaign/TableChallenge.java`: the sweep and bell goals (Dec 2026)
- `players/Player.java`, `Style.java`: every habit and habit word (Dec 2026)
- `campaign/Badge.java`, `Cosmetic.java`, `screens/BadgesPage.java`, `CollectionPage.java`, `ChapterClearedScreen.java`: badges and looks (Dec 2026)
