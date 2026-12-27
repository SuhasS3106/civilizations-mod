package io.github.suhass3106.civilizations.sim.military.march;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.military.craft.SeaRoute;
import io.github.suhass3106.civilizations.sim.military.craft.SeaRoute.Beach;
import io.github.suhass3106.civilizations.sim.military.craft.SeaRoute.Cell;
import io.github.suhass3106.civilizations.sim.military.march.March.Leg;
import io.github.suhass3106.civilizations.sim.military.march.March.Way;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.world.WorldSampler;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

public final class SeaMarch {
	private static final int NEAR_THE_SHIP = 96;
	private static final int NEAR_THE_TARGET = 384;
	private static final int BEACHES = 8;
	private static final int PLACES_TO_TURN = 2;

	private SeaMarch() {
	}

	public static Optional<March> find(WorldSampler sampler, MarchCosts costs, Vec3d from, Vec3d ship, int depth,
			Vec3d target) {
		for (Beach home : SeaRoute.beaches(sampler, pos(ship), depth, NEAR_THE_SHIP, BEACHES)) {
			Optional<March> walk = MarchRoute.find(sampler, costs, from, place(home.shore()));
			Optional<March> march = walk.flatMap(first -> cross(sampler, costs, first, home, ship, depth, target));
			if (march.isPresent()) {
				return march;
			}
		}
		return Optional.empty();
	}

	public static Optional<March> around(WorldSampler sampler, March march, int depth, Set<Cell> blocked) {
		List<Vec3d> route = march.shipRoute();
		for (int sailed = 1; sailed <= Math.min(PLACES_TO_TURN, route.size() - 1); sailed++) {
			List<Vec3d> before = route.subList(0, sailed);
			Optional<List<Pos>> sea = SeaRoute.find(sampler, pos(before.getLast()), pos(route.getLast()), depth, blocked);
			if (sea.isPresent()) {
				Stream<Vec3d> after = sea.get().stream().skip(1).map(SeaMarch::place);
				return Optional.of(march.withShipRoute(Stream.concat(before.stream(), after).toList()));
			}
		}
		return Optional.empty();
	}

	public static Optional<March> aroundOrLand(WorldSampler sampler, MarchCosts costs, March march, int depth, Vec3d home,
			Set<Cell> blocked) {
		return around(sampler, march, depth, blocked)
			.or(() -> landWhenBlocked(sampler, costs, march.place(march.done()), depth, march.end(), home, blocked));
	}

	public static Optional<March> landWhenBlocked(WorldSampler sampler, MarchCosts costs, Vec3d shipPos, int depth,
			Vec3d target, Vec3d home, Set<Cell> blocked) {
		return landNear(sampler, costs, shipPos, depth, shipPos, target, blocked)
			.or(() -> landNear(sampler, costs, shipPos, depth, target, target, blocked))
			.or(() -> landNear(sampler, costs, shipPos, depth, home, home, blocked));
	}

	private static Optional<March> landNear(WorldSampler sampler, MarchCosts costs, Vec3d shipPos, int depth, Vec3d coast,
			Vec3d goal, Set<Cell> blocked) {
		for (Beach beach : SeaRoute.beaches(sampler, pos(coast), depth, NEAR_THE_TARGET, BEACHES)) {
			Optional<List<Pos>> sea = SeaRoute.find(sampler, pos(shipPos), beach.ship(), depth, blocked);
			Optional<March> walk = sea.flatMap(ignored -> MarchRoute.find(sampler, costs, place(beach.shore()), goal));
			if (walk.isPresent()) {
				return Optional.of(sailAndWalk(shipPos, sea.get(), beach, walk.get()));
			}
		}
		return Optional.empty();
	}

	private static March sailAndWalk(Vec3d start, List<Pos> sea, Beach beach, March walk) {
		List<Leg> legs = new ArrayList<>();
		sea.forEach(p -> legs.add(new Leg(place(p), 1, Way.SHIP)));
		legs.add(new Leg(place(beach.shore()), 1, Way.BOAT));
		legs.addAll(walk.legs());
		return new March(start, legs, 0);
	}

	static List<Pos> places(List<Vec3d> route) {
		return route.stream().map(SeaMarch::pos).toList();
	}

	private static Optional<March> cross(WorldSampler sampler, MarchCosts costs, March walk, Beach home, Vec3d ship,
			int depth, Vec3d target) {
		for (Beach away : SeaRoute.beaches(sampler, pos(target), depth, NEAR_THE_TARGET, BEACHES)) {
			Optional<March> inland = MarchRoute.find(sampler, costs, place(away.shore()), target);
			Optional<List<Pos>> sea = inland.flatMap(ignored -> SeaRoute.find(sampler, home.ship(), away.ship(), depth));
			if (sea.isPresent()) {
				Vec3d deck = new Vec3d(ship.x(), sampler.seaLevel(), ship.z());
				return Optional.of(join(walk, deck, sea.get(), away, inland.get()));
			}
		}
		return Optional.empty();
	}

	private static March join(March walk, Vec3d deck, List<Pos> sea, Beach away, March inland) {
		List<Leg> legs = new ArrayList<>(walk.legs());
		legs.add(new Leg(deck, 1, Way.BOAT));
		sea.forEach(pos -> legs.add(new Leg(place(pos), 1, Way.SHIP)));
		legs.add(new Leg(place(away.shore()), 1, Way.BOAT));
		legs.addAll(inland.legs());
		return new March(walk.start(), legs, 0);
	}

	private static Pos pos(Vec3d place) {
		return new Pos((int) Math.floor(place.x()), (int) Math.floor(place.y()), (int) Math.floor(place.z()));
	}

	private static Vec3d place(Pos pos) {
		return new Vec3d(pos.x() + 0.5, pos.y(), pos.z() + 0.5);
	}
}
