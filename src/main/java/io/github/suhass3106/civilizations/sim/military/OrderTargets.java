package io.github.suhass3106.civilizations.sim.military;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.military.craft.Crew;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Optional;
import java.util.function.Function;

public final class OrderTargets {
	private static final double FOLLOW_CRAFT_DISTANCE = 6;

	private OrderTargets() {
	}

	public static Optional<Vec3d> steeredCraft(CivWorldState state, Squad squad) {
		return Battles.middle(squad.members).flatMap(centre -> squad.crafts.stream()
			.flatMap(id -> Crew.craft(state, id).stream())
			.map(craft -> craft.motion.position())
			.filter(place -> place.subtract(centre).horizontalLength() > FOLLOW_CRAFT_DISTANCE)
			.findFirst());
	}

	public static Optional<Vec3d> position(CivWorldState state, OrderTarget target,
			Function<PlayerRef, Optional<Vec3d>> players) {
		return switch (target) {
			case OrderTarget.Place place -> Optional.of(place.position());
			case OrderTarget.Area area -> Optional.of(area.centre());
			case OrderTarget.SquadTarget squad -> Armies.squad(state, squad.squadId())
				.flatMap(found -> Battles.middle(found.members));
			case OrderTarget.CraftTarget craft -> Crew.craft(state, craft.craftId())
				.map(found -> found.motion.position());
			case OrderTarget.Settlement settlement -> Villages.byId(state, settlement.villageId())
				.map(OrderTargets::centre);
			case OrderTarget.Structure structure -> Villages.byId(state, structure.villageId())
				.flatMap(village -> village.buildings.stream()
					.filter(building -> building.id() == structure.buildingId())
					.findFirst()
					.map(building -> new Vec3d(building.origin().x() + 0.5, building.origin().y(),
						building.origin().z() + 0.5)));
			case OrderTarget.Route route -> route.points().isEmpty() ? Optional.empty()
				: Optional.of(route.points().getFirst());
			case OrderTarget.PlayerTarget player -> players.apply(player.player());
		};
	}

	private static Vec3d centre(Village village) {
		return new Vec3d(village.centre.x() + 0.5, village.centre.y(), village.centre.z() + 0.5);
	}
}
