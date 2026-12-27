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

	@FunctionalInterface
	public interface Ground {
		Ground ANY = (site, template) -> Optional.of(site);

		Optional<Site> fit(Site site, Template template);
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
		return find(village, village, level, buffer, rotations, network, maxTries, villages, rail);
	}

	public static Optional<Site> find(Village village, Village funds, LevelDefinition level, int buffer,
			List<Template> rotations, Set<Pos> network, int maxTries, Collection<Village> villages, RailNetwork rail) {
		return find(village, funds, level, buffer, rotations, network, maxTries, villages, rail, Set.of());
	}

	public static Optional<Site> find(Village village, Village funds, LevelDefinition level, int buffer,
			List<Template> rotations, Set<Pos> network, int maxTries, Collection<Village> villages, RailNetwork rail,
			Set<Pos> wallColumns) {
		return find(village, funds, level, buffer, rotations, network, maxTries, villages, rail, wallColumns, Ground.ANY);
	}

	private static Optional<Site> find(Village village, Village funds, LevelDefinition level, int buffer,
			List<Template> rotations, Set<Pos> network, int maxTries, Collection<Village> villages, RailNetwork rail,
			Set<Pos> wallColumns, Ground ground) {
		Set<Pos> occupied = occupiedColumns(village, network);
		occupied.addAll(wallColumns);
		List<List<Pos>> outlines = rotations.stream().map(SiteSearch::columnsFromEntrance).toList();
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
					if (!isFree(village, side, outlines.get(rotation), occupied)) {
						continue;
					}
					Optional<Site> site = ground.fit(atTheEntrance(side.offset(0, 1, 0), rotation, template), template);
					if (site.isEmpty()) {
						continue;
					}
					if (tries++ >= maxTries) {
						return Optional.empty();
					}
					PlacedTemplate placed = site.get().placed();
					if (valid(village, funds, level, buffer, network, placed)
							&& !PlacementValidator.overlapsOtherVillage(village, villages, placed.footprint(), buffer)
							&& !RailReservations.blocked(rail, placed.footprint(), village.id, RailEdge.NONE)) {
						return site;
					}
				}
			}
		}
		return Optional.empty();
	}

	public static Optional<Site> findWithRoom(Village village, LevelDefinition level, int buffer,
			List<List<Template>> levels, Set<Pos> network, int maxTries, Collection<Village> villages, RailNetwork rail,
			Set<Pos> wallColumns) {
		return findWithRoom(village, level, buffer, levels, network, maxTries, villages, rail, wallColumns, Ground.ANY);
	}

	public static Optional<Site> findWithRoom(Village village, LevelDefinition level, int buffer,
			List<List<Template>> levels, Set<Pos> network, int maxTries, Collection<Village> villages, RailNetwork rail,
			Set<Pos> wallColumns, Ground ground) {
		for (List<Template> room : levels.reversed()) {
			Optional<Site> site = find(village, village, level, buffer, room, network, maxTries, villages, rail,
				wallColumns, ground).flatMap(largest -> firstLevelOf(largest, levels.getFirst(), ground));
			if (site.isPresent()) {
				return site;
			}
		}
		return Optional.empty();
	}

	private static Optional<Site> firstLevelOf(Site site, List<Template> rotations, Ground ground) {
		Template template = rotations.get(site.rotation());
		return ground.fit(atTheEntrance(site.placed().entrance(), site.rotation(), template), template);
	}

	private static Site atTheEntrance(Pos entrance, int rotation, Template template) {
		Pos origin = entrance.offset(-template.entrance().x(), -template.entrance().y(), -template.entrance().z());
		return new Site(origin, rotation, template.at(origin));
	}

	private static Set<Pos> occupiedColumns(Village village, Set<Pos> network) {
		Set<Pos> occupied = new HashSet<>();
		network.forEach(p -> occupied.add(column(p)));
		village.buildings.forEach(b -> b.footprint().forEach(p -> occupied.add(column(p))));
		village.constructionQueue.forEach(j -> j.target.footprint().forEach(p -> occupied.add(column(p))));
		return occupied;
	}

	private static List<Pos> columnsFromEntrance(Template template) {
		Pos entrance = template.entrance();
		return template.footprint().stream()
			.map(p -> new Pos(p.x() - entrance.x(), 0, p.z() - entrance.z()))
			.distinct()
			.toList();
	}

	private static boolean isFree(Village village, Pos entrance, List<Pos> outline, Set<Pos> occupied) {
		for (Pos offset : outline) {
			Pos column = new Pos(entrance.x() + offset.x(), 0, entrance.z() + offset.z());
			if (occupied.contains(column) || column.horizontalDistance(village.centre) > village.buildRadius) {
				return false;
			}
		}
		return true;
	}

	private static Pos column(Pos pos) {
		return new Pos(pos.x(), 0, pos.z());
	}

	private static boolean valid(Village village, Village funds, LevelDefinition level, int buffer, Set<Pos> network,
			PlacedTemplate placed) {
		return RoadNetwork.touches(placed.entrance(), network)
			&& PlacementValidator.validate(village, funds, level, placed.footprint(), placed.entrance(), network,
				buffer, false).isEmpty();
	}
}
