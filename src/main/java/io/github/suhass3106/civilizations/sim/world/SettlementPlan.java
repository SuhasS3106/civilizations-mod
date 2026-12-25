package io.github.suhass3106.civilizations.sim.world;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public record SettlementPlan(SettlementSite site, Pos bell, Street square, List<Street> streets, List<Plot> plots,
		List<WallPart> wall, List<Plant> plants, List<Exit> exits, List<Pos> lamps) {
	public record Street(int minX, int minZ, int maxX, int maxZ, boolean main) {
		boolean contains(int x, int z) {
			return x >= minX && x <= maxX && z >= minZ && z <= maxZ;
		}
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
		lamps = List.copyOf(lamps);
	}

	public SettlementPlan(SettlementSite site, Pos bell, Street square, List<Street> streets, List<Plot> plots,
			List<WallPart> wall, List<Plant> plants, List<Exit> exits) {
		this(site, bell, square, streets, plots, wall, plants, exits, List.of());
	}

	public Set<Pos> wallColumns(TemplateShapes shapes) {
		return wall.stream()
			.flatMap(part -> shapes.get(part.templateId(), part.rotation()).at(part.origin()).footprint().stream())
			.map(pos -> new Pos(pos.x(), 0, pos.z()))
			.collect(Collectors.toSet());
	}

	public SettlementPlan withConnectedExits(Set<CardinalDir> connected) {
		if (connected.isEmpty()) {
			return this;
		}
		int mainHalf = StreetGrid.mainHalf(site.capital());
		int squareHalf = (square.maxX() - square.minX()) / 2;
		List<Street> updatedStreets = new ArrayList<>(streets);
		List<Street> addedOrExtended = new ArrayList<>();
		for (CardinalDir dir : connected) {
			Exit exit = exits.stream().filter(e -> e.dx() == dir.dx() && e.dz() == dir.dz()).findFirst().orElse(null);
			if (exit == null) {
				continue;
			}
			int half = Math.abs(exit.x() - site.x()) + Math.abs(exit.z() - site.z());
			Area area = Area.frame(dir, squareHalf + 1, half, -mainHalf, mainHalf).shifted(site.x(), site.z());
			Street full = new Street(area.minX(), area.minZ(), area.maxX(), area.maxZ(), true);
			addedOrExtended.add(full);
			int existing = findMainIndex(updatedStreets, dir);
			if (existing >= 0) {
				updatedStreets.set(existing, full);
			} else {
				updatedStreets.add(full);
			}
		}
		List<Plant> filteredPlants = plants.stream()
			.filter(p -> addedOrExtended.stream().noneMatch(s -> s.contains(p.pos().x(), p.pos().z())))
			.toList();
		List<Pos> filteredLamps = lamps.stream()
			.filter(l -> addedOrExtended.stream().noneMatch(s -> s.contains(l.x(), l.z())))
			.toList();
		return new SettlementPlan(site, bell, square, updatedStreets, plots, wall, filteredPlants, exits, filteredLamps);
	}

	private int findMainIndex(List<Street> list, CardinalDir dir) {
		for (int i = 0; i < list.size(); i++) {
			Street s = list.get(i);
			if (!s.main()) {
				continue;
			}
			double dx = (s.minX() + s.maxX()) / 2.0 - site.x();
			double dz = (s.minZ() + s.maxZ()) / 2.0 - site.z();
			if (dx * dir.dx() + dz * dir.dz() > 0 && Math.abs(dx * dir.dz() - dz * dir.dx()) <= 1.0) {
				return i;
			}
		}
		return -1;
	}
}
