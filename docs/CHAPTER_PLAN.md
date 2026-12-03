# Chapter plan: seals, teaching trick shots, broken trumps, the halfway bell

Ready for implementation, 2026-12-03. Four features, each shipped as its own dev build, in the order of section 6. Everything here is decided; ideas that weren't approved have been dropped.

## 1. Seals: the chapter's suit, earned stage by stage

### Rules

- **Six seals per chapter**, stamped with the chapter's suit (♠ I, ♦ II, ♥ III, ♣ IV):

  | Step | Seals |
  | --- | --- |
  | Win the table | 1 |
  | Each trick shot solved, whenever it's solved | 3 (one each) |
  | Win the final table | 1 |
  | Beat the champion | 1 |

- **The chapter's looks unlock by count:**

  | Seals | Unlocks |
  | --- | --- |
  | 2 | the chapter's table felt |
  | 4 | the chapter's card back |
  | 6 | the champion's card faces |

- **The duel still clears the chapter** and opens the next one, whatever the seal count. The champion's badge stays with the duel. Missed shots can be played later for their seals.

### Data

- **No new saved data.** A chapter's seals are counted from what `Campaign` already saves: `won(c, TABLE)`, `won(c, FINAL)` and `won(c, DUEL)`, plus `solved(id)` for the chapter's three shots. This lives in one method, `Campaign.seals(Chapter)`.
- **`Cosmetic`** keeps a single unlock per chapter, but asks per kind: `owned(Kind, Campaign)`, where `Kind` is FELT, BACK or FACES and each has its seal count. The classic look is always owned.
- **Every place that equips looks** asks per kind:
  - the Hall of Fame's Collection;
  - the chapter-cleared screen;
  - the duel, which wears its champion's look regardless of ownership.

### On screen

- **The map:** the tavern's four stage pips become six seal slots, filling in gold.
- **The chapter hall:** each door shows the seals it gives: one for the table, final table and duel; three small slots for the shots.
- **Earning a seal:** on returning to the chapter after a won stage, the new seal stamps into its slot with a sparkle burst and the latch sound. If it crossed a threshold, the newly unlocked look turns over as a prize, as on the chapter-cleared screen today.
- **The Collection:** a locked look reads, e.g., "4 ♦ seals in Chapter 2", with the chapter's current count: "3 / 4".
- **The chapter-cleared screen** turns over only what this clear unlocked, plus the champion's badge.

### Tests

- `Campaign.seals` counts each step once.
- `Cosmetic` ownership follows the thresholds, kind by kind.
- The classic look is owned with no progress.

## 2. Trick shots that teach the chapter, through its champion

### Rules

1. **The chapter's real rules.** A shot plays under the chapter's house rules plus its twist, as the final table does (`Chapter.finalRules()` or equivalent), not under the mode alone.
2. **Named seats.** The champion sits in his seat, named, and plays his `Style`. The other seats are the chapter's rivals, named, playing theirs. The rule that bots reply the same way to the same moves stays, so a shot always plays out the same.
3. **One lesson per shot.**
   - A one-page briefing before a shot's first play names the lesson.
   - A solved shot ends on a one-line takeaway.
   - The duel's briefing recaps the chapter's three takeaways.
4. **Goals:** the existing Make it, Block and Choose the bid, plus:
   - **Name the trump:** choose the trump suit, then make your bid. For chapter 2's twist.
   - **Mend the hand:** swap one card with one of the widow's two, then make your bid. For chapter 4's twist.
   - **Sudden death:** a one-card tie-break; make your bid. For chapter 3's twist.
5. **Starting positions.** A shot can open mid-game:
   - a momentum streak running, for you or for the champion;
   - last hand's top bidder named, for picking trump or using the widow;
   - a tie, for sudden death.

### Data and engine

