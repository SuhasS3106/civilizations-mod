package io.github.suhass3106.civilizations.sim.military.tactic;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.military.march.March;
import io.github.suhass3106.civilizations.sim.military.march.March.Leg;
import io.github.suhass3106.civilizations.sim.military.march.March.Way;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.world.WorldSampler;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public record Landing(int villageId, Phase phase, long sinceTick, March walk, Vec3d deck, List<Beach> beaches,
		int current) {
	public static final int MOST_BEACHES = 3;
	public static final double STORES_OF_THE_SHIPS = 3;

	public enum Phase {
		SCOUT,
		BOMBARD,
		LAND,
		UNLOAD,
		CAMP,
		BACK
	}

	public record Beach(Vec3d ship, Vec3d shore, double score, List<Vec3d> route) {
		public Beach {
			route = List.copyOf(route);
		}
	}

	public Landing {
		beaches = List.copyOf(beaches);
	}

	public static Optional<Landing> plan(CivWorldState state, MilitaryCatalog catalog, WorldSampler sampler, int armyId,
			Village target) {
		return LandingSearch.of(state, catalog, armyId, target).flatMap(search -> search.find(sampler));
	}

	public Beach beach() {
		return beaches.get(current);
	}

	public Landing with(Phase next, long tick) {
		return new Landing(villageId, next, tick, walk, deck, beaches, current);
	}

	public Optional<Landing> nextBeach(long tick) {
		return current + 1 < beaches.size()
			? Optional.of(new Landing(villageId, Phase.SCOUT, tick, walk, deck, beaches, current + 1)) : Optional.empty();
	}

	public boolean staysAtSea() {
		return phase == Phase.SCOUT || phase == Phase.BOMBARD;
	}

	public boolean isAshore() {
		return phase == Phase.UNLOAD || phase == Phase.CAMP;
	}

	March wayThere() {
		List<Leg> legs = new ArrayList<>(walk.legs());
		legs.add(new Leg(deck, 1, Way.BOAT));
		sail(legs, beach().route());
		legs.add(new Leg(beach().shore(), 1, Way.BOAT));
		return new March(walk.start(), legs, 0);
	}

	March wayFromTheLastBeach(Vec3d from) {
		List<Leg> legs = new ArrayList<>();
		legs.add(new Leg(beaches.get(current - 1).ship(), 1, Way.BOAT));
		sail(legs, beach().route());
		legs.add(new Leg(beach().shore(), 1, Way.BOAT));
		return new March(from, legs, 0);
	}

	March wayToTheShips(March toTheShore) {
		List<Leg> legs = new ArrayList<>(toTheShore.legs());
		legs.add(new Leg(beach().ship(), 1, Way.BOAT));
		legs.addAll(wayHome(beach().ship()).legs());
		return new March(toTheShore.start(), legs, 0);
	}

	March wayHome(Vec3d from) {
		List<Leg> legs = new ArrayList<>();
		for (int i = current; i >= 0; i--) {
			sail(legs, beaches.get(i).route().reversed());
		}
		legs.add(new Leg(walk.end(), 1, Way.BOAT));
		List<Leg> there = walk.legs();
		for (int i = there.size() - 1; i >= 0; i--) {
			legs.add(new Leg(i == 0 ? walk.start() : there.get(i - 1).to(), there.get(i).speed()));
		}
		return new March(from, legs, 0);
	}

	private static void sail(List<Leg> legs, List<Vec3d> route) {
		route.forEach(place -> legs.add(new Leg(place, 1, Way.SHIP)));
	}
}
