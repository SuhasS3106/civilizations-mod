package io.github.suhass3106.civilizations.sim.rail.train;

import io.github.suhass3106.civilizations.sim.rail.DirectedEdge;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.RouteChain;
import io.github.suhass3106.civilizations.sim.rail.train.Way.SlowPart;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class PassingSpeed {
	public static final double BESIDE_A_PLATFORM = 0.3;

	private PassingSpeed() {
	}

	static List<SlowPart> slowParts(RailNetwork network, TrainState train, RouteChain chain) {
		List<SlowPart> parts = new ArrayList<>();
		for (int part = 0; part < train.route.size() - 1; part++) {
			Optional<RailEdge> near = passedPlatform(network, train, part);
			if (near.isPresent()) {
				double middle = chain.startOf(part + 1);
				double half = RailRules.platformLength(near.get());
				parts.add(new SlowPart(middle - half, middle + half, BESIDE_A_PLATFORM));
			}
		}
		return parts;
	}

	private static Optional<RailEdge> passedPlatform(RailNetwork network, TrainState train, int part) {
		DirectedEdge first = train.route.get(part);
		DirectedEdge second = train.route.get(part + 1);
		if (first.reversed() || !second.reversed() || starts(train, first) || starts(train, second)
				|| part + 2 == train.route.size() && stops(network, train, first)) {
			return Optional.empty();
		}
		return network.edge(first.edgeId()).filter(edge -> edge.kind == EdgeKind.THROAT && !edge.passing)
			.filter(near -> RailRules.farThroat(network, near).filter(far -> far.id == second.edgeId()).isPresent());
	}

	private static boolean starts(TrainState train, DirectedEdge throat) {
		return throat.edgeId() == train.platformEdgeId;
	}

	private static boolean stops(RailNetwork network, TrainState train, DirectedEdge last) {
		return network.edge(last.edgeId())
			.filter(edge -> network.villageOf(edge.fromNode) == train.service.nextStop()).isPresent();
	}
}
