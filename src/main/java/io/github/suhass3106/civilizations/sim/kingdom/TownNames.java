package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.world.ResourceLands.Resource;

public final class TownNames {
	private TownNames() {
	}

	public static String of(Resource resource) {
		return switch (resource) {
			case WOOD -> "Oakford";
			case RICH_WOOD -> "Jungleton";
			case ORE -> "Ironridge";
			case COAL -> "Coalbrook";
			case OIL -> "Blackwell";
		};
	}
}
