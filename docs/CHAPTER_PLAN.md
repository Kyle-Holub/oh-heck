# Trick shots that teach, and seals that pay

Draft, 2026-12-03. Three changes to the campaign:
- trick shots that teach the chapter's twist through its champion (sections 1 and 2);
- suit seals earned stage by stage, which unlock the chapter's looks (section 3).

Section 5 proposes new game mechanics.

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

## 3. Seals: the chapter's suit, earned stage by stage

Each chapter's suit (♠ I, ♦ II, ♥ III, ♣ IV) is already its emblem, on the tavern medallion, the chapter card and the hall. A chapter has **six seals** stamped with it to earn, one per step:

| Step | Seals |
| --- | --- |
| Win the table | 1 |
| Each trick shot solved | 3 (one each) |
| Win the final table | 1 |
| Beat the champion | 1 |

**The chapter's looks unlock by seal count:**

| Seals | Unlocks |
| --- | --- |
| 2 | the chapter's table felt |
| 4 | the chapter's card back |
| 6, the champion beaten with every stage done | the champion's card faces |

- **The duel still clears the chapter** and opens the next, whatever the seal count. The champion's badge stays with the duel. Missed shots can be played later for their seals, so the full set is never lost.
- **On screen:**
  - The tavern's four stage pips become six seal slots that fill in gold.
  - Each hall door shows the seal it gives.
  - Earning one flies a small seal to the chapter header with a chime.
  - Locked looks in the Collection read "4 ♦ seals in Chapter 2" with progress, e.g. "3 / 4".
  - The chapter-cleared screen turns over only the prizes this clear unlocked.
- **Data:**
  - `Campaign` saves the steps won per chapter, which it already does; shots are each saved as solved.
  - `Cosmetic` asks for an seal count per kind (felt, back, faces) instead of "chapter cleared".
  - If the saved format changes, older campaign progress resets: saved data has no backward compatibility.

**Decided:** they're called *seals*, and the thresholds are 2, 4 and 6. A shot gives its seal whenever it's solved, not only on the first try: seals mark the stage, not perfection.

## 4. Build order

1. **Seals:** saved per chapter, cosmetics unlocked by count, the map's seal slots, the hall doors, the Collection's progress text. This stands alone and can ship first.
2. **The shot engine:** chapter rules with the twist, named seats with the champion's Style, starting positions, the three new goals, and the solver test for them.
3. **The twelve shots** (section 2), with their briefings and takeaways, and the duel briefing's recap.
4. **Screenshots:** a shot per new goal joins the screenshot run.

## 5. Game mechanics to try

These are new rules, not looks. Each adds a real decision or a swing to the game. They're built like the existing twists: a `RuleSet` field the engine scores, the bots learn and the arena measures, and a toggle on the custom game's Rules page. Each can then become a chapter's twist, a final table's spice, or just a custom rule.

Anything close to the "ruled out" list in `docs/CAMPAIGN.md` is flagged ⚑ with the reason.

### 5.1 Doubling: "I say you'll miss"

**How it plays:** once all the bids are in, each player in turn may **double** one other player's bid: a bet that they'll miss it. Each bid can be doubled only once. Then the hand is played:
- If the doubled player **misses**, the doubler takes points equal to what the miss cost them.
- If the doubled player **makes it**, their score for the hand is doubled, and the doubler loses that bonus.

**Example:** Phillip bids 3, which is a lot on a 4-card hand. You hold the trump ace and king, so you double him. If you set him, his loss is your gain. If he makes it anyway, his 3 is worth twice as much.

**Why it's fun:** bidding stops being only about your own hand. You read theirs, and every player's bid becomes a target. It also gives a losing player a way to catch up by attacking, and it makes the Block skill the trick shots teach pay off at the table.

**What it takes:**
- a `doubling` rule;
- a doubling step after the bids, with a "Double…" button and the player's placard to tap;
- in the bots, an estimate of how likely another player is to miss their bid. HardBot's playouts already give it.

**Fits:** chapter 2, High Stakes. Doubling is the high-roller's move, and Phillip's greed makes him the perfect target.

**Risk:** a double "can be farmed" ⚑ only across games; within one game it's a real bet with a real cost, so it isn't the kind of wager that was ruled out.

### 5.2 Bounty on the champion

**How it plays:** at a final table, the champion carries a bounty. Every hand where you make your own bid and the champion misses his, you score a bounty bonus, e.g. 5 points. Setting him while missing your own bid earns nothing.

**Example:** Mortimer bids 2. You bid 1 and make it, and your last trump ruffs his winner, so he takes 1. Mortimer is set and you collect the bounty.

**Why it's fun:** the final table becomes about the champion, not just about out-scoring three people. It rehearses the duel, and it gives the shots' Block lessons a real payoff. Every hand asks: do I play safe for my bid, or risk it to set him?

**What it takes:**
- a `bounty` rule naming the champion's seat;
- the score card showing the bounty;
- for the bots: none needed. Only you collect, and the champion's bot already plays to make its own bid.

**Fits:** every final table, the same rule in all four chapters, as the final table's signature.

**Risk:** close to "side prizes" ⚑, but this is scored in the game itself and can't be collected outside it.

### 5.3 Last orders: the final hand counts double

**How it plays:** the last hand of the game scores double, made or set. It's announced before it's dealt.

