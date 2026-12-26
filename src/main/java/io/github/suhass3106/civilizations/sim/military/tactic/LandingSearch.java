package io.github.suhass3106.civilizations.sim.military.tactic;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.war.VictoryChance;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.military.craft.SeaRoute;
import io.github.suhass3106.civilizations.sim.military.craft.Voyages;
import io.github.suhass3106.civilizations.sim.military.march.March;
import io.github.suhass3106.civilizations.sim.military.march.MarchCosts;
import io.github.suhass3106.civilizations.sim.military.march.MarchRoute;
import io.github.suhass3106.civilizations.sim.military.tactic.Landing.Beach;
import io.github.suhass3106.civilizations.sim.military.tactic.Landing.Phase;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.world.WorldSampler;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public record LandingSearch(int villageId, Vec3d target, Vec3d from, Vec3d deck, int depth, MarchCosts costs,
		double strength, ShoreThreats threats, long tick) {
	private static final int NEAR_THE_SHIP = 96;
	private static final int NEAR_THE_TARGET = 384;
	private static final int HOME_BEACHES = 4;
	private static final int CANDIDATES = 64;
	private static final int MOST_TRIES = 8;
	private static final double APART = 64;
	private static final double OF_THE_DISTANCE = 0.3;

	private record Candidate(SeaRoute.Beach beach, double score) {
	}

	public static Optional<LandingSearch> of(CivWorldState state, MilitaryCatalog catalog, int armyId, Village target) {
		Optional<Army> army = Armies.byId(state, armyId);
		Optional<Vec3d> from = army.flatMap(a ->
			Battles.middle(a.squads.stream().flatMap(squad -> squad.members.stream()).toList()));
		if (from.isEmpty() || !(Voyages.prepare(state, catalog, army.get()) instanceof Voyages.Ready fleet)) {
			return Optional.empty();
		}
		Vec3d town = new Vec3d(target.centre.x(), target.centre.y(), target.centre.z());
		return Optional.of(new LandingSearch(target.id, town, from.get(), fleet.place(), fleet.depth(),
			MarchCosts.of(state), VictoryChance.strength(state, catalog, army.get()),
			ShoreThreats.known(state, catalog, army.get().kingdomId), state.lastTick));
	}

	public Optional<Landing> find(WorldSampler sampler) {
		List<Candidate> candidates = SeaRoute.beaches(sampler, pos(target), depth, NEAR_THE_TARGET, CANDIDATES).stream()
			.map(beach -> new Candidate(beach, score(place(beach.ship()), place(beach.shore()))))
			.sorted(Comparator.comparingDouble((Candidate candidate) -> -candidate.score)
				.thenComparingInt(candidate -> candidate.beach.shore().x())
				.thenComparingInt(candidate -> candidate.beach.shore().z())).toList();
		if (candidates.isEmpty()) {
			return Optional.empty();
		}
		for (SeaRoute.Beach home : SeaRoute.beaches(sampler, pos(deck), depth, NEAR_THE_SHIP, HOME_BEACHES)) {
			Optional<March> walk = MarchRoute.find(sampler, costs, from, place(home.shore()));
			List<Beach> beaches = walk.isEmpty() ? List.of() : reachable(sampler, home.ship(), candidates);
			if (!beaches.isEmpty()) {
				return Optional.of(new Landing(villageId, Phase.SCOUT, tick, walk.get(),
					new Vec3d(deck.x(), sampler.seaLevel(), deck.z()), beaches, 0));
			}
		}
		return Optional.empty();
	}

	private List<Beach> reachable(WorldSampler sampler, Pos start, List<Candidate> candidates) {
		List<Beach> found = new ArrayList<>();
		Pos from = start;
		int tries = 0;
		for (Candidate candidate : candidates) {
			Vec3d shore = place(candidate.beach.shore());
			if (found.stream().anyMatch(beach -> beach.shore().subtract(shore).horizontalLength() < APART)) {
				continue;
			}
			if (found.size() == Landing.MOST_BEACHES || tries++ == MOST_TRIES) {
				break;
			}
			boolean leadsInland = MarchRoute.find(sampler, costs, shore, target).isPresent();
			Optional<List<Pos>> sea = leadsInland ? SeaRoute.find(sampler, from, candidate.beach.ship(), depth)
				: Optional.empty();
			if (sea.isPresent()) {
				found.add(new Beach(place(candidate.beach.ship()), shore, candidate.score,
					sea.get().stream().map(LandingSearch::place).toList()));
				from = candidate.beach.ship();
			}
		}
		return found;
	}

	private double score(Vec3d ship, Vec3d shore) {
		double away = shore.subtract(target).horizontalLength() / NEAR_THE_TARGET;
		return threats.score(ship, shore, strength) - OF_THE_DISTANCE * away;
	}

	private static Pos pos(Vec3d place) {
		return new Pos((int) Math.floor(place.x()), (int) Math.floor(place.y()), (int) Math.floor(place.z()));
	}

	private static Vec3d place(Pos pos) {
		return new Vec3d(pos.x() + 0.5, pos.y(), pos.z() + 0.5);
	}
}
