package ohheck.campaign;

import java.util.List;

/*
 * A door in a chapter's hall and the games behind it, in the hall's order. The final table's door is one sitting,
 * which may go on as a three-handed game, and the parley's has no table of the usual game behind it but a Parley.
 */
public enum Door {
	FIRST("Table 1", Stage.TABLE), SECOND("Table 2", Stage.SECOND), PARLEY("Parley"), SITTING("Final table", Stage.FINAL, Stage.TRIO),
	DUEL("Showdown", Stage.DUEL);

	public static final List<Door> IN_ORDER = List.of(values());

	public final String title;
	public final List<Stage> stages;

	Door(String title, Stage... stages) {
		this.title = title;
		this.stages = List.of(stages);
	}

	public Stage first() {
		return stages.get(0);
	}

	public static Door of(Stage stage) {
		for (Door d : values()) {
			if (d.stages.contains(stage)) {
				return d;
			}
		}
		throw new IllegalArgumentException("No door leads to " + stage);
	}
}
