package io.github.suhass3106.civilizations.sim.military.siege;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.war.Sieges;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.military.type.Blast;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.RailMaintenance;
import java.util.Comparator;
import java.util.Optional;

public final class Bombardment {
	public static final int SHOTS_IN_A_DAY = 20;
	public static final double SHORT_REACH = 8;

	private Bombardment() {
	}

	public static double damage(Blast blast) {
		return blast.siegeDamage();
	}

	public static void daily(CivWorldState state, MilitaryCatalog catalog) {
		for (Army army : state.military.armies) {
			RailMaintenance.sabotage(state, army);
			if (!army.garrison && Battles.battleOf(state, army.id).isEmpty()) {
				besieged(state, army).ifPresent(town -> bombard(state, catalog, army, town));
			}
		}
	}

	private static Optional<Village> besieged(CivWorldState state, Army army) {
		return state.villages.stream()
			.filter(village -> Kingdoms.of(state, village.id)
				.filter(owner -> Wars.atWar(state, owner.id, army.kingdomId)).isPresent())
			.filter(village -> Sieges.isAtTheRing(village, army))
			.findFirst();
	}

	private static void bombard(CivWorldState state, MilitaryCatalog catalog, Army army, Village town) {
		state.military.crafts.stream()
			.filter(craft -> !craft.bodied && !craft.crew.isEmpty() && army.squads.stream().anyMatch(squad -> squad.crafts.contains(craft.id)))
			.forEach(craft -> catalog.unit(craft.typeId).stream().flatMap(type -> type.weapons().stream())
				.flatMap(id -> catalog.weapon(id).stream()).filter(WeaponType::heavy)
				.forEach(weapon -> shoot(state, craft, weapon, town)));
	}

	private static void shoot(CivWorldState state, Craft craft, WeaponType weapon, Village town) {
		Blast blast = weapon.blast().orElseThrow();
		double damage = damage(blast);
		for (int shot = 0; shot < SHOTS_IN_A_DAY && hasAmmunition(craft, weapon); shot++) {
			Optional<Gate> gate = Gates.of(state, town.id).stream().filter(g -> !g.broken()).findFirst();
			Optional<Building> building = weapon.reach() <= SHORT_REACH ? Optional.empty()
				: nearest(state, town, craft.motion.position());
			Vec3d impact;
			if (gate.isPresent()) {
				impact = gate.get().middle();
				Gates.damage(state, gate.get().id(), damage);
			} else if (building.isPresent()) {
				impact = building.get().origin().middle();
				StructureHealth.damage(state, StructureId.building(town.id, building.get().id()), damage);
			} else {
				return;
			}
			if (blast.maxBlocks() > 0) {
				RailMaintenance.hit(state, craft.kingdomId, impact, blast.blockRadius());
			}
			craft.heavyAmmunition -= weapon.ammunitionPerShot();
		}
	}

	private static boolean hasAmmunition(Craft craft, WeaponType weapon) {
		return craft.heavyAmmunition >= weapon.ammunitionPerShot();
	}

	public static Optional<Building> nearest(CivWorldState state, Village town, Vec3d from) {
		return town.buildings.stream()
			.filter(building -> StructureHealth.stage(state, StructureId.building(town.id, building.id())) != Stage.RUIN)
			.min(Comparator.comparingDouble((Building building) ->
				Math.hypot(building.origin().x() - from.x(), building.origin().z() - from.z()))
				.thenComparingInt(Building::id));
	}
}
