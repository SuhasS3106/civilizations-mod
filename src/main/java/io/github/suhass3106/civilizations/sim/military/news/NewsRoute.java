package io.github.suhass3106.civilizations.sim.military.news;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.economy.Link;
import io.github.suhass3106.civilizations.sim.economy.LinkKind;
import io.github.suhass3106.civilizations.sim.economy.LinkState;
import io.github.suhass3106.civilizations.sim.military.march.March;
import io.github.suhass3106.civilizations.sim.military.march.March.Leg;
import io.github.suhass3106.civilizations.sim.military.march.MarchCosts;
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
		return from.flatMap(village -> link(state, village, end))
			.map(link -> along(link, from.get(), start, end))
			.orElseGet(() -> March.straight(start, end, MarchCosts.OPEN));
	}

	private static Optional<Link> link(CivWorldState state, Village from, Vec3d end) {
		return state.links.stream()
			.filter(link -> link.state == LinkState.WORKING)
			.filter(link -> link.fromVillageId == from.id || link.toVillageId == from.id)
			.filter(link -> isAt(state, link.fromVillageId == from.id ? link.toVillageId : link.fromVillageId, end))
			.max(Comparator.comparingDouble(NewsRoute::speed));
	}

	private static boolean isAt(CivWorldState state, int villageId, Vec3d place) {
		return state.villages.stream().anyMatch(village -> village.id == villageId
			&& middle(village).subtract(place).horizontalLength() <= Math.max(SAME_PLACE, village.buildRadius));
	}

	private static double speed(Link link) {
		return link.kind == LinkKind.ROAD ? MarchCosts.ROAD : TRAIN;
	}

	private static March along(Link link, Village from, Vec3d start, Vec3d end) {
		List<Pos> path = link.fromVillageId == from.id ? link.path : link.path.reversed();
		List<Leg> legs = new ArrayList<>();
		path.forEach(pos -> legs.add(new Leg(new Vec3d(pos.x(), pos.y(), pos.z()), speed(link))));
		legs.add(new Leg(end, speed(link)));
		return new March(start, legs, 0);
	}

	public static Vec3d middle(Village village) {
		return new Vec3d(village.centre.x(), village.centre.y(), village.centre.z());
	}
}
