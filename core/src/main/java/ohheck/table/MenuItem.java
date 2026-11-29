package ohheck.table;

/* The pause menu's choices. New game is offered only in a custom game, and asks before it throws the game away. */
enum MenuItem {
	RESUME("Resume"),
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
			return !s.cast().campaign() && !s.cast().practice();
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
