package io.github.suhass3106.civilizations.sim.military.siege;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Staffing;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.Works;
import io.github.suhass3106.civilizations.sim.economy.Power;
import io.github.suhass3106.civilizations.sim.kingdom.Complexes;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.war.Sieges;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.CombatValues;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Losses;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.military.craft.CraftHome;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.CraftParts;
import io.github.suhass3106.civilizations.sim.military.craft.CraftStones;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

public final class Posts {
	public static final int SHOTS_FOR_A_HIT = 3;

	private Posts() {
	}

	public static void daily(CivWorldState state, MilitaryCatalog catalog) {
		state.military.crafts.removeIf(craft -> craft.isAPost() && !hasItsBuilding(state, craft));
		for (Village village : state.villages) {
			Kingdoms.of(state, village.id).ifPresent(owner -> {
				for (Building building : List.copyOf(village.buildings)) {
					String unitId = works(village, building.id()).post();
					catalog.unit(unitId).ifPresent(type -> keep(state, catalog, owner, village, building, type));
				}
				defend(state, catalog, owner, village);
			});
		}
	}

	public static boolean isManned(CivWorldState state, Craft post) {
		return Villages.byId(state, post.homeVillageId)
			.filter(village -> works(village, post.postId).hasAPost())
			.filter(village -> Staffing.working(village, post.postId) > 0)
			.filter(village -> village.buildings.stream().filter(building -> building.id() == post.postId)
				.allMatch(building -> Power.isOn(village, building))).isPresent();
	}

	private static boolean hasItsBuilding(CivWorldState state, Craft post) {
		return Villages.byId(state, post.homeVillageId)
			.filter(village -> works(village, post.postId).post().equals(post.typeId)).isPresent();
	}

	private static Works works(Village village, int buildingId) {
		return village.buildingEffects.getOrDefault(buildingId, Effects.NONE).works();
	}

	private static Optional<Craft> of(CivWorldState state, Village village, int buildingId) {
		return state.military.crafts.stream()
			.filter(craft -> Objects.equals(craft.postId, buildingId) && Objects.equals(craft.homeVillageId, village.id))
			.findFirst();
	}

	private static void keep(CivWorldState state, MilitaryCatalog catalog, Kingdom owner, Village village,
			Building building, UnitType type) {
		Optional<Craft> post = of(state, village, building.id()).or(() -> buy(state, owner, village, building, type));
		post.ifPresent(craft -> {
			craft.kingdomId = owner.id;
			CraftStones.load(catalog, craft, village.stockpile);
		});
	}

	private static Optional<Craft> buy(CivWorldState state, Kingdom owner, Village village, Building building,
			UnitType type) {
		if (!Complexes.gather(state, village, type.cost().goods(), 1)) {
			return Optional.empty();
		}
		CraftHome.take(village, type.cost().goods());
		Craft craft = new Craft(state.military.newId(), village.name, type.id(), owner.id,
			CraftMotion.at(middle(building), 0));
		craft.homeVillageId = village.id;
		craft.postId = building.id();
		state.military.crafts.add(craft);
		return Optional.of(craft);
	}

	private static Vec3d middle(Building building) {
		double x = building.footprint().stream().mapToInt(Pos::x).average().orElse(building.origin().x());
		double z = building.footprint().stream().mapToInt(Pos::z).average().orElse(building.origin().z());
		return new Vec3d(x + 0.5, building.origin().y() + 1, z + 0.5);
	}

	private static void defend(CivWorldState state, MilitaryCatalog catalog, Kingdom owner, Village village) {
		List<Craft> posts = state.military.crafts.stream()
			.filter(craft -> craft.isAPost() && !craft.bodied && Objects.equals(craft.homeVillageId, village.id))
			.filter(craft -> CraftParts.health(craft, CraftParts.WEAPON) > 0 && isManned(state, craft)).toList();
		if (posts.isEmpty()) {
			return;
		}
		List<Soldier> enemies = state.military.armies.stream()
			.filter(army -> !army.garrison && Wars.atWar(state, owner.id, army.kingdomId))
			.filter(army -> Battles.battleOf(state, army.id).isEmpty() && Sieges.isAtTheRing(village, army))
			.flatMap(Posts::fighters).toList();
		posts.forEach(craft -> catalog.unit(craft.typeId).stream().flatMap(type -> type.weapons().stream())
			.flatMap(id -> catalog.weapon(id).stream()).filter(weapon -> weapon.heavy() && !weapon.guided())
			.forEach(weapon -> shoot(state, catalog, craft, weapon, enemies)));
	}

	private static Stream<Soldier>fighters(Army army) {
		return army.squads.stream().flatMap(squad -> squad.members.stream())
			.filter(soldier -> soldier.state == SoldierState.READY);
	}

	private static void shoot(CivWorldState state, MilitaryCatalog catalog, Craft craft, WeaponType weapon,
			List<Soldier> enemies) {
		for (int shot = 0; shot < Bombardment.SHOTS_IN_A_DAY && !enemies.isEmpty()
				&& craft.heavyAmmunition >= weapon.ammunitionPerShot(); shot++) {
			craft.heavyAmmunition -= weapon.ammunitionPerShot();
			if (shot % SHOTS_FOR_A_HIT == 0) {
				hit(state, catalog, weapon, enemies.get((shot / SHOTS_FOR_A_HIT + craft.id) % enemies.size()));
			}
		}
	}

	private static void hit(CivWorldState state, MilitaryCatalog catalog, WeaponType weapon, Soldier soldier) {
		if (soldier.healthPart <= 0) {
			return;
		}
		CombatValues combat = soldier.combat == CombatValues.UNARMED ? catalog.combat(soldier.unitId) : soldier.combat;
		soldier.healthPart = Math.max(0, soldier.healthPart - weapon.damage() / combat.maxHealth());
		if (soldier.healthPart == 0) {
			Losses.die(state, soldier);
		}
	}
}
