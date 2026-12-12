package ohheck.table;

/*
 * The pause menu's choices. New game is offered only in a custom game, and asks before it throws the game away; a
 * trick shot offers a restart and the way back to the chapter's shots, an Open Hand the way back to its hall.
 */
enum MenuItem {
	RESUME("Resume"),
	RESTART("Restart") {
		@Override
		boolean shownAt(TableScene s) {
			return s.cast().trickShot();
		}

		@Override
		void choose(TableActions act) {
			act.retryShot();
		}
	},
	OPTIONS("Options") {
		@Override
		boolean closesMenu() {
			return false;
		}

		@Override
		void choose(TableActions act) {
			act.showOptions();
		}
	},
	NEW_GAME("New game") {
		@Override
		boolean shownAt(TableScene s) {
			return s.cast().custom();
		}

		@Override
		boolean asksFirst() {
			return true;
		}

		@Override
		void choose(TableActions act) {
			act.newGame();
		}
	},
	TRICK_SHOTS("Trick shots") {
		@Override
		boolean shownAt(TableScene s) {
			return s.cast().trickShot() && !s.shot().shot.openHand();
		}

		@Override
		void choose(TableActions act) {
			act.backToShots();
		}
	},
	CHAPTER("Chapter") {
		@Override
		boolean shownAt(TableScene s) {
			return s.cast().trickShot() && s.shot().shot.openHand();
		}

		@Override
		void choose(TableActions act) {
			act.backToShots();
		}
	},
	MAIN_MENU("Main menu") {
		@Override
		void choose(TableActions act) {
			act.showTitle();
		}
	};

	static final MenuItem[] ALL = values();

	final String label;

	MenuItem(String label) {
		this.label = label;
	}

	boolean closesMenu() {
		return true;
	}

	boolean shownAt(TableScene s) {
		return true;
	}

	boolean asksFirst() {
		return false;
	}

	void choose(TableActions act) {
	}
}
