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
import io.github.suhass3106.civilizations.sim.kingdom.war.Sieges;
import io.github.suhass3106.civilizations.sim.rail.train.TrainCargo;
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
