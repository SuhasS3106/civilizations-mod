package io.github.suhass3106.civilizations.sim.world;

import io.github.suhass3106.civilizations.sim.Pos;
import java.util.List;

public record SettlementPlan(SettlementSite site, Pos bell, Street square, List<Street> streets, List<Plot> plots,
		List<WallPart> wall, List<Plant> plants, List<Exit> exits) {
	public record Street(int minX, int minZ, int maxX, int maxZ, boolean main) {
	}

	public record Plot(String definitionId, int level, String templateId, Pos origin, int rotation) {
	}

	public record WallPart(String templateId, Pos origin, int rotation) {
	}

	public enum PlantKind {
		TREE,
		FLOWER,
		BUSH
	}

	public record Plant(Pos pos, PlantKind kind) {
	}

	public record Exit(int x, int z, int dx, int dz) {
	}

	public SettlementPlan {
		streets = List.copyOf(streets);
		plots = List.copyOf(plots);
		wall = List.copyOf(wall);
		plants = List.copyOf(plants);
		exits = List.copyOf(exits);
	}
}
