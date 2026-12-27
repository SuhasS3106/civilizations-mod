package io.github.suhass3106.civilizations.sim.military;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.research.TopicTree;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class Upgrades {
	public static final long DURATION = Simulation.DAY_TICKS / 2;

	public enum Result {
		STARTED,
		NOT_AT_A_CAMP,
		LOCKED,
		CANNOT_PAY,
		NEWEST,
		BUSY
	}

	private Upgrades() {
	}

	private static List<UnitType> newer(MilitaryCatalog catalog, String unitId) {
		return catalog.unit(unitId).stream()
			.flatMap(old -> catalog.units().stream().filter(unit -> unit.isCraft() == old.isCraft()
				&& unit.domain() == old.domain() && unit.family().equals(old.family())
				&& catalog.era(unit.era()).order() > catalog.era(old.era()).order()))
			.sorted(Comparator.comparingInt((UnitType unit) -> catalog.era(unit.era()).order()).reversed()
				.thenComparing(UnitType::id))
			.toList();
	}

	public static Optional<UnitType> next(CivWorldState state, TopicTree topics, MilitaryCatalog catalog, int kingdomId,
			String unitId) {
		return newer(catalog, unitId).stream()
			.filter(unit -> !Recruitment.isLocked(state, topics, kingdomId, unit.id()))
			.findFirst();
	}

	public static Map<String, Integer> cost(UnitType old, UnitType wanted) {
		Map<String, Integer> cost = new HashMap<>();
		wanted.cost().goods().forEach((good, amount) -> {
			int missing = amount - old.cost().goods().getOrDefault(good, 0);
			if (missing > 0) {
				cost.put(good, missing);
			}
		});
		return cost;
	}

	public static Result order(CivWorldState state, TopicTree topics, MilitaryCatalog catalog, int squadId) {
		return order(state, topics, catalog, squadId, Optional.empty());
	}

	public static Result buy(CivWorldState state, TopicTree topics, MilitaryCatalog catalog, int squadId, Kingdom seller,
			long priceOfAGood) {
		Optional<Village> store = Villages.byId(state, seller.capitalId);
		Optional<Village> buyer = Armies.ofSquad(state, squadId)
			.flatMap(army -> Kingdoms.byId(state, army.kingdomId))
			.flatMap(kingdom -> Villages.byId(state, kingdom.capitalId));
		return store.isEmpty() || buyer.isEmpty() ? Result.CANNOT_PAY
			: order(state, topics, catalog, squadId,
				Optional.of(new Sale(seller, store.get(), buyer.get(), priceOfAGood)));
	}

	private static Result order(CivWorldState state, TopicTree topics, MilitaryCatalog catalog, int squadId,
			Optional<Sale> seller) {
		Optional<Army> army = Armies.ofSquad(state, squadId);
		Optional<Squad> squad = army.flatMap(a -> a.squads.stream().filter(s -> s.id == squadId).findFirst());
		if (squad.isEmpty() || squad.get().members.isEmpty()) {
			return Result.NOT_AT_A_CAMP;
		}
		if (state.military.records.upgrades.stream().anyMatch(upgrade -> upgrade.squadId() == squadId)
				|| Battles.battleOf(state, army.get().id).isPresent()) {
			return Result.BUSY;
		}
		Optional<String> old = oldestType(catalog, squad.get());
		if (old.isEmpty()) {
			return Result.NEWEST;
		}
		int maker = seller.map(sale -> sale.kingdom().id).orElse(army.get().kingdomId);
		Optional<UnitType> wanted = next(state, topics, catalog, maker, old.get());
		if (wanted.isEmpty()) {
			return Result.LOCKED;
		}
		Optional<Village> camp = camp(state, army.get().kingdomId, squad.get(), wanted.get());
		if (camp.isEmpty()) {
			return Result.NOT_AT_A_CAMP;
		}
		Map<String, Integer> cost = cost(catalog.unit(old.get()).orElseThrow(), wanted.get());
		long affordable = seller.map(sale -> sale.affordable(cost)).orElseGet(() -> affordable(camp.get(), cost));
		List<SoldierId> soldiers = squad.get().members.stream()
			.filter(soldier -> soldier.unitId.equals(old.get()))
			.sorted(Comparator.comparingDouble((Soldier soldier) -> soldier.experience).reversed())
			.limit(wanted.get().isCraft() ? Squad.MAX_SOLDIERS : affordable)
			.map(soldier -> soldier.id)
			.toList();
		int count = wanted.get().isCraft() ? squad.get().crafts.size() : soldiers.size();
		if (count == 0 || affordable < count) {
			return Result.CANNOT_PAY;
		}
		Village store = seller.map(Sale::store).orElse(camp.get());
		cost.forEach((good, amount) -> store.stockpile.remove(good, (long) amount * count));
		seller.ifPresent(sale -> sale.pay(cost, count));
		state.military.records.upgrades.add(new UnitUpgrade(squadId, wanted.get().id(), soldiers, DURATION));
		return Result.STARTED;
	}

	private record Sale(Kingdom kingdom, Village store, Village buyer, long price) {
		private long priceOfOne(Map<String, Integer> cost) {
			return price * cost.values().stream().mapToInt(Integer::intValue).sum();
		}

		private long affordable(Map<String, Integer> cost) {
			long one = priceOfOne(cost);
			long inStock = Upgrades.affordable(store, cost);
			return one == 0 ? inStock : Math.min(inStock, buyer.treasury.balance() / one);
		}

		private void pay(Map<String, Integer> cost, int count) {
			store.treasury.deposit(buyer.treasury.withdrawUpTo(priceOfOne(cost) * count));
		}
	}

	private static Optional<String> oldestType(MilitaryCatalog catalog, Squad squad) {
		return squad.members.stream().map(soldier -> soldier.unitId).distinct()
			.filter(unit -> !newer(catalog, unit).isEmpty())
			.min(Comparator.comparingInt((String unit) ->
				catalog.unit(unit).map(type -> catalog.era(type.era()).order()).orElse(0)).thenComparing(unit -> unit));
	}

	private static long affordable(Village village, Map<String, Integer> cost) {
		return cost.entrySet().stream().mapToLong(e -> village.stockpile.count(e.getKey()) / e.getValue()).min()
			.orElse(Squad.MAX_SOLDIERS);
	}

	private static Optional<Village> camp(CivWorldState state, int kingdomId, Squad squad, UnitType wanted) {
		return Kingdoms.byId(state, kingdomId).stream()
			.flatMap(kingdom -> state.villages.stream().filter(village -> kingdom.villageIds.contains(village.id)))
			.filter(village -> wanted.isCraft() ? village.buildings.stream()
				.anyMatch(building -> building.definitionId().equals(wanted.cost().madeIn()))
				: Recruitment.places(village, wanted.cost().madeIn()) > 0)
			.filter(village -> squad.members.stream()
				.allMatch(soldier -> Healing.isInside(village, soldier.position)))
			.findFirst();
	}

	public static void step(CivWorldState state, MilitaryCatalog catalog, long ticks) {
		List<UnitUpgrade> upgrades = state.military.records.upgrades;
		for (UnitUpgrade upgrade : List.copyOf(upgrades)) {
			Optional<Army> army = Armies.ofSquad(state, upgrade.squadId());
			Optional<Squad> squad = Armies.squad(state, upgrade.squadId());
			Optional<UnitType> unit = catalog.unit(upgrade.unitId());
			if (army.isEmpty() || squad.isEmpty() || squad.get().members.isEmpty() || unit.isEmpty()) {
				upgrades.remove(upgrade);
				continue;
			}
			if (Battles.battleOf(state, army.get().id).isPresent()
					|| camp(state, army.get().kingdomId, squad.get(), unit.get()).isEmpty()) {
				continue;
			}
			UnitUpgrade later = upgrade.after(ticks);
			if (later.ticksLeft() > 0) {
				upgrades.set(upgrades.indexOf(upgrade), later);
			} else {
				upgrades.remove(upgrade);
				finish(catalog, squad.get(), unit.get(), upgrade.soldiers());
				if (unit.get().isCraft()) {
					state.military.crafts.stream().filter(craft -> squad.get().crafts.contains(craft.id))
						.forEach(craft -> craft.typeId = unit.get().id());
				}
			}
		}
	}

	private static void finish(MilitaryCatalog catalog, Squad squad, UnitType unit, List<SoldierId> soldiers) {
		for (Soldier soldier : squad.members) {
			if (soldiers.contains(soldier.id)) {
				change(catalog, soldier, unit);
			}
		}
		if (squad.members.stream().allMatch(soldier -> soldier.unitId.equals(unit.id()))) {
			squad.unitId = unit.id();
		}
	}

	private static void change(MilitaryCatalog catalog, Soldier soldier, UnitType unit) {
		soldier.unitId = unit.id();
		soldier.combat = CombatValues.UNARMED;
		soldier.ammunition = (int) unit.supply().ammunitionPerDay();
		soldier.attackCooldown = 0;
	}

	public static void kingDaily(CivWorldState state, TopicTree topics, MilitaryCatalog catalog, int kingdomId) {
		state.military.armies.stream()
			.filter(army -> army.kingdomId == kingdomId && !army.garrison && army.march == null)
			.flatMap(army -> army.squads.stream())
			.sorted(Comparator.comparingDouble(Upgrades::meanExperience).reversed().thenComparingInt(squad -> squad.id))
			.map(squad -> order(state, topics, catalog, squad.id))
			.anyMatch(result -> result == Result.STARTED || result == Result.CANNOT_PAY);
	}

	private static double meanExperience(Squad squad) {
		return squad.members.stream().mapToDouble(soldier -> soldier.experience).average().orElse(0);
	}
}
