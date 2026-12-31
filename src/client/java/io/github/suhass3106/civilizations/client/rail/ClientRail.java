package io.github.suhass3106.civilizations.client.rail;

import io.github.suhass3106.civilizations.network.RailSyncPayload;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.RailTrack;
import java.util.List;

public final class ClientRail {
	private final RailNetwork network = new RailNetwork();
	private long version;

	public void apply(RailSyncPayload payload) {
		if (payload.full()) {
			network.edges.clear();
		}
		network.edges.removeIf(edge -> payload.removed().contains(edge.id)
			|| payload.edges().stream().anyMatch(view -> view.id() == edge.id));
		payload.edges().forEach(view -> network.edges.add(view.edge()));
		version++;
	}

	public void clear() {
		network.edges.clear();
		version++;
	}

	public List<RailEdge> edges() {
		return network.edges;
	}

	public RailTrack track() {
		return RailTrack.of(network);
	}

	public long version() {
		return version;
	}
}
