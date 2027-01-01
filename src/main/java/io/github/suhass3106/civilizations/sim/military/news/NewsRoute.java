package io.github.suhass3106.civilizations.sim.military.news;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.economy.Link;
import io.github.suhass3106.civilizations.sim.economy.LinkKind;
import io.github.suhass3106.civilizations.sim.economy.LinkState;
import io.github.suhass3106.civilizations.sim.military.march.March;
import io.github.suhass3106.civilizations.sim.military.march.March.Leg;
import io.github.suhass3106.civilizations.sim.military.march.MarchCosts;
import io.github.suhass3106.civilizations.sim.rail.RailPaths;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class NewsRoute {
	public static final double TRAIN = 3;
	private static final double SAME_PLACE = 48;

	private NewsRoute() {
	}

	public static March find(CivWorldState state, Optional<Village> from, Vec3d start, Vec3d end) {
		March ground = from.flatMap(village -> link(state, village, end))
			.map(link -> along(link, from.get(), start, end))
			.orElseGet(() -> March.straight(start, end, MarchCosts.OPEN));
		if (from.isEmpty() || state.rail.nodes.isEmpty()) {
			return ground;
		}
		return state.villages.stream().filter(town -> town != from.get() && isAt(town, end))
			.flatMap(town -> RailPaths.find(state.rail, from.get().id, town.id).stream())
			.map(path -> {
				List<Leg> legs = new ArrayList<>();
				List<Integer> stops = path.villages(state.rail);
				for (int i = 1; i < stops.size() - 1; i++) {
					Villages.byId(state, stops.get(i)).ifPresent(v -> legs.add(new Leg(middle(v), TRAIN)));
				}
				legs.add(new Leg(end, TRAIN));
				return new March(start, legs, 0);
			})
			.filter(route -> route.time() < ground.time()).min(Comparator.comparingDouble(March::time)).orElse(ground);
	}

	private static Optional<Link> link(CivWorldState state, Village from, Vec3d end) {
		return state.links.stream()
			.filter(link -> link.state == LinkState.WORKING && link.kind == LinkKind.ROAD)
			.filter(link -> link.fromVillageId == from.id || link.toVillageId == from.id)
			.filter(link -> Villages.byId(state, link.fromVillageId == from.id ? link.toVillageId : link.fromVillageId)
				.filter(town -> isAt(town, end)).isPresent()).findFirst();
	}

	private static boolean isAt(Village village, Vec3d place) {
		return middle(village).horizontalDistance(place) <= Math.max(SAME_PLACE, village.buildRadius);
	}

	private static March along(Link link, Village from, Vec3d start, Vec3d end) {
		List<Pos> path = link.fromVillageId == from.id ? link.path : link.path.reversed();
		List<Leg> legs = new ArrayList<>();
		path.forEach(pos -> legs.add(new Leg(new Vec3d(pos.x(), pos.y(), pos.z()), MarchCosts.ROAD)));
		legs.add(new Leg(end, MarchCosts.ROAD));
		return new March(start, legs, 0);
	}

	public static Vec3d middle(Village village) {
		return new Vec3d(village.centre.x(), village.centre.y(), village.centre.z());
	}
}
