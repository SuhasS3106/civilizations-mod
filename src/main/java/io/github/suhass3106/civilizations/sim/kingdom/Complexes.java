package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Citizens;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.DailyStep;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Staffing;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.construction.CoinsCost;
import io.github.suhass3106.civilizations.sim.construction.Cost;
import io.github.suhass3106.civilizations.sim.construction.GoodsCost;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.kingdom.war.Removals;
import io.github.suhass3106.civilizations.sim.kingdom.war.Sieges;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Relocation;
import io.github.suhass3106.civilizations.sim.rail.train.RailRules;
import io.github.suhass3106.civilizations.sim.rail.train.TrainCargo;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class Complexes {
	private Complexes() {
	}

	public static boolean isComplex(Village village) {
		return village.kind.centre() == VillageKind.Centre.FLAG;
	}

	public static void daily(CivWorldState state, Village complex, SimConfig config) {
		if (!isComplex(complex)) {
			return;
		}
		complex.jobTargets.merge(Job.BUILDER, 1, Math::max);
		complex.jobTargets.put(Job.STAFF, Staffing.required(complex));
		complex.jobTargets.put(Job.GUNSMITH, Staffing.gunsmithPlaces(complex));
		supplier(state, complex).ifPresent(parent -> {
			Citizens.moveIdle(parent, complex, Math.min(config.complex().movesPerDay(), openPlaces(complex)));
			sendFood(parent, complex, config);
		});
	}

	private static Optional<Village> supplier(CivWorldState state, Village village) {
		return Claims.payer(state, village)
			.filter(payer -> payer == village || !Sieges.isClosed(state, village.id) && !Sieges.isClosed(state, payer.id));
	}

	private static long openPlaces(Village complex) {
		long workers = complex.citizens.stream().filter(Citizen::civilianAdult).count();
		long places = complex.jobTargets.values().stream().mapToInt(Integer::intValue).sum();
		long beds = complex.buildings.stream().mapToLong(Building::beds).sum();
		return Math.max(0, Math.min(places, Math.max(Flags.SETTLERS, beds)) - workers);
	}

	private static void sendFood(Village parent, Village complex, SimConfig config) {
		long wanted = config.complex().foodDays() * DailyStep.foodConsumption(complex, config) - complex.food;
		long food = Math.clamp(parent.food - TrainCargo.reserve(parent, config), 0, Math.max(0, wanted));
		parent.food -= food;
		complex.food += food;
	}

	public static Optional<String> enlarge(CivWorldState state, Village complex, ComplexSettings settings) {
		if (!isComplex(complex) || complex.buildRadius >= settings.enlargedRadius()) {
			return Optional.of("civilizations.complex.largest");
		}
		if (complex.buildings.size() < settings.enlargeBuildings()) {
			return Optional.of("civilizations.complex.few_buildings");
		}
		List<Cost> price = List.of(new CoinsCost(settings.enlargeCoins()),
			new GoodsCost(Goods.STEEL, settings.enlargeSteel()));
		if (Claims.payer(state, complex).filter(payer -> Cost.payAll(price, payer)).isEmpty()) {
			return Optional.of("civilizations.complex.cannot_pay");
		}
		complex.buildRadius = settings.enlargedRadius();
		return Optional.empty();
	}

	public static Optional<String> remove(CivWorldState state, Village complex) {
		Optional<Village> parent = Claims.payer(state, complex).filter(payer -> isComplex(complex));
		if (parent.isEmpty()) {
			return Optional.of("civilizations.complex.no_town");
		}
		if (complex.buildings.stream().anyMatch(b -> RailRules.stationBusy(state.rail, complex.id, b.id()))) {
			return Optional.of("civilizations.complex.train_here");
		}
		Relocation.moveEverybody(state, complex, parent.get());
		moveStock(complex, parent.get());
		state.military.records.craftOrders.removeIf(order -> order.villageId() == complex.id);
		state.rail.edges.stream().filter(edge -> edge.ownerVillageId == complex.id)
			.forEach(edge -> edge.ownerVillageId = parent.get().id);
		state.rail.trains.stream().filter(train -> train.villageId == complex.id)
			.forEach(train -> train.villageId = parent.get().id);
		state.flags.removeIf(flag -> flag.villageId() == complex.id);
		Kingdoms.removeVillage(state, complex);
		Removals.dropSettled(state);
		Armies.removeDeadLinks(state);
		return Optional.empty();
	}

	private static void moveStock(Village complex, Village parent) {
		complex.stockpile.counts().forEach((good, amount) ->
			parent.stockpile.giveBack(good, complex.stockpile.remove(good, amount)));
		parent.treasury.deposit(complex.treasury.withdrawUpTo(complex.treasury.balance()));
		parent.food += complex.food;
		complex.food = 0;
	}

	public static Village home(CivWorldState state, Village village) {
		return village.kind.has(VillageKind.Trait.HAS_CIVILIANS) ? village : supplier(state, village).orElse(village);
	}

	public static boolean gather(CivWorldState state, Village village, Map<String, Integer> goods, int count) {
		Village parent = home(state, village);
		boolean enough = goods.entrySet().stream().allMatch(good -> village.stockpile.count(good.getKey())
			+ (parent == village ? 0 : parent.stockpile.count(good.getKey())) >= (long) good.getValue() * count);
		if (enough && parent != village) {
			goods.forEach((good, amount) -> village.stockpile.giveBack(good, parent.stockpile.remove(good,
				Math.max(0, (long) amount * count - village.stockpile.count(good)))));
		}
		return enough;
	}
}
