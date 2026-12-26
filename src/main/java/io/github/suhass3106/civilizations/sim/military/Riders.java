package io.github.suhass3106.civilizations.sim.military;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.military.craft.CraftParts;
import io.github.suhass3106.civilizations.sim.military.craft.Crew;
import io.github.suhass3106.civilizations.sim.military.march.Marches;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class Riders {
	private static final String RIDES = "rides";
	private static final String RIDERS = "riders";
	private static final int ROW = 4;
	private static final double BEHIND = 4;

	private Riders() {
	}

	static void step(CivWorldState state, MilitaryCatalog catalog) {
		for (Army army : state.military.armies) {
			if (army.squads.stream().noneMatch(squad -> parameter(catalog, squad.unitId, RIDES) > 0)) {
				continue;
			}
			Map<Craft, Double> room = mayRide(state, army) ? carriers(state, catalog, army) : Map.of();
			army.squads.stream().filter(squad -> parameter(catalog, squad.unitId, RIDES) > 0)
				.forEach(squad -> place(squad, room));
		}
	}

	private static boolean mayRide(CivWorldState state, Army army) {
		return army.march != null && !army.isAboard() && army.landing == null && !Marches.inTheNether(army)
			&& Battles.battleOf(state, army.id).isEmpty();
	}

	private static Map<Craft, Double> carriers(CivWorldState state, MilitaryCatalog catalog, Army army) {
		Map<Craft, Double> room = new LinkedHashMap<>();
		army.squads.stream().flatMap(squad -> squad.crafts.stream()).flatMap(id -> Crew.craft(state, id).stream())
			.filter(craft -> !craft.crew.isEmpty() && CraftParts.canMove(craft))
			.filter(craft -> parameter(catalog, craft.typeId, RIDERS) > 0)
			.forEach(craft -> room.put(craft, parameter(catalog, craft.typeId, RIDERS)));
		return room;
	}

	private static void place(Squad squad, Map<Craft, Double> room) {
		Optional<Craft> carrier = room.keySet().stream().filter(craft -> room.get(craft) >= squad.members.size())
			.findFirst();
		if (carrier.isPresent()) {
			room.merge(carrier.get(), (double) -squad.members.size(), Double::sum);
			squad.rides = true;
			squad.members.forEach(soldier -> soldier.position = carrier.get().motion.position());
		} else if (squad.rides) {
			squad.rides = false;
			getOff(squad.members);
		}
	}

	private static void getOff(List<Soldier> members) {
		for (int i = 0; i < members.size(); i++) {
			Soldier soldier = members.get(i);
			soldier.position = soldier.position.add(new Vec3d(i % ROW - ROW / 2.0, 0, BEHIND + i / ROW));
		}
	}

	private static double parameter(MilitaryCatalog catalog, String unitId, String name) {
		return catalog.unit(unitId).map(UnitType::ai).map(ai -> ai.parameters().getOrDefault(name, 0.0)).orElse(0.0);
	}
}
