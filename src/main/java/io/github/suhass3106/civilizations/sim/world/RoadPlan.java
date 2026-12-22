package io.github.suhass3106.civilizations.sim.world;

import java.util.List;

public record RoadPlan(SiteKey from, SiteKey to, List<RoadColumn> line, List<RoadColumn> columns) {
	public enum Part {
		PATH,
		DECK,
		RAIL,
		PILLAR,
		TUNNEL,
		TUNNEL_LAMP,
		TUNNEL_WALL
	}

	public record RoadColumn(int x, int z, int y, Part part) {
		public boolean bridge() {
			return part == Part.DECK || part == Part.RAIL || part == Part.PILLAR;
		}

		public boolean tunnel() {
			return part == Part.TUNNEL || part == Part.TUNNEL_LAMP || part == Part.TUNNEL_WALL;
		}

		public boolean shapesGround() {
			return part == Part.PATH;
		}
	}

	public RoadPlan {
		line = List.copyOf(line);
		columns = List.copyOf(columns);
	}
}
