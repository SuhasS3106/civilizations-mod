package io.github.suhass3106.civilizations.sim.rail.plan;

import java.util.List;

public sealed interface SearchResult permits SearchResult.Found, SearchResult.NotFound {
	record Found(List<Waypoint> path) implements SearchResult {
	}

	record NotFound(String reason) implements SearchResult {
	}
}
