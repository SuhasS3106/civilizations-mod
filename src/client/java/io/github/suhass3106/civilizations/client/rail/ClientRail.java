package io.github.suhass3106.civilizations.client.rail;

import io.github.suhass3106.civilizations.network.EdgeView;
import io.github.suhass3106.civilizations.network.RailSyncPayload;
import io.github.suhass3106.civilizations.sim.rail.RailTrack;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

public final class ClientRail {
	private final Map<Integer, EdgeView> edges = new HashMap<>();
	private long version;

	public void apply(RailSyncPayload payload) {
		if (payload.full()) {
			edges.clear();
		}
		payload.edges().forEach(e -> edges.put(e.id(), e));
		payload.removed().forEach(edges::remove);
		version++;
	}

	public void clear() {
		edges.clear();
		version++;
	}

	public Collection<EdgeView> edges() {
		return edges.values();
	}

	public RailTrack track() {
		return new RailTrack(edges.values().stream().filter(edge -> edge.kind().carriesTrains(edge.status()))
			.map(EdgeView::segments).toList());
	}

	public long version() {
		return version;
	}
}
