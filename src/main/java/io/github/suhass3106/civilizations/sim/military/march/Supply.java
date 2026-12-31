package io.github.suhass3106.civilizations.sim.military.march;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Time;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.economy.Link;
import io.github.suhass3106.civilizations.sim.economy.LinkState;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.military.craft.CraftFuel;
import io.github.suhass3106.civilizations.sim.military.craft.CraftStones;
import io.github.suhass3106.civilizations.sim.military.craft.Crew;
import io.github.suhass3106.civilizations.sim.military.tactic.Landing;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

public final class Supply {
	public static final double CARRIED_DAYS = 1;
	public static final String RATIONS = "rations";
	public static final double NEAR = 48;
	public static final double HUNGER = 10;
	public static final int DESERTION_AFTER_DAYS = 3;
	public static final String DEPOT = "civilizations:supply_depot";

	private Supply() {
	}

	public static void step(CivWorldState state, MilitaryCatalog catalog, long ticks) {
		for (Army army : List.copyOf(state.military.armies)) {
			if (army.garrison) {
				continue;
			}
			Optional<Village> source = source(state, army);
			double most = mostDays(state, catalog, army);
			if (source.isPresent()) {
				army.supplyDays = most;
				army.hungryTicks = 0;
				giveAmmunition(source.get(), army, catalog);
				giveShells(state, source.get(), army, catalog);
			} else {
				army.supplyDays = Math.min(army.supplyDays, most);
				useSupply(state, army, ticks);
			}
		}
	}

	public static long feed(Village home, Army army, MilitaryCatalog catalog, long food) {
		long soldiers = army.squads.stream().mapToLong(squad -> squad.members.size()).sum();
		long wanted = (long) Math.ceil(Math.max(0, CARRIED_DAYS - army.supplyDays) * soldiers);
		long eaten = Math.min(wanted, food);
		if (eaten > 0) {
			army.supplyDays += (double) eaten / soldiers;
			army.hungryTicks = 0;
		}
		giveAmmunition(home, army, catalog);
		return eaten;
	}

	public static double mostDays(CivWorldState state, MilitaryCatalog catalog, Army army) {
		long soldiers = army.squads.stream().mapToLong(squad -> squad.members.size()).sum();
		double rations = state.military.crafts.stream().filter(craft -> isPulledBy(army, craft))
			.flatMap(craft -> catalog.unit(craft.typeId).stream())
			.mapToDouble(unit -> unit.ai().parameters().getOrDefault(RATIONS, 0.0)).sum();
		double stores = army.landing != null && army.landing.isAshore() ? Landing.STORES_OF_THE_SHIPS : 0;
		return CARRIED_DAYS + stores + rations / Math.max(1, soldiers);
	}

	public static boolean isWagon(MilitaryCatalog catalog, Craft craft) {
		return catalog.unit(craft.typeId).filter(unit -> unit.ai().parameters().getOrDefault(RATIONS, 0.0) > 0).isPresent();
	}

	private static boolean isPulledBy(Army army, Craft craft) {
		return craft.kingdomId == army.kingdomId && army.squads.stream().flatMap(squad -> squad.members.stream())
			.anyMatch(soldier -> craft.crew.containsValue(soldier.id));
	}

	public static Optional<Village> source(CivWorldState state, Army army) {
		Optional<Vec3d> place = Armies.middle(army);
		Optional<Kingdom> kingdom = Kingdoms.byId(state, army.kingdomId);
		if (place.isEmpty() || kingdom.isEmpty()) {
			return Optional.empty();
		}
		return stores(state, kingdom.get(), place.get())
			.filter(village -> village.food > 0)
			.findFirst();
	}

	public static Stream<Village> stores(CivWorldState state, Kingdom kingdom, Vec3d place) {
		return state.villages.stream()
			.filter(village -> kingdom.villageIds.contains(village.id) && isNear(village, place))
			.flatMap(village -> Stream.concat(Stream.of(village), depots(state, kingdom, village)));
	}

	private static boolean isNear(Village village, Vec3d place) {
		return Villages.isInside(village, place.x(), place.z(), NEAR);
	}

	private static Stream<Village> depots(CivWorldState state, Kingdom kingdom, Village village) {
		return state.links.stream()
			.filter(link -> link.state == LinkState.WORKING)
			.map(link -> otherEnd(link, village.id))
			.filter(Objects::nonNull)
			.flatMap(id -> Villages.byId(state, id).stream())
			.filter(v -> kingdom.villageIds.contains(v.id)
				&& v.buildings.stream().anyMatch(building -> building.definitionId().equals(DEPOT)));
	}

	private static Integer otherEnd(Link link, int villageId) {
		if (link.fromVillageId == villageId) {
			return link.toVillageId;
		}
		return link.toVillageId == villageId ? link.fromVillageId : null;
	}

	private static void giveShells(CivWorldState state, Village source, Army army, MilitaryCatalog catalog) {
		army.squads.stream().flatMap(squad -> squad.crafts.stream()).flatMap(id -> Crew.craft(state, id).stream())
			.forEach(craft -> {
				CraftStones.load(catalog, craft, source.stockpile);
				catalog.unit(craft.typeId).ifPresent(type -> CraftFuel.load(type, craft, source.stockpile));
			});
	}

	private static void giveAmmunition(Village source, Army army, MilitaryCatalog catalog) {
		if (source.stockpile.count(Goods.LIGHT_AMMUNITION) == 0) {
			return;
		}
		for (Squad squad : army.squads) {
			for (Soldier soldier : squad.members) {
				int full = catalog.unit(soldier.unitId).map(unit -> (int) unit.supply().ammunitionPerDay()).orElse(0);
				if (soldier.ammunition < full) {
					soldier.ammunition += (int) source.stockpile.remove(Goods.LIGHT_AMMUNITION, full - soldier.ammunition);
				}
			}
		}
	}

	private static void useSupply(CivWorldState state, Army army, long ticks) {
		if (army.supplyDays > 0) {
			army.supplyDays = Math.max(0, army.supplyDays - (double) ticks / Time.DAY);
			return;
		}
		long daysBefore = Time.day(army.hungryTicks);
		army.hungryTicks += ticks;
		long days = Time.day(army.hungryTicks);
		if (days == daysBefore) {
			return;
		}
		army.squads.forEach(squad -> squad.morale = Math.max(0, squad.morale - HUNGER));
		if (days >= DESERTION_AFTER_DAYS && Battles.battleOf(state, army.id).isEmpty()) {
			desert(state, army);
		}
	}

	private static void desert(CivWorldState state, Army army) {
		List<SoldierId> leaving = new ArrayList<>();
		army.squads.stream().filter(squad -> !squad.members.isEmpty())
			.forEach(squad -> leaving.add(squad.members.getLast().id));
		leaving.forEach(id -> Armies.release(state, id));
	}
}