- **`TrickShot` gains:**
  - the rules (the chapter's, with its twist);
  - the champion's seat;
  - an optional starting position: streaks, last hand's top bidder, or the tie;
  - the widow's two cards;
  - the briefing line;
  - the takeaway line.
- **`Match` gains** a way to deal a shot's starting position: a hand with streaks already set, the top bidder already known, or sudden death already reached.
- **The solver** (`TrickShotsTest`) tries every choice the new goals offer: four trump suits, every hand card against both widow cards, both sudden-death bids. It asserts that at least one line wins, and that the obvious wrong choice loses.

### The twelve shots

Hands are written to fit each line below. The solver test proves each one.

**Chapter 1, Classic, momentum: Nathaniel, the trump counter**

| Shot | Goal | Lesson and takeaway | Setup |
| --- | --- | --- | --- |
| Count his trumps | Choose the bid | Bids show what's in other hands. *"A trump counter's bid is his trump count."* | Nathaniel bids 2: two trumps or aces. With that known, exactly one bid of yours can be made. |
| Keep the streak | Make it | Protect a live streak with the safe play. *"On a streak, the safe play is the right one."* | You've made two bids running, so this one scores double. The greedy play loses the streak; ducking keeps it. |
| Draw his trumps | Block | Lead trumps to empty a trump counter's hand. *"Lead trumps to take his counted tricks away."* | He's on a streak and counted on a low trump. Lead trumps early and his counted trick never comes. |

**Chapter 2, High Stakes, winner picks trump: Phillip, the greedy**

| Shot | Goal | Lesson and takeaway | Setup |
| --- | --- | --- | --- |
| Name the trump | Name the trump | Pick the suit that turns your long suit into tricks. *"Pick the trump that makes your long suit win."* | You made last hand's top bid. One suit makes your bid of 3; the obvious one hands Phillip his. |
| Greed's price | Block | An overbidder can be starved. *"Duck under a greedy bid and let it starve."* | He bid one more than his hand holds. Duck under his marginal card so it never wins. |
| The big call | Choose the bid | Under big bids, a confident bid is worth far more than a safe one. *"With big bids, bid what you can make, not what's safe."* | The safe bid is 1; the biggest you can make is 3, and it's worth far more. |

**Chapter 3, Poker Face, trumps must be broken, hands won: Mortimer, the void maker**

| Shot | Goal | Lesson and takeaway | Setup |
| --- | --- | --- | --- |
| Behind the curtain | Choose the bid | With blind bids, bid on your own hand alone. *"Blind, bid only what your own cards promise."* | Every bid is hidden until all are in; yours must work whatever the others bid. The dealer still can't make the bids add up. |
| Break the trumps | Block | Make him trump in, then draw his trumps with yours. *"Trumps can't be led until someone trumps in. Make him."* | You hold the trump ace and king but may not lead them. Lead your singleton so Mortimer must trump in; then your ace and king pull his last trumps. |
| Sudden death | Sudden death | With one card, bid exactly what it's worth. *"One card: bid what it's worth, nothing more."* | A tie for first, so one card each. Only a made bid scores. |

**Chapter 4, Marathon, the widow: Wilfred, the thinker**

| Shot | Goal | Lesson and takeaway | Setup |
| --- | --- | --- | --- |
| The widow's gift | Mend the hand | A swap with the widow can make a missed bid. *"The widow mends the one card that sinks you."* | You made last hand's top bid. One of the widow's two cards turns a bid of 2 you'd miss into one you'd make. |
| The long count | Make it | In long hands, count the trumps that are gone. *"Count trumps out before you lead your winner."* | A 7-card hand. Wilfred keeps his trumps back; count them out before you lead your last winner. |
| The hook | Block | As dealer, the hook is a weapon. *"Bid last to leave someone else set."* | You bid last and can't make the bids add up; choose the bid that leaves Wilfred to be set. |

## 3. Trump must be broken

### Rules

- A trump may not be **led** until a trump has been played on an earlier trick of the same hand, by someone who couldn't follow suit and trumped in.
- **Exception:** a player holding nothing but trumps may lead one.
- **Following suit is unchanged.** When trumps are led after the break, players follow them as usual.
- It's a new `RuleSet` field, `brokenTrumps`. Its code is `broken` (e.g. `UP/8/blind/broken`), so it joins the arena's `variants`.

### Where it's played

1. **Custom game:** a "Trumps must be broken" toggle on the Rules page, open from the start. The text: "No trump may be led until one has been played on another suit."
2. **Chapter 3:** Mortimer's house rules gain it, for his table, his final table and his duel. The chapter's house-rules briefing page and the duel briefing list it.
3. **Chapter 3's second trick shot**, "Break the trumps" (section 2).

### Engine

- `Match` tracks whether trumps are broken this hand. It becomes true when a trump is played to a trick led in another suit, and resets with each deal.
- `RuleSet.legalPlays` takes that flag and leaves trumps out of a lead until it's true, unless the hand holds only trumps.
- **Saving:** a saved game in progress records the flag, in its format's place. A game saved before the rule existed is unreadable and set aside, as usual.
- **Bots:** they choose from legal moves, so their play follows the rule as it is. HardBot's playouts must apply the rule in their simulated tricks. The arena compares win rates under `broken` with and without it, and each level stays in its band. Easy is not made harder.

### On screen

- While trumps aren't broken and it's your lead, your trumps are greyed like any unplayable card.
- The first time you tap one, a tip appears: *"Trumps aren't broken yet: lead another suit."*
- **The break:** when the first trump is played on another suit, the trump card in the corner cracks:
  - a hairline flash runs across it;
  - a few glass-like shards drop away;
  - a crisp crack sound plays.

  It's named as a `Tween`. The cracked look stays until the next deal.
- The practice round doesn't use the rule.

### Tests

- Leads are refused before the break, except from an all-trump hand.
- A trump played on another suit breaks trumps; leading a trump after the break is allowed.
- The flag resets each deal.
- The rule code reads back what it writes, and the saved game keeps the flag.
- The arena's `variants` include `broken`.

## 4. The halfway bell (games that go up and down)

### What happens

In any game whose hands go up and back down (the Marathon, chapter 4, and any custom game with that progression), the game pauses after the largest hand, before the first smaller one. The break lasts about six seconds, and a tap skips it:

1. **The bell:** a brass bell rings over the table, the lamp brightens, and the room's murmur rises.
2. **The slate:** the innkeeper's chalk slate drops in over the felt, and the standings are chalked up one name at a time, the scores counting up as the chalk scratches. The leader's name gets a chalk crown; whoever's last gets a chalk tankard.
3. **A fresh deck:** the old deck is swept off the table and a new one is broken from its paper wrapper, fanned and squared.
4. **Back to the table:** the slate lifts away and the next hand is dealt.

### Engine

- **A new `TableState`, `HALFWAY`,** entered between the results of the largest hand and the next deal when `rules().order` goes up and down. Its timing lives in `update` as named `Tween`s.
- **The slate** is a new overlay part reading the scores from the `Match`. The scores count up as the score card's do.
- **The bell sound** comes from `tools/make_sounds.py`. The chalk scratch and paper tear reuse existing sounds where they fit.
- **No rules change,** so the bots and the arena are untouched.
- **The screenshot run** gains a `halfway` stop.

## 5. Docs

- `docs/CAMPAIGN.md` stays the campaign's overview. Each feature, as it ships, updates its sections:
  - seals: section 7, Unlockables;
  - trick shots: section 4;
  - broken trumps: chapter 3's house rules.
- `ARCHITECTURE.md` gets the new classes and states as they land.
- This plan is the working spec. When all four builds are out, it can be folded into `CAMPAIGN.md` and deleted.

## 6. Build order

Each step is one dev build, verified (tests, the arena where bots or rules move, screenshots reviewed) before the next.

1. **Seals.**
   - `Campaign.seals`, cosmetic unlocks by kind and count;
   - the map's seal slots, the hall doors, the seal-stamping moment, the Collection's progress text, the chapter-cleared screen's prizes.
   - Done when: a fresh campaign unlocks chapter 1's felt after the table and one shot, its back at four seals, its faces at six; the tests pass.
2. **Trump must be broken.**
   - the `brokenTrumps` rule, its code and toggle, `Match` and the legal moves, the saved flag;
   - HardBot's playouts, the arena (`variants` with `broken`, each level in band);
   - greyed trumps, the tip, the crack;
   - chapter 3's house rules and briefings.
   - Done when: the rule tests pass, the arena holds every level in its band, and the screenshots show greyed trumps and the crack.
3. **The halfway bell.**
   - `TableState.HALFWAY`, the slate, the bell, the fresh deck, the screenshot stop.
   - Done when: a Marathon pauses once, after its 13-card hand, and a tap skips it.
4. **Teaching trick shots.**
   - `TrickShot`'s rules, seats, starting positions, widow cards and lines; the three new goals in `TrickShotScreen` and `TrickShotPlay`;
   - the solver test for them;
   - the twelve shots of section 2 with briefings and takeaways, and the duel briefing's recap.
   - Done when: all twelve shots pass the solver test, each plays with its champion named and his Style, and each new goal has a screenshot.
