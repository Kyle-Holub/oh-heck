package ohheck.table;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.players.Seating;
import ohheck.rules.Match;

/*
 * The table's moments: how each behaves on entry, over time and on a skip, what it shows
 * over the table and what a tap does.
 */
enum TableState {
	VERSUS {
		@Override
		void update(TableFlow f, float dt) {
			if (f.stateTime() >= VersusBanner.LENGTH) {
				f.enter(PICK_DEALER);
			}
		}

		@Override
		boolean skip(TableFlow f) {
			f.enter(PICK_DEALER);
			return true;
		}

		@Override
		void drawOverlay(TableScene s, TableOverlays o) {
			o.versus.draw(s.stateTime());
		}

		@Override
		String tag(TableScene s, int hand) {
			return "versus";
		}
	},
	PICK_DEALER {
		@Override
		void update(TableFlow f, float dt) {
			if (f.stateTime() >= f.pick().length()) {
				f.startHand();
			}
		}

		@Override
		boolean skip(TableFlow f) {
			f.startHand();
			return true;
		}

		@Override
		void drawOverlay(TableScene s, TableOverlays o) {
			o.drawDealerPick(s.stateTime());
		}

		@Override
		String tag(TableScene s, int hand) {
			return "picking";
		}
	},
	SHUFFLE {
		@Override
		void update(TableFlow f, float dt) {
			f.dealing(dt);
		}

		@Override
		boolean skip(TableFlow f) {
			f.enter(TURN);
			return true;
		}

		@Override
		String tag(TableScene s, int hand) {
			return "shuffle:" + hand;
		}
	},
	DEAL {
		@Override
		void update(TableFlow f, float dt) {
			f.dealing(dt);
		}

		@Override
		boolean skip(TableFlow f) {
			f.enter(TURN);
			return true;
		}

		@Override
		String tag(TableScene s, int hand) {
			return "deal:" + hand;
		}
	},
	TURN {
		@Override
		void update(TableFlow f, float dt) {
			f.computerTurn();
		}

		@Override
		boolean skip(TableFlow f) {
			return f.hurryChoice();
		}

		@Override
		void drawOverlay(TableScene s, TableOverlays o) {
			if (s.flow().yourTurnToBid() && s.flow().handSorted()) {
				o.drawBidPanel();
			} else if (s.flow().yourTurnToPick()) {
				o.trump.draw();
			} else if (s.flow().yourTurnToSwap()) {
				o.widow.draw();
			} else if (s.flow().yourTurnToChoose() || s.flow().yourChoiceShown() != null) {
				o.choice.draw();
			}
		}

		@Override
		void tap(TableInput in, float x, float y) {
			in.tapTurn(x, y);
		}

		@Override
		boolean animating(TableScene s) {
			return s.flow().trumpTime() < TableFlow.TRUMP_FLIP_TIME + TrumpSpot.PUFF_LEN;
		}

		@Override
		String tag(TableScene s, int hand) {
			Match m = s.match();
			boolean yours = m.currentSeat() == Seating.YOU;
			if (m.pickingTrump()) {
				return (yours ? "pick:" : "picking-trump:") + hand;
			}
			if (m.swapping()) {
				return (yours ? "widow:" : "swapping:") + hand;
			}
			if (s.flow().yourChoiceShown() != null) {
				return "chose:" + hand;
			}
			if (m.choosing()) {
				return (yours ? "choose:" : "choosing:") + hand;
			}
			if (m.phase() == Match.Phase.BIDDING) {
				return (yours ? "bid:" : "bidding:") + hand;
			}
			if (!yours) {
				return "playing:" + hand;
			}
			return (s.input().dragging() ? "drag:" : "play:") + hand + ":" + m.currentTrick().size();
		}
	},
	TRICK {
		@Override
		void update(TableFlow f, float dt) {
			Match m = f.match();
			if (f.stateTime() >= TrickView.showLength(m.lastTrickWinner() == Seating.YOU)) {
				f.enter(m.phase() == Match.Phase.HAND_OVER ? HAND_END : TURN);
			}
		}

		@Override
		String tag(TableScene s, int hand) {
			float t = s.stateTime();
			if (t >= TrickView.TRICK_PAUSE) {
				return "trickwon:" + hand;
			}
			return (t > TrickView.TRICK_PAUSE - TrickView.COLLECT_TIME ? "collect:" : "trick:") + hand;
		}
	},
	HAND_END {
		@Override
		void entered(TableFlow f) {
			f.tellHandEnded();
		}

		@Override
		void update(TableFlow f, float dt) {
			if (f.stateTime() >= TableFlow.HAND_END_SHOW) {
				f.leaveHand();
			}
		}

		@Override
		boolean skip(TableFlow f) {
			f.leaveHand();
			return true;
		}

		@Override
		void drawOverlay(TableScene s, TableOverlays o) {
			o.results.drawEnd(s.stateTime());
		}

		@Override
		String tag(TableScene s, int hand) {
			return "handend:" + hand;
		}
	},
	RESULTS {
		@Override
		void drawOverlay(TableScene s, TableOverlays o) {
			o.results.drawScores(s.stateTime());
			o.results.drawLabels(LABELS_DROP.progress(s.stateTime()));
			o.review.draw();
		}

		@Override
		void tap(TableInput in, float x, float y) {
			in.tapResults(x, y);
		}

		@Override
		boolean animating(TableScene s) {
			return !LeaderCrown.FLY.done(s.stateTime());
		}

		@Override
		String tag(TableScene s, int hand) {
			if (s.reviewing() == OverlayTargets.REVIEW_CLOSED) {
				return "handover:" + hand;
			}
			return "tricks:" + hand + reviewedTrick(s);
		}
	},
	SHOT_OVER {
		@Override
		void drawOverlay(TableScene s, TableOverlays o) {
			o.shot.draw(s.stateTime());
			o.review.draw();
		}

		@Override
		void tap(TableInput in, float x, float y) {
			in.tapShotOver(x, y);
		}

		@Override
		boolean animating(TableScene s) {
			return s.stateTime() < ShotPanel.SETTLE;
		}

		@Override
		String tag(TableScene s, int hand) {
			if (s.reviewing() == OverlayTargets.REVIEW_CLOSED) {
				return "over";
			}
			return "tricks" + reviewedTrick(s);
		}
	},
	HALFWAY {
		@Override
		void update(TableFlow f, float dt) {
			if (f.stateTime() >= HalfwaySlate.LENGTH) {
				f.nextHand();
			}
		}

		@Override
		boolean skip(TableFlow f) {
			return f.nextHand();
		}

		@Override
		void drawOverlay(TableScene s, TableOverlays o) {
			o.drawHalfway(s.stateTime());
		}

		@Override
		String tag(TableScene s, int hand) {
			return "halfway";
		}
	},
	GAME_OVER {
		@Override
		void entered(TableFlow f) {
			f.tellGameEnded();
		}

		@Override
		void drawOverlay(TableScene s, TableOverlays o) {
			if (s.resultsShown()) {
				o.ending.drawGameOver(s.newBest(), s.sinceResults());
			}
		}

		@Override
		void tap(TableInput in, float x, float y) {
			in.tapGameOver(x, y);
		}

		@Override
		boolean animating(TableScene s) {
			return !s.resultsShown() || s.sinceResults() < Math.max(NewBest.LENGTH, BadgeDrop.length(s.newBadges().size()));
		}

		@Override
		String tag(TableScene s, int hand) {
			return s.resultsShown() ? "gameover" : "tossing";
		}
	};


