package io.github.suhass3106.civilizations.sim.world;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.Exit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class RoadPlanner {
	public static final int FREE_BORDER = 80;

	private static final int EXIT_PAIRS = 4;
	private static final int NODE_STRIDE = 3;
	private static final int STRAIGHT = 8;

	private final List<SettlementPlan> settlements;
	private final WorldSampler sampler;
	private final List<GroundPad> pads;
	private final RoadRoute route;
	private final Set<Exit> used = new HashSet<>();

	private record Link(SettlementPlan from, SettlementPlan to) {
		double distance() {
			return Math.hypot(from.site().x() - to.site().x(), from.site().z() - to.site().z());
		}
	}

	private record ExitPair(Exit from, Exit to) {
		double distance() {
			return Math.hypot(from.x() - to.x(), from.z() - to.z());
		}
	}

	private RoadPlanner(List<SettlementPlan> settlements, WorldSampler sampler) {
		this.settlements = settlements;
		this.sampler = sampler;
		this.pads = settlements.stream().map(plan -> plan.site().pad()).toList();
		this.route = new RoadRoute(settlements.getFirst().site().key(), pads, sampler);
	}

	public static List<RoadPlan> plan(List<SettlementPlan> settlements, WorldSampler sampler) {
		return settlements.size() < 2 ? List.of() : new RoadPlanner(settlements, sampler).connect();
	}

	private List<RoadPlan> connect() {
		Map<SiteKey, SiteKey> groups = new HashMap<>();
		settlements.forEach(plan -> groups.put(plan.site().key(), plan.site().key()));
		List<RoadPlan> roads = new ArrayList<>();
		for (Link link : links()) {
			SiteKey from = groups.get(link.from().site().key());
			SiteKey to = groups.get(link.to().site().key());
			if (!from.equals(to)) {
				road(link).ifPresent(road -> {
					roads.add(road);
					groups.replaceAll((key, group) -> group.equals(to) ? from : group);
				});
			}
		}
		return roads;
	}

	private List<Link> links() {
		List<Link> links = new ArrayList<>();
		for (int i = 0; i < settlements.size(); i++) {
			for (int j = i + 1; j < settlements.size(); j++) {
				links.add(new Link(settlements.get(i), settlements.get(j)));
			}
		}
		links.sort(Comparator.comparingDouble(Link::distance));
		return links;
	}

	private Optional<RoadPlan> road(Link link) {
		List<ExitPair> pairs = link.from().exits().stream()
			.flatMap(from -> link.to().exits().stream().map(to -> new ExitPair(from, to)))
			.filter(pair -> !used.contains(pair.from()) && !used.contains(pair.to()))
			.sorted(Comparator.comparingDouble(ExitPair::distance)).limit(EXIT_PAIRS).toList();
		for (ExitPair pair : pairs) {
			Optional<RoadPlan> road = route.find(pair.from(), pair.to()).flatMap(nodes ->
				RoadLine.build(link.from().site(), link.to().site(), corners(pair, nodes), pads, sampler));
			if (road.isPresent()) {
				used.add(pair.from());
				used.add(pair.to());
				route.closeNear(road.get().line());
				return road;
			}
		}
		return Optional.empty();
	}

	private static List<Pos> corners(ExitPair pair, List<Pos> nodes) {
		List<Pos> corners = new ArrayList<>();
		corners.add(new Pos(pair.from().x(), 0, pair.from().z()));
		corners.add(before(pair.from()));
		for (int i = 0; i < nodes.size() - 1; i += NODE_STRIDE) {
			corners.add(nodes.get(i));
		}
		corners.add(nodes.getLast());
		corners.add(before(pair.to()));
		corners.add(new Pos(pair.to().x(), 0, pair.to().z()));
		return corners;
	}

	private static Pos before(Exit exit) {
		return new Pos(exit.x() + exit.dx() * STRAIGHT, 0, exit.z() + exit.dz() * STRAIGHT);
	}
}
