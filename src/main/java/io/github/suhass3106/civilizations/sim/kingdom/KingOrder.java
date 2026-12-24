package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Pos;
import java.util.Map;

public sealed interface KingOrder {
	record SetTax(int villageId, double rate) implements KingOrder {
	}

	record SetTargets(int villageId, Map<Job, Integer> targets) implements KingOrder {
	}

	record PlantFlag(int sourceVillageId, Pos pos) implements KingOrder {
	}

	record AskForLibrary(int villageId) implements KingOrder {
	}

	record Research(String topicId) implements KingOrder {
	}
}
