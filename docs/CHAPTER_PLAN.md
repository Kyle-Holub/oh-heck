# Trick shots that teach, and emblems that pay

Draft, 2026-12-03. Three changes to the campaign:
- trick shots that teach the chapter's twist through its champion (sections 1 and 2);
- suit emblems earned stage by stage, which unlock the chapter's looks (section 3).

Section 5 keeps ideating on each chapter.

## 0. Where things stand

Each chapter has four stages: the table, three trick shots, the final table and the duel.

The trick shots are fixed-deal puzzles with every hand face up, played under the chapter's mode. They have three goals: *Make it*, *Block*, and *Choose the bid*. The other players are unnamed and play as Normal players would. A shot has a Restart button, and Try again when it's lost.

The shots are optional, and nothing depends on them, so they read as a side quest. They also rehearse the chapter's mode, but never its twist (momentum, winner picks trump, hands won, the widow) or its champion. Those are exactly what the final table and the duel test.

## 1. How the shots change

1. **The chapter's real rules.** A shot is played under the house rules plus the chapter's twist, as the final table is, not under the mode alone.
2. **The champion sits in.** He is named, in his seat, and plays his habit: his Style, not a Normal player. The other seats are the chapter's rivals, also named. Every shot is now a lesson about the person you're about to duel.
3. **Each shot teaches one thing, and says so.** A short briefing names the lesson before the shot. A solved shot ends on a one-line takeaway (*"A trump counter's bid is his trump count."*). The duel's briefing recalls the three takeaways.
4. **New goals for the twists.** Next to Make it, Block and Choose the bid:
   - **Name the trump:** pick the trump suit, then make your bid.
   - **Mend the hand:** swap a card with the widow, then make your bid.
   - **Sudden death:** win the one-card tie-break.
5. **A starting position.** A shot can open mid-game: a momentum streak already running, last hand's top bidder (who picks the trump, or uses the widow), or a tie that sends the game to sudden death.

**What the engine needs:**

- **`TrickShot`** gains:
  - the rules: the chapter's house rules plus its twist;
  - the champion's seat;
  - the starting position: the streak, last hand's top bidder, or the tie;
  - the widow's two cards.
- **New goal types:** the solver test also tries each choice the goal offers (four trump suits, or every swap of a hand card for a widow card) and checks that at least one choice wins.
- **Bots:** the champion's seat plays his `Style` bot, the rivals theirs. No bot changes, so the arena is untouched.

## 2. The twelve shots

Each line gives the shot's goal, the lesson it teaches, and how the champion's habit carries it. Hands are dealt to fit; the solver test proves each one can be won.

### Chapter 1, Classic, momentum: Nathaniel, the trump counter (he bids one trick for each trump and ace he holds)

| Shot | Goal | Lesson | Nathaniel's part |
| --- | --- | --- | --- |
| **Count his trumps** | Choose the bid | Bids tell you what's in other hands. | He bids 2, so he holds two trumps or aces. Knowing where the trumps are, there's one bid you can make. |
| **Keep the streak** | Make it | Momentum: protect a live streak with the safe play. | You've made two bids running, so this one scores double. The greedy play loses the streak; ducking keeps it. |
| **Draw his trumps** | Block | Lead trumps to empty a trump counter's hand. | He's on momentum and counted on a low trump. Lead trumps early and his counted trick never comes. |

### Chapter 2, High Stakes, winner picks trump: Phillip, the greedy (between two close bids he takes the higher)

| Shot | Goal | Lesson | Phillip's part |
| --- | --- | --- | --- |
| **Name the trump** | Name the trump | Pick the suit that turns your long suit into tricks. | You made last hand's top bid. One suit makes your bid of 3; the obvious suit hands Phillip his. |
| **Greed's price** | Block | An overbidder can be starved. | He bid one more than his hand holds. Duck under his marginal card so it never wins. |
| **The big call** | Choose the bid | Under big bids, a confident bid is worth far more than a safe one. | The safe bid is 1. The biggest bid you can make is 3, and it's worth far more. Phillip's greed sets up the trick you need. |

### Chapter 3, Poker Face (blind bids), hands won: Mortimer, the void maker (he throws away his short suits early, to trump them later)

| Shot | Goal | Lesson | Mortimer's part |
| --- | --- | --- | --- |
| **Behind the curtain** | Choose the bid | With blind bids, bid on your own hand alone; the dealer still can't make the bids add up. | Every bid is hidden until all are in. Your bid has to work whatever the others bid. |
| **The void** | Block | Count the suits he's out of, then pull his trumps before cashing your winners. | He has emptied his clubs and will trump the next one. Draw his trumps first, then cash your clubs. |
| **Sudden death** | Sudden death | With one card, bid exactly what it's worth. | A tie for first: one card each. Under hands won, only a made bid scores, so read his lead. |

### Chapter 4, Marathon, the widow: Wilfred, the thinker (he reads every bid and rarely misses)

| Shot | Goal | Lesson | Wilfred's part |
| --- | --- | --- | --- |
| **The widow's gift** | Mend the hand | A swap with the widow can turn a bid you'd miss into one you make. | You made last hand's top bid. One of the two cards set aside turns a bid of 2 you'd miss into one you'd make. |
| **The long count** | Make it | In long hands, count the trumps that have gone. | A 7-card hand. Wilfred keeps his trumps back. Count them out before you lead your last winner. |
| **The hook** | Block | As dealer, the hook is a weapon. | You bid last and can't make the bids add up. Choose the bid that leaves Wilfred, not you, to be set. |

