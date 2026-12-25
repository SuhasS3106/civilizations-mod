package io.github.suhass3106.civilizations.sim.military.portal;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.march.March;
import io.github.suhass3106.civilizations.sim.military.march.March.Leg;
import io.github.suhass3106.civilizations.sim.military.march.MarchCosts;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.research.Research;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.stream.Stream;

public record Passage(int linkId, Vec3d entrance, List<Vec3d> road, Vec3d exit) {
	public Passage {
		road = List.copyOf(road);
	}

	public static Optional<Passage> best(CivWorldState state, int kingdomId, String topic, Vec3d from, Vec3d to) {
		if (Kingdoms.byId(state, kingdomId).filter(kingdom -> Research.has(state, kingdom, topic)).isEmpty()) {
			return Optional.empty();
		}
		return state.military.portalLinks.stream()
			.filter(link -> link.kingdomId == kingdomId && link.isOpen())
			.flatMap(link -> Stream.of(forwards(link), forwards(link).reversed()))
			.min(Comparator.comparingDouble(passage -> passage.march(from, to).time()));
	}

	private static Passage forwards(PortalLink link) {
		NetherRoad road = link.road();
		return new Passage(link.id, place(link.firstPortal), List.of(road.firstPlace(), road.bendPlace(), road.secondPlace()),
			place(link.secondPortal));
	}

	private static Vec3d place(Pos portal) {
		return new Vec3d(portal.x() + 0.5, portal.y(), portal.z() + 0.5);
	}

	private Passage reversed() {
		return new Passage(linkId, exit, road.reversed(), entrance);
	}

	private March march(Vec3d from, Vec3d to) {
		return join(March.straight(from, entrance, MarchCosts.OPEN), March.straight(exit, to, MarchCosts.OPEN));
	}

	private March join(March before, March after) {
		List<Leg> legs = new ArrayList<>(before.legs());
		legs.add(Leg.portal(road.getFirst(), linkId));
		road.subList(1, road.size()).forEach(place -> legs.add(new Leg(place, MarchCosts.ROAD)));
		legs.add(Leg.portal(exit, linkId));
		legs.addAll(after.legs());
		return new March(before.start(), legs, 0);
	}

	public static Optional<March> fastest(Optional<Passage> passage, Vec3d from, Vec3d to,
			BiFunction<Vec3d, Vec3d, Optional<March>> land) {
		Optional<March> through = passage.flatMap(p -> land.apply(from, p.entrance)
			.flatMap(before -> land.apply(p.exit, to).map(after -> p.join(before, after))));
		return Stream.concat(land.apply(from, to).stream(), through.stream())
			.min(Comparator.comparingDouble(March::time));
	}
}
