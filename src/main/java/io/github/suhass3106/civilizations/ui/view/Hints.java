package io.github.suhass3106.civilizations.ui.view;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Village;
import java.util.Optional;
import java.util.Set;

public final class Hints {
	private Hints() {
	}

	public static Optional<String> next(Village village, Set<String> seen) {
		if (village.status != Village.Status.RULED) {
			return Optional.empty();
		}
		boolean townHall = hasOwn(village, Building.TOWN_HALL);
		boolean townHallQueued = village.constructionQueue.stream()
			.anyMatch(j -> j.target.definitionId().equals(Building.TOWN_HALL));
		boolean queued = !village.constructionQueue.isEmpty();
		boolean builder = village.citizens.stream().anyMatch(c -> isLivingBuilder(c));
		boolean townHallLevelOne = village.buildings.stream()
			.anyMatch(b -> b.definitionId().equals(Building.TOWN_HALL) && b.level() == 1);
		long houses = village.buildings.stream().filter(b -> b.definitionId().equals(Building.HOUSE)).count();
		return Optional.of("open_screen").filter(id -> !seen.contains(id))
			.or(() -> pick(seen, "build_town_hall", !townHall && !townHallQueued))
			.or(() -> pick(seen, "builders", queued && !builder))
			.or(() -> pick(seen, "seat_moved", townHall))
			.or(() -> pick(seen, "houses_and_field", townHall && !hasOwn(village, Building.HOUSE)))
			.or(() -> pick(seen, "upgrade_town_hall", townHallLevelOne && houses >= 2))
				.or(() -> pick(seen, "growth", village.autoGrowth && village.growthJobId != null));
	}

	private static boolean isLivingBuilder(Citizen citizen) {
		return !citizen.dead && citizen.job == Job.BUILDER;
	}

	private static boolean hasOwn(Village village, String definitionId) {
		return village.buildings.stream().anyMatch(b -> !b.legacy() && b.definitionId().equals(definitionId));
	}

	private static Optional<String> pick(Set<String> seen, String id, boolean rule) {
		return rule && !seen.contains(id) ? Optional.of(id) : Optional.empty();
	}
}
