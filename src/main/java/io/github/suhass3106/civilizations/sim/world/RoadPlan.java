package io.github.suhass3106.civilizations.sim.world;

import java.util.List;

public record RoadPlan(SiteKey from, SiteKey to, List<RoadColumn> line, List<RoadColumn> columns) {
	public enum Part {
		PATH,
		DECK,
		RAIL,
		PILLAR
	}

	public record RoadColumn(int x, int z, int y, Part part) {
		public boolean bridge() {
			return part != Part.PATH;
		}
	}

	public RoadPlan {
		line = List.copyOf(line);
		columns = List.copyOf(columns);
	}
}
