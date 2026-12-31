package io.github.suhass3106.civilizations.sim.military.siege;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.Works;
import io.github.suhass3106.civilizations.sim.kingdom.war.Sieges;
import io.github.suhass3106.civilizations.sim.military.siege.StructureId.Part;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class StructureHealth {
	public static final double BUILDING_HEALTH_FOR_A_COLUMN = Works.USUAL_COLUMN_HEALTH;
	public static final double WALL_HEALTH_FOR_A_COLUMN = 20;
	public static final double WALL_STRENGTH = 3;
	public static final double REPAIR_WITHOUT_BUILDERS = 10;
	public static final double REPAIR_OF_A_BUILDER = 20;

	private StructureHealth() {
	}

	public static Stage damage(CivWorldState state, StructureId id, double amount) {
		return building(state, id)
			.map(building -> damage(state, id, building.footprint().size() * columnHealth(state, id), amount))
			.orElse(Stage.WHOLE);
	}

	private static double columnHealth(CivWorldState state, StructureId id) {
		return Villages.byId(state, id.villageId()).map(village -> village.buildingEffects.get(id.number()))
			.map(effects -> effects.works().columnHealth()).orElse(BUILDING_HEALTH_FOR_A_COLUMN);
	}

	public static Stage damageWall(CivWorldState state, StructureId id, int columns, double amount) {
		return damage(state, id, columns * WALL_HEALTH_FOR_A_COLUMN, amount);
	}

	private static Stage damage(CivWorldState state, StructureId id, double full, double amount) {
		if (amount <= 0 || full <= 0) {
			return stage(state, id);
		}
		StructureDamage before = Optional.ofNullable(structures(state).get(id))
			.orElseGet(() -> new StructureDamage(id, full, 0, Stage.WHOLE, Optional.empty()));
		StructureDamage after = before.withLost(before.lost() + amount).withRepairing(false);
		structures(state).put(id, after.stage() == Stage.WHOLE ? after : stopWork(state, after));
		return after.stage();
	}

	public static Stage stage(CivWorldState state, StructureId id) {
		return Optional.ofNullable(structures(state).get(id)).map(StructureDamage::stage).orElse(Stage.WHOLE);
	}

	public static void show(CivWorldState state, StructureDamage damage, Stage shown) {
		keep(state, damage.withShown(shown));
	}

	public static void finish(CivWorldState state, StructureDamage damage) {
		startWork(state, damage);
		structures(state).remove(damage.id());
	}

	public static void daily(CivWorldState state) {
		List.copyOf(structures(state).values()).stream().filter(damage -> isReplaced(state, damage))
			.forEach(damage -> structures(state).remove(damage.id()));
		PowderLoss.daily(state);
		state.villages.stream().filter(village -> !Sieges.isClosed(state, village.id))
			.forEach(village -> repair(state, village));
	}

	private static void repair(CivWorldState state, Village village) {
		double labour = labour(village);
		for (StructureDamage damage : List.copyOf(structures(state).values())) {
			if (damage.id().villageId() == village.id && damage.repairing() && labour > 0) {
				double repaired = Math.min(labour, damage.lost());
				labour -= repaired;
				StructureDamage after = damage.withLost(damage.lost() - repaired);
				keep(state, after.stage() == Stage.WHOLE ? startWork(state, after) : after);
			}
		}
		for (Gate gate : List.copyOf(state.military.records.siegeDamage.gates.values())) {
			if (gate.villageId() == village.id && labour > 0) {
				double repaired = Math.min(labour, gate.lost());
				labour -= repaired;
				state.military.records.siegeDamage.gates.put(gate.id(), gate.withLost(gate.lost() - repaired));
			}
		}
	}

	private static double labour(Village village) {
		if (village.citizens.stream().noneMatch(Citizen::civilianAdult)) {
			return 0;
		}
		return REPAIR_WITHOUT_BUILDERS
			+ REPAIR_OF_A_BUILDER * village.citizens.stream().filter(Citizen::townBuilder).count();
	}

	private static void keep(CivWorldState state, StructureDamage damage) {
		if (damage.isRepaired()) {
			structures(state).remove(damage.id());
		} else {
			structures(state).put(damage.id(), damage);
		}
	}

	public static boolean replaceEffects(CivWorldState state, Village village, int buildingId, Effects effects) {
		StructureId id = StructureId.building(village.id, buildingId);
		StructureDamage damage = structures(state).get(id);
		if (damage != null && isReplaced(state, damage)) {
			structures(state).remove(id);
			village.buildingEffects.put(buildingId, effects);
			return true;
		}
		if (damage == null || damage.stopped().isEmpty()) {
			return !effects.equals(village.buildingEffects.put(buildingId, effects));
		}
		village.buildingEffects.put(buildingId, effects.withoutWork());
		structures(state).put(id, damage.withStopped(Optional.of(effects)));
		return !damage.stopped().get().equals(effects);
	}

	private static StructureDamage stopWork(CivWorldState state, StructureDamage damage) {
		if (damage.id().part() != Part.BUILDING || damage.stopped().isPresent()) {
			return damage;
		}
		Optional<Village> village = Villages.byId(state, damage.id().villageId());
		Optional<Effects> effects = village.map(v -> v.buildingEffects.get(damage.id().number()));
		effects.ifPresent(e -> village.get().buildingEffects.put(damage.id().number(), e.withoutWork()));
		return damage.withStopped(effects);
	}

	private static StructureDamage startWork(CivWorldState state, StructureDamage damage) {
		damage.stopped().ifPresent(effects -> Villages.byId(state, damage.id().villageId())
			.ifPresent(village -> village.buildingEffects.put(damage.id().number(), effects)));
		return damage.withStopped(Optional.empty());
	}

	private static boolean isReplaced(CivWorldState state, StructureDamage damage) {
		Optional<Village> village = Villages.byId(state, damage.id().villageId());
		if (village.isEmpty()) {
			return true;
		}
		if (damage.id().part() != Part.BUILDING) {
			return false;
		}
		Effects now = village.get().buildingEffects.get(damage.id().number());
		return building(state, damage.id()).isEmpty()
			|| damage.stopped().filter(effects -> !effects.withoutWork().equals(now)).isPresent();
	}

	private static Optional<Building> building(CivWorldState state, StructureId id) {
		return Villages.byId(state, id.villageId()).filter(village -> id.part() == Part.BUILDING)
			.flatMap(village -> village.buildings.stream().filter(b -> b.id() == id.number()).findFirst());
	}

	private static Map<StructureId, StructureDamage> structures(CivWorldState state) {
		return state.military.records.siegeDamage.structures;
	}
}
