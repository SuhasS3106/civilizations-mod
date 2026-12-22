package io.github.suhass3106.civilizations.ui.view;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Pos;
import java.util.Collection;
import java.util.List;

public final class Outlines {
	private Outlines() {
	}

	public static ViewPart.Outline of(Building building, boolean site) {
		return of(building.id(), building.definitionId(), building.origin(), building.footprint(), site);
	}

	public static ViewPart.Outline of(int id, String definitionId, Pos origin, Collection<Pos> footprint, boolean site) {
		Collection<Pos> columns = footprint.isEmpty() ? List.of(origin) : footprint;
		int minX = Integer.MAX_VALUE;
		int minZ = Integer.MAX_VALUE;
		int maxX = Integer.MIN_VALUE;
		int maxZ = Integer.MIN_VALUE;
		for (Pos p : columns) {
			minX = Math.min(minX, p.x());
			minZ = Math.min(minZ, p.z());
			maxX = Math.max(maxX, p.x());
			maxZ = Math.max(maxZ, p.z());
		}
		return new ViewPart.Outline(id, definitionId, minX, minZ, maxX, maxZ, site);
	}
}
