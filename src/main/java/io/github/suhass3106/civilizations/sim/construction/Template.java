package io.github.suhass3106.civilizations.sim.construction;

import io.github.suhass3106.civilizations.sim.Pos;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public record Template(String id, Map<Pos, String> blocks, Set<Pos> footprint, Pos entrance, Optional<Pos> ledger) {
	public Template {
		blocks = Map.copyOf(blocks);
		footprint = Set.copyOf(footprint);
	}

	public PlacedTemplate at(Pos origin) {
		Map<Pos, String> placedBlocks = new HashMap<>();
		blocks.forEach((p, block) -> placedBlocks.put(shift(p, origin), block));
		Set<Pos> placedFootprint = new HashSet<>();
		footprint.forEach(p -> placedFootprint.add(shift(p, origin)));
		return new PlacedTemplate(placedBlocks, placedFootprint, shift(entrance, origin), ledger.map(p -> shift(p, origin)));
	}

	private static Pos shift(Pos p, Pos origin) {
		return p.offset(origin.x(), origin.y(), origin.z());
	}
}
