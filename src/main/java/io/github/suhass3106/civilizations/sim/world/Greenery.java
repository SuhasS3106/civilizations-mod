package io.github.suhass3106.civilizations.sim.world;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.world.SettlementLayout.Placed;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.PlantKind;
import io.github.suhass3106.civilizations.sim.world.StreetGrid.Kind;
import io.github.suhass3106.civilizations.sim.world.StreetGrid.Line;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.SplittableRandom;

final class Greenery {
	private static final int TREE_SPACING = 7;
	private static final int TREE_FROM_STREET = 2;
	private static final int TREE_CLEARANCE = 3;
	private static final int SQUARE_SPACING = 3;
	private static final int PARK_TREE_INSET = 3;
	private static final int PARK_FLOWERS = 10;
	private static final int GARDEN_TRIES = 8;

	private final SettlementLayout layout;
	private final SplittableRandom random;
	private final Map<Pos, PlantKind> plants = new LinkedHashMap<>();

	private Greenery(SettlementLayout layout, SplittableRandom random) {
		this.layout = layout;
		this.random = random;
	}

	static Map<Pos, PlantKind> plants(SettlementLayout layout, SplittableRandom random) {
		Greenery greenery = new Greenery(layout, random);
		greenery.plantSquare();
		layout.lines().stream().filter(line -> line.kind() == Kind.MAIN).forEach(greenery::plantRows);
		layout.placed().stream().filter(Placed::park).forEach(greenery::plantPark);
		layout.placed().stream().filter(p -> p.definitionId().equals(Building.HOUSE)).forEach(greenery::plantGarden);
		return greenery.plants;
	}

	private void plantSquare() {
		int edge = layout.square().maxX() + 1;
		for (CardinalDir out : CardinalDir.values()) {
			plant(Area.frame(out, edge, edge, edge, edge), PlantKind.TREE);
			for (int side = SQUARE_SPACING - edge; side < edge; side += SQUARE_SPACING) {
				plant(Area.frame(out, edge, edge, side, side), smallPlant());
			}
		}
	}

	private void plantRows(Line street) {
		int side = StreetGrid.MAIN_HALF + TREE_FROM_STREET;
		for (int distance = street.from() + TREE_CLEARANCE; distance <= street.to(); distance += TREE_SPACING) {
			plant(Area.frame(street.out(), distance, distance, side, side), PlantKind.TREE);
			plant(Area.frame(street.out(), distance, distance, -side, -side), PlantKind.TREE);
		}
	}

	private void plantPark(Placed park) {
		Area trees = park.area().grown(-PARK_TREE_INSET);
		plant(trees.minX(), trees.minZ(), PlantKind.TREE);
		plant(trees.minX(), trees.maxZ(), PlantKind.TREE);
		plant(trees.maxX(), trees.minZ(), PlantKind.TREE);
		plant(trees.maxX(), trees.maxZ(), PlantKind.TREE);
		for (int i = 0; i < PARK_FLOWERS; i++) {
			plantInside(park.area(), smallPlant());
		}
	}

	private void plantGarden(Placed house) {
		if (random.nextBoolean()) {
			return;
		}
		PlantKind kind = smallPlant();
		for (int i = 0; i < GARDEN_TRIES; i++) {
			if (plantInside(house.area().grown(1), kind)) {
				return;
			}
		}
	}

	private PlantKind smallPlant() {
		return random.nextInt(3) == 0 ? PlantKind.BUSH : PlantKind.FLOWER;
	}

	private boolean plantInside(Area area, PlantKind kind) {
		return plant(random.nextInt(area.minX(), area.maxX() + 1), random.nextInt(area.minZ(), area.maxZ() + 1), kind);
	}

	private void plant(Area column, PlantKind kind) {
		plant(column.minX(), column.minZ(), kind);
	}

	private boolean plant(int x, int z, PlantKind kind) {
		if (!free(x, z) || kind == PlantKind.TREE && !hasRoomForTree(x, z)) {
			return false;
		}
		return plants.putIfAbsent(new Pos(x, 1, z), kind) == null;
	}

	private boolean free(int x, int z) {
		return layout.whole().contains(x, z)
			&& !layout.square().contains(x, z)
			&& layout.lines().stream().noneMatch(line -> line.area().contains(x, z))
			&& layout.blocked().stream().noneMatch(area -> area.contains(x, z))
			&& layout.placed().stream().noneMatch(p -> !p.park() && p.area().contains(x, z));
	}

	private boolean hasRoomForTree(int x, int z) {
		return layout.lines().stream().noneMatch(line ->
				line.area().grown(line.kind() == Kind.SIDE ? TREE_CLEARANCE : 1).contains(x, z))
			&& layout.blocked().stream().noneMatch(area -> area.grown(1).contains(x, z))
			&& layout.placed().stream().noneMatch(p -> !p.park() && p.area().grown(TREE_CLEARANCE).contains(x, z));
	}
}
