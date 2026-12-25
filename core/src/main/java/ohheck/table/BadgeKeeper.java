package ohheck.table;

import java.util.ArrayList;
import java.util.List;

import ohheck.campaign.Badge;
import ohheck.campaign.Feats;
import ohheck.records.Records;
import ohheck.rules.Match;

/* Awards the badges a game earns and saves them with the campaign, keeping the new ones for the game-over panel to show. */
final class BadgeKeeper implements TableFlow.Listener {

	private final Records records;
	private final Feats feats = new Feats();
	private final List<Badge> earned = new ArrayList<Badge>();

	BadgeKeeper(Records records) {
		this.records = records;
	}

	void fresh() {
		feats.startGame();
		earned.clear();
	}

	List<Badge> earned() {
		return earned;
	}

	@Override
	public void handEnded(Match m) {
		feats.handEnded(m);
	}

	@Override
	public void gameEnded(Match m) {
		for (Badge b : feats.gameEnded(m)) {
			if (records.campaign().earn(b)) {
				earned.add(b);
			}
		}
		if (!earned.isEmpty()) {
			records.saveCampaign();
		}
	}
}
