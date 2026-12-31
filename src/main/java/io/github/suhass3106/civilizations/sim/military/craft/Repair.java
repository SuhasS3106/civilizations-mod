package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Healing;
import io.github.suhass3106.civilizations.sim.military.march.Supply;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public final class Repair {
	public static final double FIELD_LIMIT = 0.3;
	public static final long FIELD_TICKS = 2_400;
	public static final double FIELD_METAL = 0.05;
	public static final double WORKSHOP_PART_IN_A_DAY = 0.25;
	public static final double WORKSHOP_METAL = 0.1;

	private Repair() {
	}

	public static void field(CivWorldState state, UnitType type, Craft craft, long ticks) {
		if (craft.crew.isEmpty()) {
			return;
		}
		type.parts().keySet().stream().sorted()
			.filter(part -> !part.equals(CraftParts.body(type)) && CraftParts.health(craft, part) < FIELD_LIMIT)
			.findFirst()
			.filter(part -> CraftParts.health(craft, part) > 0
				|| pay(supplySource(state, craft, metal(type, FIELD_METAL)), metal(type, FIELD_METAL)))
			.ifPresent(part -> craft.partHealth.put(part,
				Math.min(FIELD_LIMIT, CraftParts.health(craft, part) + FIELD_LIMIT * ticks / FIELD_TICKS)));
	}

	public static void daily(CivWorldState state, UnitType type, Craft craft) {
		boolean damaged = type.parts().keySet().stream().anyMatch(part -> CraftParts.health(craft, part) < 1);
		if (!damaged) {
			return;
		}
		if (craft.homeShipId != null && onShip(state, type, craft)) {
			return;
		}
		if (pay(workshop(state, type, craft), metal(type, WORKSHOP_METAL))) {
			type.parts().keySet().forEach(part -> craft.partHealth.put(part,
				Math.min(1, CraftParts.health(craft, part) + WORKSHOP_PART_IN_A_DAY)));
		}
	}

	private static boolean onShip(CivWorldState state, UnitType type, Craft craft) {
		Optional<Craft> ship = state.military.crafts.stream()
			.filter(other -> Objects.equals(other.id, craft.homeShipId) && other.kingdomId == craft.kingdomId)
			.findFirst();
		if (ship.isEmpty() || ship.get().fuel <= 0) {
			return false;
		}
		ship.get().fuel = Math.max(0, ship.get().fuel - 1.0);
		type.parts().keySet().forEach(part -> craft.partHealth.put(part,
			Math.min(1, CraftParts.health(craft, part) + WORKSHOP_PART_IN_A_DAY)));
		return true;
	}

	private static Optional<Village> supplySource(CivWorldState state, Craft craft, Map<String, Integer> goods) {
		Optional<Kingdom> kingdom = Kingdoms.byId(state, craft.kingdomId);
		if (kingdom.isEmpty()) {
			return Optional.empty();
		}
		return Supply.stores(state, kingdom.get(), craft.motion.position())
			.filter(village -> CraftHome.has(village, goods))
			.findFirst();
	}

	private static Optional<Village> workshop(CivWorldState state, UnitType type, Craft craft) {
		return Kingdoms.byId(state, craft.kingdomId).stream()
			.flatMap(kingdom -> state.villages.stream().filter(village -> kingdom.villageIds.contains(village.id)))
			.filter(village -> Healing.isInside(village, craft.motion.position()))
			.filter(village -> village.buildings.stream()
				.anyMatch(building -> building.definitionId().equals(type.cost().madeIn())))
			.findFirst();
	}

	private static Map<String, Integer> metal(UnitType type, double share) {
		int whole = type.cost().goods().getOrDefault(Goods.METAL, 0);
		return whole == 0 ? Map.of() : Map.of(Goods.METAL, (int) Math.ceil(whole * share));
	}

	private static boolean pay(Optional<Village> payer, Map<String, Integer> goods) {
		Optional<Village> able = payer.filter(village -> CraftHome.has(village, goods));
		able.ifPresent(village -> CraftHome.take(village, goods));
		return able.isPresent();
	}
}
