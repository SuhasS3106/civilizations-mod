package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.growth.Need;
import io.github.suhass3106.civilizations.sim.rail.BridgeOffer;
import java.util.Map;

public sealed interface KingOrder {
	record SetTax(int villageId, double rate) implements KingOrder {
	}

	record SetTargets(int villageId, Map<Job, Integer> targets) implements KingOrder {
	}

	record PlantFlag(int sourceVillageId, Pos pos, VillageKind kind) implements KingOrder {
		PlantFlag(int sourceVillageId, Pos pos) {
			this(sourceVillageId, pos, VillageKind.SETTLEMENT);
		}
	}

	record AskFor(int villageId, Need need, String building) implements KingOrder {
		AskFor(int villageId, Need need) {
			this(villageId, need, "");
		}
	}

	record BuyMetal(int villageId, int amount) implements KingOrder {
	}

	record BuyGood(int villageId, String good, long amount, long unitPrice) implements KingOrder {
	}

	record Research(String topicId) implements KingOrder {
	}

	record Survey(int from, int to) implements KingOrder {
	}

	record BuildLine(int edgeId, int tracks, BridgeOffer bridge) implements KingOrder {
	}

	record BuyTrain(int edgeId, int villageId) implements KingOrder {
	}

	record SurveyTracks(int edgeId) implements KingOrder {
	}

	record Propose(int from, int to) implements KingOrder {
	}

	sealed interface Reply extends KingOrder {
	}

	record Accept() implements Reply {
	}

	record Refuse() implements Reply {
	}

	record Counter(int percent) implements Reply {
	}

	record CrossingFee(long coins) implements Reply {
	}

	record Passage(int warId, boolean allowed) implements KingOrder {
	}

	record SoldierVote(boolean agrees) implements KingOrder {
	}
}