## 3. Emblems: the chapter's suit, earned stage by stage

Each chapter's suit (♠ I, ♦ II, ♥ III, ♣ IV) is already its emblem: on the tavern medallion, the chapter card and the hall. A chapter has **six emblems** to earn, one per step:

| Step | Emblems |
| --- | --- |
| Win the table | 1 |
| Each trick shot solved | 3 (one each) |
| Win the final table | 1 |
| Beat the champion | 1 |

**The chapter's looks unlock by emblem count:**

| Emblems | Unlocks |
| --- | --- |
| 2 | the chapter's table felt |
| 4 | the chapter's card back |
| 6, the champion beaten with every stage done | the champion's card faces |

- **The duel still clears the chapter** and opens the next, whatever the emblem count. The champion's badge stays with the duel. Missed shots can be played later for their emblems, so the full set is never lost.
- **On screen:**
  - The tavern's four stage pips become six emblem slots that fill in gold.
  - Each hall door shows the emblem it gives.
  - Earning one flies a small emblem to the chapter header with a chime.
  - Locked looks in the Collection read "4 ♦ emblems in Chapter 2" with progress, e.g. "3 / 4".
  - The chapter-cleared screen turns over only the prizes this clear unlocked.
- **Data:**
  - `Campaign` saves the steps won per chapter, which it already does; shots are each saved as solved.
  - `Cosmetic` asks for an emblem count per kind (felt, back, faces) instead of "chapter cleared".
  - If the saved format changes, older campaign progress resets: saved data has no backward compatibility.

**To decide:**
- the name: *emblems* (the code's word), *seals*, *marks* or *pips*;
- the thresholds (2, 4, 6 above);
- whether a shot gives its emblem only on a first-try solve. I'd say no: emblems mark the stage, not perfection.

## 4. Build order

1. **Emblems:** saved per chapter, cosmetics unlocked by count, the map's emblem slots, the hall doors, the Collection's progress text. This stands alone and can ship first.
2. **The shot engine:** chapter rules with the twist, named seats with the champion's Style, starting positions, the three new goals, and the solver test for them.
3. **The twelve shots** (section 2), with their briefings and takeaways, and the duel briefing's recap.
4. **Screenshots:** a shot per new goal joins the screenshot run.

## 5. More for each chapter: ideas to keep iterating

These are to discuss, not decided. Anything that brushes against the "Ruled out" list in `docs/CAMPAIGN.md` is flagged ⚑.

### Chapter 1: Nathaniel's tavern (Classic, momentum)
- **The streak in the tankard:** your placard's tankard fills as you make bids running. At x2 it foams over and the room cheers. A pure presentation of momentum.
- **Last orders:** the final hand of a chapter 1 game is announced as "Last orders!", and a made bid on it earns an extra emblem-shaped sparkle on the score card. Drama, no new rule.
- **The regulars react:** the three rivals' placards shift (lean in, slump) when they're set or make a big bid. A crowd without dialogue.

### Chapter 2: the high-stakes room (High Stakes, winner picks trump)
- **Chips for points:** scores shown as chip stacks that slide across the felt when a bid is made or set. Big bids push tall stacks.
- **The trump call:** picking the trump becomes a moment: the four suits fan out like chips and you slide one forward.
- **The pot** ⚑ (close to "wagers"): points lost to a set bid go into a pot, and the next made bid of 3 or more takes it. It's contained in one game, so it can't be farmed, but it changes the scoring.

### Chapter 3: Mortimer's midnight table (Poker Face, hands won)
- **Candles for hands:** one candle per hand of the game; a candle is snuffed as each hand ends, so the room darkens towards the end. Sudden death plays by a single candle.
- **The reveal:** blind bids turn over together with a drumroll riffle, and every placard flips at once. A beat that sells the mode.
- **His void, shown:** when Mortimer trumps a suit he's out of, a small skull settles on his placard for that suit. It shows only what the play already revealed, never his cards.

### Chapter 4: Wilfred's counting house (Marathon, the widow)
- **The summit:** at the 13-card hand a short pause shows the standings "at the top of the mountain" before the long way down. The game's halfway mark.
- **The ledger:** the score card is drawn as Wilfred's ledger, made bids in gold leaf and misses struck through in red ink.
- **The widow's purse:** the two set-aside cards rest in a velvet purse that opens when the top bidder may swap.

### Across chapters
- **Champion entrances:** each duel opens with something of the champion's:
  - Nathaniel slams his tankard;
  - Phillip stacks his chips;
  - Mortimer snuffs a candle;
  - Wilfred closes his ledger.
- **The emblem tray:** a carved tray in the Hall of Fame holding every emblem earned (24 in all). It's the at-a-glance measure of the whole campaign.
- **Gauntlet** (already in "Later"): duels against every champion in a row. Your best run could earn a fifth, gold emblem.
- **Champion's challenge** ⚑ (close to "side prizes"): each final table names one optional feat, e.g. "set Phillip twice". It earns nothing but a mark on the hall door, for those who like a challenge.
