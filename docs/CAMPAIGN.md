# Oh Heck! Campaign Outline

Final revision, 2026-11-23. Worked out in the [campaign outline doc](https://claude.ai/artifact/9YBc2MMojUx3GKHZxb9ye1).

## 1. Overview

The title screen splits into **Campaign** and **Custom game**. Campaign is a guided climb through chapters, each built on one game mode; Custom game is today's game, with every rule toggle.

- **Campaign:** chapters in order, each with table play, trick shots, a final table and a duel to pass.
- **Custom game:** pick a mode or set the rules yourself, as in Options today.
- Both share the roster, the rules engine and the bots; Campaign adds progress, unlocks and badges.

A new player's first Play asks "New to Oh Heck?": Teach me plays a four-hand practice round that teaches the rules as they come up, then turns into the Chapter 1 card and opens chapter 1's welcome. I know how to play goes straight to the Play menu.

## 2. Campaign structure

Each chapter is a table: a group of players, their house rules (its game mode) and a champion. It has four steps: win at the table, sharpen up with its trick shots, win a final table with the champion sitting in, then win a duel to move on.

1. **Table play:** win a full four-player game under the chapter's mode (section 5).
2. **Trick shots:** puzzles that teach the chapter's mode (section 4). Optional practice, open once the table is won.
3. **Final table:** the champion takes the top seat for a full game under the house rules plus the champion's duel twist (chapter 1: momentum). Open once the table is won; winning it opens the duel.
4. **Duel:** beat the chapter's champion one-on-one. Winning the duel opens the next chapter (section 6).

| Chapter | Mode | Table rivals | Duel champion |
| --- | --- | --- | --- |
| 1 | Classic | Edmund, Barnaby, Horatio | Nathaniel |
| 2 | High Stakes | Rupert, Cornelius, Oswald | Phillip |
| 3 | Poker Face, trumps must be broken | Virgil, Percival, Phillip | Mortimer |
| 4 | Marathon | the Hard players | Wilfred |

The rival line-ups are a first pass; the mode order runs from the most familiar game to the longest.

## 3. Campaign screen: the map of taverns

The campaign opens looking out into mist and sparkles; the eye drops through them to a map inlaid in the walnut tavern table, with a tavern for each chapter along a brass road, and a lamp held over the chapter in progress.

- **A tavern** is a brass medallion with its suit emblem, its Roman numeral above, and its mode and six seals below in its suit (the table, three trick shots, the final table, the duel); a seal lights gold when it's won. The road past a cleared chapter is polished gold; ahead, it is dull brass.
- **Locked taverns** are dark bronze with a padlock that jiggles when tapped. The chapter in progress glows under the lamp, which moves on to the next chapter when it opens. Clearing a chapter breaks the next tavern's lock with sparks.
- **Tap a tavern** and the eye is drawn into its medallion as the map goes dark; sparkles gather, the medallion twists away into a whirl of sparkles and fog, and the chapter fades in through it.
- **A chapter's intro** comes in tap-through popups, each shown once; Chapter info replays the ones already seen:
  1. On entering: "Welcome to the Tavern of Spades. Here, Classic Oh Heck is played: hands of 1 to 8 cards, where a made bid scores 10 plus 2 per trick." The tavern is named for the chapter's suit; the line comes from its rules.
  2. Back in the hall after the first table won: "Well played" (each player has their own quirks), "The players" (tap one for their quirk) and "Trick shots" (set hands, played face up, that ready you for the champion).
  3. Through the trick shot door: the champion's rule, as at the final table and in the duel. The door then opens on a picker of the chapter's shots, each marked made or not; tapping one plays it.
  The table door goes straight to the table; the final table and the duel are briefed before their first play.
- **A chapter** is a hall of four arched doors, one per stage, each locked until the stage before is won. A door swings open on a dark doorway of mist and sparkles and the camera dives through; the duel's door leads instead down a corridor to the champion (a tavern's back passage in chapters 1 and 2, torchlit stone in 3 and 4), to a door left ajar in the champion's light.

## 4. Trick shots

Trick shots are hand-built puzzles that each teach one thing about their chapter, to bring to the duel. Every hand is face up, the deal is fixed, and there is a right line of play. No stars and no undo: a restart deals the shot again.