	void entered(TableFlow f) {
	}

	void update(TableFlow f, float dt) {
	}

	boolean skip(TableFlow f) {
		return false;
	}

	boolean beforeCardsDealt() {
		return this == VERSUS || this == PICK_DEALER || this == SHUFFLE || this == DEAL;
	}

	boolean hidesTrump() {
		return this == VERSUS || this == PICK_DEALER || this == SHUFFLE || this == HALFWAY;
	}

	boolean showsHandResult() {
		return this == HAND_END || this == RESULTS || this == SHOT_OVER;
	}


	static final float LABEL_DROP = 0.6f;
	private static final Tween LABELS_DROP = Tween.over(LABEL_DROP, Ease.LINEAR);


	private static String reviewedTrick(TableScene s) {
		int review = s.reviewing();
		return review >= 0 ? ":" + (review + 1) : "";
	}

	static String describe(TableScene s) {
		int hand = s.match().handIndex() + 1;
		return s.input().menuOpen() ? "menu:" + hand : s.state().tag(s, hand);
	}


	void drawOverlay(TableScene s, TableOverlays o) {
	}

	void tap(TableInput in, float x, float y) {
		in.skip();
	}

	boolean animating(TableScene s) {
		return true;
	}

	abstract String tag(TableScene s, int hand);
}
