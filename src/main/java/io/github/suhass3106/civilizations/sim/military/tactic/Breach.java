package io.github.suhass3106.civilizations.sim.military.tactic;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.siege.Bombardment;
import io.github.suhass3106.civilizations.sim.military.siege.Gate;
import io.github.suhass3106.civilizations.sim.military.siege.Gates;
import io.github.suhass3106.civilizations.sim.military.siege.StructureHealth;
import io.github.suhass3106.civilizations.sim.military.siege.StructureId;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Comparator;
import java.util.Optional;

record Breach(Vec3d place, Optional<Gate> gate, Optional<StructureId> building) {
	static final double SEARCH = 48;
	private static final long TICKS_FOR_A_BLOW = 200;

	static Optional<Breach> at(CivWorldState state, int attackerId, Vec3d place) {
		return Gates.enemyNear(state, attackerId, place, SEARCH)
			.map(gate -> new Breach(gate.middle(), Optional.of(gate), Optional.empty()))
			.or(() -> enemyTowns(state, attackerId, place).flatMap(town -> Bombardment.nearest(state, town, place)
				.map(building -> of(town, building))).filter(breach -> breach.away(place) <= SEARCH));
	}

	private static Optional<Village> enemyTowns(CivWorldState state, int attackerId, Vec3d place) {
		return state.villages.stream()
			.filter(town -> Kingdoms.of(state, town.id).filter(owner -> Wars.atWar(state, owner.id, attackerId)).isPresent())
			.min(Comparator.comparingDouble((Village town) -> Math.hypot(town.centre.x() - place.x(),
				town.centre.z() - place.z())).thenComparingInt(town -> town.id));
	}

	private static Breach of(Village town, Building building) {
		return new Breach(new Vec3d(building.origin().x() + 0.5, building.origin().y(), building.origin().z() + 0.5),
			Optional.empty(), Optional.of(StructureId.building(town.id, building.id())));
	}

	private double away(Vec3d from) {
		return place.subtract(from).horizontalLength();
	}

	void work(CivWorldState state, MilitaryCatalog catalog, Squad helper, long tick) {
		if (Math.floorMod(tick, TICKS_FOR_A_BLOW) != 0) {
			return;
		}
		catalog.unit(helper.unitId).stream().flatMap(type -> type.weapons().stream())
			.flatMap(id -> catalog.weapon(id).stream()).filter(WeaponType::heavy).findFirst()
			.filter(weapon -> spend(state, helper, weapon))
			.ifPresent(weapon -> damage(state, Bombardment.damage(weapon.blast().orElseThrow())));
	}

	private void damage(CivWorldState state, double amount) {
		gate.ifPresent(found -> Gates.damage(state, found.id(), amount));
		building.ifPresent(found -> StructureHealth.damage(state, found, amount));
	}

	private static boolean spend(CivWorldState state, Squad helper, WeaponType weapon) {
		int shot = weapon.ammunition().equals(WeaponType.NO_AMMUNITION) ? 0 : weapon.ammunitionPerShot();
		if (helper.crafts.isEmpty()) {
			return helper.members.stream().filter(soldier -> soldier.ammunition >= shot).findFirst()
				.map(soldier -> soldier.ammunition -= shot).isPresent();
		}
		Optional<Craft> craft = state.military.crafts.stream()
			.filter(found -> helper.crafts.contains(found.id) && found.heavyAmmunition >= shot).findFirst();
		craft.ifPresent(found -> found.heavyAmmunition -= shot);
		return craft.isPresent();
	}
}
