package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.growth.Need;
import io.github.suhass3106.civilizations.sim.research.Knowledge;
import io.github.suhass3106.civilizations.sim.research.TopicTree;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class KingBuildings {
	private KingBuildings() {
	}

	static Optional<KingOrder> order(CivWorldState state, Kingdom kingdom, TopicTree topics, long day) {
		return Villages.byId(state, kingdom.capitalId).flatMap(capital -> {
			List<Need> wishes = wishes(state, kingdom, capital, topics);
			int turn = Math.floorMod(day - 1, wishes.size() + 1);
			boolean turnOfTheTown = turn == wishes.size();
			return turnOfTheTown ? Optional.empty() : Optional.of(new KingOrder.AskFor(capital.id, wishes.get(turn)));
		});
	}

	private static List<Need> wishes(CivWorldState state, Kingdom kingdom, Village capital, TopicTree topics) {
		List<Need> wishes = new ArrayList<>();
		if (!topics.all().isEmpty() && Knowledge.libraryLevel(state, kingdom) == 0 && !builds(capital, Knowledge.LIBRARY)) {
			wishes.add(Need.KNOWLEDGE);
		}
		if (!has(capital, Building.ARMY_CAMP) && !builds(capital, Building.ARMY_CAMP)) {
			wishes.add(Need.SOLDIERS);
		}
		return wishes;
	}

	private static boolean has(Village capital, String definitionId) {
		return capital.buildings.stream().anyMatch(building -> building.definitionId().equals(definitionId));
	}

	private static boolean builds(Village capital, String definitionId) {
		return capital.constructionQueue.stream()
			.anyMatch(job -> job.target != null && job.target.definitionId().equals(definitionId));
	}
}
