package ohheck.campaign;

import java.util.List;

/*
 * A door in a chapter's hall and the games behind it. The trick shot door leads to a picker instead of a game; in
 * chapter 1 the final table's door is one sitting of two games.
 */
public enum Door {
	TABLE("Table", Stage.TABLE), SHOTS("Trick shots"), FINAL("Final table", Stage.FINAL), DUEL("Showdown", Stage.DUEL),
	FIRST("Table 1", Stage.TABLE), SECOND("Table 2", Stage.SECOND), SITTING("Final table", Stage.FINAL, Stage.TRIO);

	public final String title;
	public final List<Stage> stages;

	Door(String title, Stage... stages) {
		this.title = title;
		this.stages = List.of(stages);
	}

	public Stage first() {
		return stages.isEmpty() ? null : stages.get(0);
	}

	public Stage last() {
		return stages.isEmpty() ? null : stages.get(stages.size() - 1);
	}
}
