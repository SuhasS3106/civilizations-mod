package io.github.suhass3106.civilizations.sim.growth;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.LevelDefinition;
import io.github.suhass3106.civilizations.sim.construction.PlacedTemplate;
import io.github.suhass3106.civilizations.sim.construction.Template;
import io.github.suhass3106.civilizations.sim.placement.PlacementValidator;
import io.github.suhass3106.civilizations.sim.placement.RoadNetwork;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.RailReservations;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class SiteSearch {
	public record Site(Pos origin, int rotation, PlacedTemplate placed) {
	}

	private SiteSearch() {
	}

	public static Optional<Site> find(Village village, LevelDefinition level, int buffer, List<Template> rotations,
			Set<Pos> network, int maxTries) {
		return find(village, level, buffer, rotations, network, maxTries, List.of());
	}

	public static Optional<Site> find(Village village, LevelDefinition level, int buffer, List<Template> rotations,
			Set<Pos> network, int maxTries, Collection<Village> villages) {
		return find(village, level, buffer, rotations, network, maxTries, villages, new RailNetwork());
	}

	public static Optional<Site> find(Village village, LevelDefinition level, int buffer, List<Template> rotations,
			Set<Pos> network, int maxTries, Collection<Village> villages, RailNetwork rail) {
		Set<Pos> roadColumns = new HashSet<>();
		network.forEach(p -> roadColumns.add(new Pos(p.x(), 0, p.z())));
		List<Pos> roads = network.stream()
			.sorted(Comparator.comparingDouble((Pos p) -> p.horizontalDistance(village.centre))
				.thenComparingInt(Pos::x)
				.thenComparingInt(Pos::z)
				.thenComparingInt(Pos::y))
			.toList();
		int tries = 0;
		for (Pos road : roads) {
			for (int rotation = 0; rotation < rotations.size(); rotation++) {
				Template template = rotations.get(rotation);
				for (Pos side : road.neighbours4()) {
					if (tries++ >= maxTries) {
						return Optional.empty();
					}
					Pos entrance = side.offset(0, 1, 0);
					Pos origin = entrance.offset(-template.entrance().x(), -template.entrance().y(),
						-template.entrance().z());
					PlacedTemplate placed = template.at(origin);
					if (valid(village, level, buffer, network, roadColumns, placed)
							&& !PlacementValidator.overlapsOtherVillage(village, villages, placed.footprint(), buffer)
							&& !RailReservations.blocked(rail, placed.footprint(), village.id, RailEdge.NONE)) {
						return Optional.of(new Site(origin, rotation, placed));
					}
				}
			}
		}
		return Optional.empty();
	}

	private static boolean valid(Village village, LevelDefinition level, int buffer, Set<Pos> network,
			Set<Pos> roadColumns, PlacedTemplate placed) {
		return RoadNetwork.touches(placed.entrance(), network)
			&& placed.footprint().stream().noneMatch(p -> roadColumns.contains(new Pos(p.x(), 0, p.z())))
			&& PlacementValidator.validate(village, level, placed.footprint(), placed.entrance(), network, buffer,
				false).isEmpty();
	}
}
