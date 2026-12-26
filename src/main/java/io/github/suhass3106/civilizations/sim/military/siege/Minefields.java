package io.github.suhass3106.civilizations.sim.military.siege;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Losses;
import io.github.suhass3106.civilizations.sim.military.Recruitment;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.War;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.battle.SeaBattles;
import io.github.suhass3106.civilizations.sim.military.craft.CraftParts;
import io.github.suhass3106.civilizations.sim.military.craft.PartResult.Outcome;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.research.TopicTree;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;

public final class Minefields {
	public static final double WIDTH_OF_A_PERSON = 0.6;
	public static final double CLEAR_REACH = 12;
	private static final double LONGEST_SUPPLY_WAY = 256;

	public enum Result {
		LAID,
		LOCKED,
		TOO_FAR,
		NO_GOODS
	}

	private Minefields() {
	}

	public static Result lay(CivWorldState state, MilitaryCatalog catalog, TopicTree topics, Kingdom kingdom,
			String weaponId, Vec3d place, int mines) {
		if (Recruitment.isLocked(state, topics, kingdom.id, weaponId)) {
			return Result.LOCKED;
		}
		Optional<Village> store = nearestTown(state, kingdom, place);
		if (store.isEmpty()) {
			return Result.TOO_FAR;
		}
		WeaponType weapon = catalog.weapon(weaponId).orElseThrow();
		long price = (long) weapon.ammunitionPerShot() * mines;
		if (store.get().stockpile.count(weapon.ammunition()) < price) {
			return Result.NO_GOODS;
		}
		store.get().stockpile.remove(weapon.ammunition(), price);
		state.military.records.minefields.add(
			new Minefield(state.military.newId(), kingdom.id, weaponId, place, weapon.reach(), mines));
		return Result.LAID;
	}

	public static boolean clear(CivWorldState state, MilitaryCatalog catalog, Army army, Squad squad, Vec3d place) {
		if (!TrenchLine.isEngineer(catalog, squad) || squad.members.isEmpty()) {
			return false;
		}
		Optional<Minefield> target = state.military.records.minefields.stream()
			.filter(field -> Wars.atWar(state, field.kingdomId(), army.kingdomId))
			.filter(field -> field.middle().subtract(place).horizontalLength() <= field.radius() + CLEAR_REACH)
			.findFirst();
		target.ifPresent(field -> takeOneMine(state, field));
		return target.isPresent();
	}

	private static Optional<Village> nearestTown(CivWorldState state, Kingdom kingdom, Vec3d place) {
		return state.villages.stream()
			.filter(village -> kingdom.villageIds.contains(village.id) && way(village, place) <= LONGEST_SUPPLY_WAY)
			.min(Comparator.comparingDouble(village -> way(village, place)));
	}

	private static double way(Village village, Vec3d place) {
		return Math.hypot(village.centre.x() - place.x(), village.centre.z() - place.z());
	}

	public static Optional<Minefield> explode(CivWorldState state, int kingdomId, double width, Vec3d from, Vec3d to,
			double roll) {
		double blocks = to.subtract(from).horizontalLength();
		Optional<Minefield> field = state.military.records.minefields.stream()
			.filter(mined -> mined.contains(to) && Wars.atWar(state, mined.kingdomId(), kingdomId))
			.findFirst()
			.filter(mined -> roll < mined.chance(width, blocks));
		field.ifPresent(mined -> takeOneMine(state, mined));
		return field;
	}

	private static void takeOneMine(CivWorldState state, Minefield field) {
		List<Minefield> fields = state.military.records.minefields;
		fields.remove(field);
		if (field.mines() > 1) {
			fields.add(field.withoutOne());
		}
	}

	public static boolean walk(CivWorldState state, Army army, Squad squad, Soldier soldier, Vec3d from, double roll) {
		if (explode(state, army.kingdomId, WIDTH_OF_A_PERSON, from, soldier.position, roll).isEmpty()) {
			return false;
		}
		Losses.die(state, soldier);
		state.military.battles.stream()
			.filter(battle -> battle.sides.stream().anyMatch(side -> side.armyIds().contains(army.id)))
			.forEach(battle -> battle.dead.add(soldier.id));
		Losses.settle(squad, false, 1);
		return true;
	}

	public static boolean drive(CivWorldState state, MilitaryCatalog catalog, Craft craft, Vec3d from, Vec3d to,
			double roll, BooleanSupplier survives) {
		Optional<UnitType> type = catalog.unit(craft.typeId).filter(Minefields::touchesTheGround);
		if (type.isEmpty()) {
			return false;
		}
		Optional<Minefield> field = explode(state, craft.kingdomId, type.get().body().width(), from, to,
			roll);
		field.flatMap(mined -> catalog.weapon(mined.weaponId()))
			.ifPresent(mine -> damage(state, catalog, craft, type.get(), mine.damage(), survives));
		return field.isPresent();
	}

	private static boolean touchesTheGround(UnitType type) {
		return type.isCraft() && type.movement().waterDepth() <= 0 && type.movement().minimumSpeed() <= 0;
	}

	private static void damage(CivWorldState state, MilitaryCatalog catalog, Craft craft, UnitType type, double damage,
			BooleanSupplier survives) {
		String part = type.parts().containsKey(CraftParts.ENGINE) ? CraftParts.ENGINE : CraftParts.body(type);
		if (CraftParts.hit(craft, type, part, CraftParts.FRONT, damage).outcome() == Outcome.DESTROYED) {
			SeaBattles.sink(state, catalog, craft, survives);
		}
	}

	public static void clearAfter(CivWorldState state, War war) {
		state.military.records.minefields.removeIf(field ->
			(war.attackers.contains(field.kingdomId()) || war.defenders.contains(field.kingdomId()))
				&& state.military.wars.stream().noneMatch(other -> other.id != war.id
					&& (other.attackers.contains(field.kingdomId()) || other.defenders.contains(field.kingdomId()))));
	}
}