- **The chapter's real game.** A shot plays under the final table's rules (the house rules plus the champion's twist), with the champion and the chapter's rivals in their final-table seats (named Left and Right, the champion in brackets: "(Nathaniel)"), each playing his own habits at a Normal player's strength. The same moves always meet the same replies.
- **A lesson.** A shot opens on its lesson (tap to start), ends on "Shot made!" or shows the lesson again when missed, and Review steps back through each trick. Making a chapter's last shot ends on "Every shot made!" and a word on the final table. Back returns to the shot picker.
- **Goals:** *Make it* (make exactly your bid), *Set them* (make your bid and stop the outlined player making his), *Choose the bid* (the one bid you can make), *Name the trump* (choose trump, then make your bid), *Mend the hand* (swap a card with the widow, then make your bid), *Sudden death* (a one-card tie-break).
- **Starting positions.** A shot can open mid-game: a momentum streak running, last hand's top bidder named (to pick trump or take the widow), or a tie for sudden death.
- **Supply:** three per chapter, written by hand from deals found with the arena's `ShotSearch`:

| Chapter | Shots |
| --- | --- |
| 1, Nathaniel the trump counter | Count trumps, Keep the streak, Draw trumps |
| 2, Phillip the greedy | Name the trump, Greed's price, The big call |
| 3, Mortimer the void maker | Behind the curtain, Break the trumps, Sudden death |
| 4, Wilfred the thinker | The widow's gift, The long count, The hook |

- Each shot is checked by a solver in the tests: at least one line wins, at most a quarter of lines win (sudden death aside), and a shot that asks for a choice has exactly one right first choice.

## 5. Table play

Table play is a normal four-player game under the chapter's mode; finishing first clears it and unlocks the duel.

- The three table rivals are fixed per chapter (section 2), so each chapter has its own cast.
- Lose and you simply play again; the rivals stay the same and the deal changes.
- It uses the existing game screen, rules and bots unchanged.
- **Trumps must be broken** (chapter 3, and a Custom game toggle): no trump may be led until one has been played on another suit, unless the leader holds only trumps. Unplayable trumps are greyed, and the trump card cracks at the break.
- **The halfway bell:** a game whose hands go up and back down (the Marathon, chapter 4) pauses once after its biggest hand: a bell, the innkeeper's chalk slate of standings and a fresh deck, about six seconds, a tap skips it.

## 6. Duels

A duel is you against the chapter's champion, one-on-one; winning it is the only way into the next chapter.

- **Short deck:** 9 through Ace (24 cards), hands of 1 to 6 cards, so most of the deck is in play and counting matters.
- **Hidden hands:** the champion's cards are never shown; nothing in a duel reveals an opponent's hand.
- **Momentum:** make your bid twice running and the next hand scores x2 (chapter 1's twist; the other duels play their own twist instead).
- **Champion quirks:** the champion's style shows plainly, but only ever as a choice between sensible moves (Phillip takes the higher of two sound bids; Mortimer empties his shortest suit first when it costs nothing). A quirk never overrides common sense: no zero bid on the trump ace, no thrown hand.
- **Length:** best of five short hands, about 2 to 3 minutes.
- **Within the chapter's mode:** a High Stakes duel scores big bids, a Poker Face duel bids blind.
- **The entrance:** each duel opens with something showy for the champion, e.g. the chapter card flipping over and dealing itself into their seat. The exact form is left to the build.

**Duel variations**, so the four duels don't play alike:

| Variation | How it plays | Why it's fun |
| --- | --- | --- |
| Standard | points, with momentum | the baseline |
| Winner picks trump | whoever made the highest bid last hand (and made it) chooses the trump suit once the next hand is dealt | a made bid earns a real choice, not just points |
| Hands won | the duel counts made bids, not points; a tie goes to sudden death, one hand of a single card | every hand is a must-make; ties are tense |
| The widow | two cards lie face down to the side; whoever made their bid last hand may swap one card from their hand for one of them before bidding | a made bid buys a chance to mend a bad hand |

Proposed: chapter 1 Standard, chapter 2 Winner picks trump, chapter 3 Hands won, chapter 4 The widow, with Marathon's up-and-down hand sizes.

Losing a duel costs nothing but the walk: Continue returns to the chapter, and the duel's door is still open.

## 7. Unlockables and badges

Progress pays out in things you can see and use, and badges mark what you have done.

- **Unlockables:** each chapter has six seals, one per stage won (the table, each trick shot, the final table, the duel). Nothing unlocks until the duel is won; then 2 seals unlock its table felt, 4 its card back and 6 its champion's card faces, chosen in the Hall of Fame's Collection, where a locked look shows as a grey card under a padlock. The duel clears the chapter whatever the count; missed shots can be played later for their seals. Every mode stays open in Custom game from the start; the campaign unlocks looks, not modes.
- **Badges:** one for each champion beaten in a campaign duel, plus one-off feats, all shown in the Hall of Fame. Feat examples: *First Duel* (win any duel), *Clean Sweep* (make every bid in a game), *Big Spender* (make a bid of 5 or more under big bids), *Poker Face* (win a blind-bid game without a miss), *Marathoner* (finish a Marathon).

## 8. Custom game

Custom game is today's game, unchanged: pick Classic, High Stakes, Poker Face or Marathon, or set every rule yourself.

- High scores and statistics keep working as now.

## 9. MVP scope and build order

The MVP is the Campaign / Custom game split with chapter 1 playable end to end; each step below ships as its own dev build.

1. **Title split:** Campaign and Custom game buttons; Custom game is today's Play.
2. **Duel:** a two-player short-deck rule set with momentum, champion quirks and the four duel variations; bots learn two-player bidding and pass the arena.
3. **Campaign chapter 1:** the chapter hand screen, table play with fixed rivals, the duel gate, saved progress.
4. **Trick shots:** the puzzle screen, 3 Classic puzzles (one of each goal), and the solver test.
5. **Practice hand-off:** the practice round ends by opening chapter 1.
6. **Badges and unlockables:** the first badges on Records (including the chapter 1 champion's), chapter 1's card back and felt.
7. **Chapters 2 to 4.** Chapter 2 (High Stakes; winner picks trump; the Midnight back and felt), chapter 3 (Poker Face; hands won, with sudden death; Amethyst) and chapter 4 (Marathon; the widow, with up-and-down duel hands; Gilded) are playable.

## 10. Decisions

Settled for the MVP.

- Rival line-ups per chapter: as in section 2.
- No undo in trick shots; three per chapter, each teaching one thing about it.
- A lost duel costs nothing; its door stays open.
- Every mode stays open in Custom game; the campaign unlocks card backs, felts and card faces, not modes.
- Cosmetics: a card back, a table felt and the champion's card faces per chapter, drawn by the art scripts.
- Momentum scores only your own streak; breaking the champion's streak earns nothing.
- Champion quirks choose between sensible moves and never override common sense.
- Each champion beaten in a campaign duel earns a badge.
- New players learn in a practice round that leads into chapter 1; the old tutorial pages are gone.
- Nothing ever shows an opponent's cards. Ruled out: dialogue, dailies, hints, a drafted deal, an open final hand, wagers that can be farmed, called cards, quirks that escalate, a second sitting, badges on the placard, a campaign record page, a declared blind zero, moonshots, bowers, court powers, a trump auction, marriage bonuses, press on, the cloud, the bomb, the excuse, a champion's card, side prizes, a joker call.

## 11. Later

Agreed in principle, not in the MVP.

1. **Gauntlet:** after the last chapter, duels in a row against every champion; how far you get is a high score.
2. **Open stock:** a mode where the cards not dealt lie face up, so you know exactly what is out. Pulled from duels; it may make a good game mode of its own.
3. **Double as a power-up:** make your bid three hands running to earn one Double for the rest of the duel; play it after the first trick to double that hand, win or lose. The champion can earn one too.
4. **Bags in Marathon:** every trick over your bid is a bag, and every fifth bag costs 25 points. Worth trying where the game is long enough for bags to pile up.
5. **Jokers:** two jokers join the deck (54 cards); a turned-up joker means no trump that hand. Tap a joker and choose **Take** (beats every card, trumps included) or **Duck** (loses to every card); it may be played at any time, even when you could follow suit. Led, the next card played sets the suit. In one trick the first Take wins, and two Ducks leave it to the best ordinary card. A joker is a trick you can claim or refuse later, and the bots bid it that way. Only Take or Duck, because naming a suit and rank mid-trick is too fiddly on a phone.
