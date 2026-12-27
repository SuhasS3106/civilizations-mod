package io.github.suhass3106.civilizations.sim.military.portal;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.Roles;
import io.github.suhass3106.civilizations.sim.military.Sides;
import java.util.Optional;
import java.util.function.Predicate;

public final class PortalGuards {
	public static final int RADIUS = 128;
	public static final int LARGEST_MOVE = 4096;
	private static final int STEP = 16;
	private static final int DIRECTIONS = 16;

	private PortalGuards() {
	}

	public static Optional<Village> guarding(CivWorldState state, Pos place, Optional<PlayerRef> player) {
		return guarding(state, place, player, RADIUS);
	}

	private static Optional<Village> guarding(CivWorldState state, Pos place, Optional<PlayerRef> player, int radius) {
		return state.villages.stream()
			.filter(village -> village.buildings.stream().anyMatch(building -> guards(building, place, radius)))
			.filter(village -> !isFriend(state, village, player))
			.findFirst();
	}

	private static boolean guards(Building building, Pos place, int radius) {
		return building.definitionId().equals(Building.PORTAL_GUARD)
			&& building.origin().horizontalDistance(place) <= radius;
	}

	private static boolean isFriend(CivWorldState state, Village village, Optional<PlayerRef> player) {
		Optional<Kingdom> owner = Kingdoms.of(state, village.id);
		Optional<Kingdom> own = player.flatMap(p -> Roles.kingdomOf(state, p));
		if (owner.isEmpty() || own.isEmpty()) {
			return false;
		}
		Sides.Relation relation = Sides.relation(state, owner.get().id, own.get().id);
		return relation == Sides.Relation.SELF || relation == Sides.Relation.ALLY;
	}

	public static Optional<Pos> exit(CivWorldState state, Pos wanted, Optional<PlayerRef> player, int searchDistance,
			Predicate<Pos> permitted) {
		for (int distance = 0; distance <= LARGEST_MOVE; distance += STEP) {
			for (int direction = 0; direction < DIRECTIONS; direction++) {
				double angle = 2 * Math.PI * direction / DIRECTIONS;
				Pos place = wanted.offset((int) Math.round(distance * Math.cos(angle)), 0,
					(int) Math.round(distance * Math.sin(angle)));
				if (permitted.test(place) && guarding(state, place, player, RADIUS + searchDistance).isEmpty()) {
					return Optional.of(place);
				}
			}
		}
		return Optional.empty();
	}
}