**Example:** you trail Wilfred by 18 going into the last hand. A made bid of 2 is normally worth 14, but this hand it's 28. A comeback is on, and so is a collapse.

**Why it's fun:** games are often decided several hands before the end, and this keeps the last hand alive for every player. It's simple to learn and needs no new decision, only higher stakes.

**What it takes:**
- a `lastOrders` rule, scored in `Match`;
- a banner before the hand;
- for the bots: none beyond what they already do. HardBot's playouts already score the hand under the rules.

**Fits:** chapter 1, a gentle first twist on top of momentum. Or Marathon, where a long game deserves a big finish.

### 5.4 Trump must be broken

**How it plays:** no one may lead a trump until a trump has been played on an earlier trick, i.e. someone couldn't follow suit and trumped in. The only exception: you may lead one if you hold nothing but trumps.

**Example:** you hold the trump ace and king and want to lead them to pull the others' trumps. You can't yet. First someone must run out of a suit and trump it, or you must make them do it.

**Why it's fun:** it adds a real puzzle to every hand, about when trumps come out and who can force them, and it makes a long side suit more powerful. Spades players know it, and it suits trick-taking well.

**What it takes:**
- a `brokenTrumps` rule in `Match`'s legal moves;
- in the bots, only the legal moves change. Bidding loses a little accuracy, so the arena checks the win rates.

**Fits:** chapter 3, with Mortimer, whose whole game is trumping a suit he's out of. It's also a strong custom rule.

### 5.5 One-card pass

**How it plays:** after the deal and before bidding, everyone passes one card face down to the player on their left. The direction alternates each hand.

**Example:** you hold three hearts and a lone 9 of clubs. You pass the 9, and you're void in clubs before the hand starts, so you can trump the first club led. But you've just told your left neighbour where a club is.

**Why it's fun:** it adds a decision before bidding: shape your hand by making a void or keeping a guarded ace. Your bid also depends on what you'll receive, which you don't know when you choose your pass.

**What it takes:**
- a `pass` rule;
- a pass step with a card to tap, and the received card highlighted;
- for the bots: a heuristic, e.g. pass the lowest card of the shortest suit, or keep the trump ace. It's simple to write, and the arena tests it.

**Fits:** chapter 4, as a Marathon spice. Long hands make shaping worthwhile.

**Risk:** close to "a drafted deal" ⚑, but it's one card, and you only learn the card you're given, never anyone's hand.

### 5.6 Topsy-turvy hand

**How it plays:** once per game, at a hand announced in advance (e.g. the hand in the middle), the card order flips: 2 is high and ace is low, in every suit, trumps included.

**Example:** you're dealt the 2, 3 and 4 of trumps, normally worthless. This hand they're the three best cards in the deck. Bid 3.

**Why it's fun:** a surprise that tests whether you really read a hand or only recognise aces. It produces stories ("I bid three on deuces!"). It happens once, so it's a treat and doesn't wear thin.

**What it takes:**
- a `topsyTurvy` rule;
- the rank comparison in `Match` reads it;
- a clear banner, and the card art flipped so the low cards get the glint;
- bots evaluate cards by rank, so they need the inversion, and the arena measures it.

**Fits:** chapter 2's table, or a custom game spice. Not in a duel, where luck already counts for a lot.

### 5.7 Change of heart

**How it plays:** once per game, after the first trick of a hand, you may change your bid up or down by one. It costs a flat 3 points, made or not. Each player has one change per game.

**Example:** you bid 1 with a trump king. The ace falls on the first trick, from someone else, so your king is now the top trump and you'll take two. Change to 2 for 3 points rather than lose 10 for missing.

**Why it's fun:** it gives you one rescue per game, and choosing when to use it is a decision in itself. Spend it on the first bad break, or save it for a big hand?

**What it takes:**
- a `changeOfHeart` rule;
- a one-use button on your placard after the first trick;
- for the bots: use it when the playout gives better than even odds the new bid saves points.

**Fits:** chapter 3, Poker Face. Blind bids leave you bidding without information, and this is the counterweight.

**Risk:** close to "press on" ⚑ (raising your bid mid-hand), but this one can only fix a bid, at a cost, and only once.

### 5.8 Last trick bonus

**How it plays:** whoever wins the last trick of each hand scores +2, whatever their bid.

**Example:** you bid 1 and have taken it. You could duck the last trick to stay at exactly 1, or win it for +2 and miss your bid by one. Which is worth more this hand?

**Why it's fun:** it creates a real dilemma on every hand's final trick: protect your bid, or grab the bonus. It also rewards holding a high card to the end.

**What it takes:**
- a `lastTrick` rule;
- a scoring line;
- for the bots: the playouts score it directly; the arena tunes how often they go for it.

**Fits:** chapter 1, Nathaniel's tavern. It's simple and lively, a good first rule beyond momentum.

## 6. What I'd try first

1. **Bounty on the champion** (5.2): it gives every final table its own purpose, needs no new bot work, and pays off the shots' Block lessons.
2. **Doubling** (5.1) as chapter 2's centrepiece: the most interactive mechanic here, and it makes the table feel like a table of people.
3. **Trump must be broken** (5.4) as a custom rule first, to see in the arena how it changes bidding.

Each of these can be built and tried on its own, one dev build at a time, like the twists were.
