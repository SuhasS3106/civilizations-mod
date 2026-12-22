package io.github.suhass3106.civilizations.sim.world;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.world.SettlementLayout.Placed;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.PlantKind;
import io.github.suhass3106.civilizations.sim.world.StreetGrid.Line;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.SplittableRandom;

final class Greenery {
	private static final int TREE_SPACING = 3;
	private static final int SQUARE_TREES = 3;
	private static final int SQUARE_SMALL = 8;
	private static final int PARK_TREE_INSET = 2;
	private static final int PARK_TREES = 5;
	private static final int PARK_BUSHES = 4;
	private static final int PARK_FLOWERS = 12;
	private static final int GROVE_RADIUS = 6;
	private static final int GARDEN_TRIES = 8;
	private static final int SPREAD_SAMPLES = 6;
	private static final int SPREAD_TRIES = 8;
	private static final int COPSE_RADIUS = 4;
	private static final int COPSE_ROOM = 3;
	private static final int COPSE_TRIES = 5;
	private static final double INTERIOR_AREA_PER_TREE = 130.0;
	private static final double INTERIOR_AREA_PER_BUSH = 45.0;
	private static final double INTERIOR_AREA_PER_FLOWER = 22.0;

	private final SettlementLayout layout;
	private final SplittableRandom random;
	private final GreenerySettings settings;
	private final Map<Pos, PlantKind> plants = new LinkedHashMap<>();

	private Greenery(SettlementLayout layout, SplittableRandom random, GreenerySettings settings) {
		this.layout = layout;
		this.random = random;
		this.settings = settings;
	}

	static Map<Pos, PlantKind> plants(SettlementLayout layout, SplittableRandom random) {
		return plants(layout, random, GreenerySettings.DEFAULT);
	}

	static Map<Pos, PlantKind> plants(SettlementLayout layout, SplittableRandom random, GreenerySettings settings) {
		if (!settings.enabled()) {
			return Map.of();
		}
		Greenery greenery = new Greenery(layout, random, settings);
		greenery.plantSquare();
		layout.placed().stream().filter(Placed::park).forEach(greenery::plantPark);
		layout.placed().stream().filter(p -> p.definitionId().equals(Building.HOUSE)).forEach(greenery::plantGarden);
		greenery.fillInteriorBaldSpots();
		greenery.plantOuterGroves();
		return greenery.plants;
	}

	private void plantSquare() {
		int trees = scaled(SQUARE_TREES, settings.treeDensity());
		Area ring = layout.square().grown(2);
		int planted = 0;
		for (int i = 0; i < trees * 4 && planted < trees; i++) {
			if (plantOnPerimeter(ring, PlantKind.TREE)) {
				planted++;
			}
		}
		int small = scaled(SQUARE_SMALL, (settings.bushDensity() + settings.flowerDensity()) / 2.0);
		Area border = layout.square().grown(1);
		for (int i = 0; i < small; i++) {
			smallPlant().ifPresent(kind -> plantOnPerimeter(border, kind));
		}
	}

	private boolean plantOnPerimeter(Area area, PlantKind kind) {
		int x;
		int z;
		if (random.nextBoolean()) {
			x = random.nextBoolean() ? area.minX() : area.maxX();
			z = random.nextInt(area.minZ(), area.maxZ() + 1);
		} else {
			x = random.nextInt(area.minX(), area.maxX() + 1);
			z = random.nextBoolean() ? area.minZ() : area.maxZ();
		}
		return plant(x, z, kind);
	}

	private void plantPark(Placed park) {
		int trees = scaled(PARK_TREES, settings.treeDensity());
		Area treeArea = park.area().grown(-PARK_TREE_INSET);
		int planted = 0;
		for (int i = 0; i < trees * 6 && planted < trees; i++) {
			if (plantInside(treeArea, PlantKind.TREE)) {
				planted++;
			}
		}
		int bushes = scaled(PARK_BUSHES, settings.bushDensity());
		for (int i = 0; i < bushes; i++) {
			plantInside(park.area(), PlantKind.BUSH);
		}
		int flowers = scaled(PARK_FLOWERS, settings.flowerDensity());
		for (int i = 0; i < flowers; i++) {
			plantInside(park.area(), PlantKind.FLOWER);
		}
	}

	private void plantGarden(Placed house) {
		double avg = (settings.bushDensity() + settings.flowerDensity()) / 2.0;
		if (avg <= 0 || random.nextDouble() > Math.min(1.0, 0.5 * avg)) {
			return;
		}
		int count = random.nextInt(3) == 0 ? 2 : 1;
		for (int n = 0; n < count; n++) {
			smallPlant().ifPresent(kind -> {
				for (int i = 0; i < GARDEN_TRIES; i++) {
					if (plantInside(house.area().grown(1), kind)) {
						return;
					}
				}
			});
		}
	}

	private void fillInteriorBaldSpots() {
		Area interior = layout.interior();
		int minX = interior.minX();
		int minZ = interior.minZ();
		int maxX = interior.maxX();
		int maxZ = interior.maxZ();
		int width = maxX - minX + 1;
		int depth = maxZ - minZ + 1;
		if (width <= 0 || depth <= 0) {
			return;
		}
		boolean[] freeGrid = new boolean[width * depth];
		boolean[] treeGrid = new boolean[width * depth];
		Arrays.fill(freeGrid, true);
		Arrays.fill(treeGrid, true);

		clearArea(freeGrid, minX, minZ, width, depth, layout.square());
		clearArea(treeGrid, minX, minZ, width, depth, layout.square().grown(settings.treeClearance()));
		for (Line line : layout.lines()) {
			clearArea(freeGrid, minX, minZ, width, depth, line.area());
			clearArea(treeGrid, minX, minZ, width, depth, line.area().grown(settings.treeClearance()));
		}
		int wallMargin = Math.max(1, settings.treeClearance() - 1);
		for (Area block : layout.blocked()) {
			clearArea(freeGrid, minX, minZ, width, depth, block);
			clearArea(treeGrid, minX, minZ, width, depth, block.grown(wallMargin));
		}
		for (Placed placed : layout.placed()) {
			if (!placed.park()) {
				clearArea(freeGrid, minX, minZ, width, depth, placed.area());
				clearArea(treeGrid, minX, minZ, width, depth, placed.area().grown(settings.treeClearance()));
			}
		}

		int freeArea = 0;
		int[] dist = new int[width * depth];
		Arrays.fill(dist, -1);
		Deque<Integer> queue = new ArrayDeque<>();
		for (int i = 0; i < freeGrid.length; i++) {
			if (freeGrid[i]) {
				freeArea++;
			} else {
				dist[i] = 0;
				queue.add(i);
			}
		}
		if (freeArea == 0) {
			return;
		}
		while (!queue.isEmpty()) {
			int idx = queue.poll();
			int cx = idx % width;
			int cz = idx / width;
			int nextDist = dist[idx] + 1;
			if (cx > 0 && dist[idx - 1] < 0) {
				dist[idx - 1] = nextDist;
				queue.add(idx - 1);
			}
			if (cx + 1 < width && dist[idx + 1] < 0) {
				dist[idx + 1] = nextDist;
				queue.add(idx + 1);
			}
			if (cz > 0 && dist[idx - width] < 0) {
				dist[idx - width] = nextDist;
				queue.add(idx - width);
			}
			if (cz + 1 < depth && dist[idx + width] < 0) {
				dist[idx + width] = nextDist;
				queue.add(idx + width);
			}
		}

		int targetTrees = (int) Math.round((freeArea / INTERIOR_AREA_PER_TREE) * settings.treeDensity());
		int targetBushes = (int) Math.round((freeArea / INTERIOR_AREA_PER_BUSH) * settings.bushDensity());
		int targetFlowers = (int) Math.round((freeArea / INTERIOR_AREA_PER_FLOWER) * settings.flowerDensity());

		if (targetTrees > 0) {
			List<Pos> spots = new ArrayList<>();
			Set<Pos> roomySpots = new HashSet<>();
			for (int i = 0; i < treeGrid.length; i++) {
				if (treeGrid[i]) {
					Pos spot = new Pos(minX + i % width, 1, minZ + i / width);
					spots.add(spot);
					if (dist[i] >= settings.treeClearance() + COPSE_ROOM) {
						roomySpots.add(spot);
					}
				}
			}
			spreadTrees(spots, roomySpots, targetTrees);
		}

		List<Integer> openSpots = new ArrayList<>();
		for (int i = 0; i < freeGrid.length; i++) {
			if (freeGrid[i] && dist[i] >= 2) {
				openSpots.add(i);
			}
		}
		if (openSpots.isEmpty()) {
			for (int i = 0; i < freeGrid.length; i++) {
				if (freeGrid[i]) {
					openSpots.add(i);
				}
			}
		}
		Collections.shuffle(openSpots, new Random(random.nextLong()));
		for (int placedBushes = 0, i = 0; placedBushes < targetBushes && !openSpots.isEmpty()
				&& i < openSpots.size() * 2; i++) {
			int idx = openSpots.get(i % openSpots.size());
			int x = minX + idx % width;
			int z = minZ + idx / width;
			if (plant(x, z, PlantKind.BUSH)) {
				placedBushes++;
				if (placedBushes < targetBushes && random.nextBoolean()) {
					if (plantInside(new Area(x - 2, z - 2, x + 2, z + 2), PlantKind.BUSH)) {
						placedBushes++;
					}
				}
			}
		}
		Collections.shuffle(openSpots, new Random(random.nextLong()));
		for (int placedFlowers = 0, i = 0; placedFlowers < targetFlowers && !openSpots.isEmpty()
				&& i < openSpots.size() * 2; i++) {
			int idx = openSpots.get(i % openSpots.size());
			int x = minX + idx % width;
			int z = minZ + idx / width;
			if (plant(x, z, PlantKind.FLOWER)) {
				placedFlowers++;
				Area patch = new Area(x - 2, z - 2, x + 2, z + 2);
				int extra = Math.min(random.nextInt(1, 4), targetFlowers - placedFlowers);
				for (int e = 0; e < extra; e++) {
					if (plantInside(patch, PlantKind.FLOWER)) {
						placedFlowers++;
					}
				}
			}
		}
	}

	private void spreadTrees(List<Pos> spots, Set<Pos> roomySpots, int wanted) {
		int planted = 0;
		for (int i = 0; i < wanted * SPREAD_TRIES && planted < wanted && !spots.isEmpty(); i++) {
			Pos spot = takeLoneliest(spots);
			if (!plant(spot.x(), spot.z(), PlantKind.TREE)) {
				continue;
			}
			planted++;
			if (roomySpots.contains(spot) && random.nextInt(10) < 6) {
				planted += plantCopse(spot, Math.min(random.nextInt(1, 3), wanted - planted));
			}
			plantUnderstory(spot.x(), spot.z(), COPSE_RADIUS);
		}
	}

	private Pos takeLoneliest(List<Pos> spots) {
		List<Pos> trees = plants.entrySet().stream().filter(e -> e.getValue() == PlantKind.TREE).map(Map.Entry::getKey)
			.toList();
		int best = 0;
		long bestRoom = -1;
		for (int i = 0; i < SPREAD_SAMPLES; i++) {
			int index = random.nextInt(spots.size());
			long room = roomAround(spots.get(index), trees);
			if (room > bestRoom) {
				best = index;
				bestRoom = room;
			}
		}
		Pos taken = spots.get(best);
		spots.set(best, spots.getLast());
		spots.removeLast();
		return taken;
	}

	private static long roomAround(Pos spot, List<Pos> trees) {
		long room = Long.MAX_VALUE;
		for (Pos tree : trees) {
			long dx = tree.x() - spot.x();
			long dz = tree.z() - spot.z();
			room = Math.min(room, dx * dx + dz * dz);
		}
		return room;
	}

	private int plantCopse(Pos centre, int size) {
		Area cluster = new Area(centre.x() - COPSE_RADIUS, centre.z() - COPSE_RADIUS, centre.x() + COPSE_RADIUS,
			centre.z() + COPSE_RADIUS);
		int planted = 0;
		for (int i = 0; i < size * COPSE_TRIES && planted < size; i++) {
			if (plantInside(cluster, PlantKind.TREE)) {
				planted++;
			}
		}
		return planted;
	}

	private void plantUnderstory(int cx, int cz, int radius) {
		Area area = new Area(cx - radius, cz - radius, cx + radius, cz + radius);
		int bushes = scaled(2, settings.bushDensity());
		for (int i = 0; i < bushes; i++) {
			plantInside(area, PlantKind.BUSH);
		}
		int flowers = scaled(3, settings.flowerDensity());
		for (int i = 0; i < flowers; i++) {
			plantInside(area, PlantKind.FLOWER);
		}
	}

	private static void clearArea(boolean[] grid, int minX, int minZ, int width, int depth, Area area) {
		int fromX = Math.max(area.minX(), minX) - minX;
		int toX = Math.min(area.maxX(), minX + width - 1) - minX;
		int fromZ = Math.max(area.minZ(), minZ) - minZ;
		int toZ = Math.min(area.maxZ(), minZ + depth - 1) - minZ;
		if (fromX > toX || fromZ > toZ) {
			return;
		}
		for (int z = fromZ; z <= toZ; z++) {
			int row = z * width;
			Arrays.fill(grid, row + fromX, row + toX + 1, false);
		}
	}

	private void plantOuterGroves() {
		int baseTrees = layout.placed().size() >= 25 ? 12 : 6;
		int outerTarget = treeCount() + scaled(baseTrees, settings.treeDensity());
		Area whole = layout.whole().grown(-2);
		Area interior = layout.interior();
		for (int i = 0; i < 40 && treeCount() < outerTarget; i++) {
			int cx = random.nextInt(whole.minX(), whole.maxX() + 1);
			int cz = random.nextInt(whole.minZ(), whole.maxZ() + 1);
			if (interior.contains(cx, cz) || !free(cx, cz) || !hasRoomForTree(cx, cz)) {
				continue;
			}
			Area cluster = new Area(cx - GROVE_RADIUS, cz - GROVE_RADIUS, cx + GROVE_RADIUS, cz + GROVE_RADIUS);
			int groveSize = random.nextInt(2, 5);
			int planted = 0;
			for (int attempt = 0; attempt < 12 && planted < groveSize && treeCount() < outerTarget; attempt++) {
				if (plantInside(cluster, PlantKind.TREE)) {
					planted++;
				}
			}
			plantUnderstory(cx, cz, GROVE_RADIUS - 1);
		}
		for (int i = 0; i < 160 && treeCount() < outerTarget; i++) {
			plantInside(whole, PlantKind.TREE);
		}
		int smallCount = scaled(layout.placed().size() >= 25 ? 24 : 12,
			(settings.bushDensity() + settings.flowerDensity()) / 2.0);
		for (int i = 0; i < smallCount; i++) {
			smallPlant().ifPresent(kind -> plantInside(whole, kind));
		}
	}

	private static int scaled(int base, double multiplier) {
		return multiplier <= 0 ? 0 : (int) Math.round(base * multiplier);
	}

	private int treeCount() {
		return (int) plants.values().stream().filter(kind -> kind == PlantKind.TREE).count();
	}

	private java.util.Optional<PlantKind> smallPlant() {
		double b = settings.bushDensity();
		double f = settings.flowerDensity() * 2.0;
		double total = b + f;
		if (total <= 0) {
			return java.util.Optional.empty();
		}
		return java.util.Optional.of(random.nextDouble(total) < b ? PlantKind.BUSH : PlantKind.FLOWER);
	}

	private boolean plantInside(Area area, PlantKind kind) {
		return plant(random.nextInt(area.minX(), area.maxX() + 1), random.nextInt(area.minZ(), area.maxZ() + 1), kind);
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
			&& layout.placed().stream().noneMatch(p -> !p.park() && p.area().contains(x, z))
			&& layout.lamps().stream().noneMatch(lamp -> lamp.x() == x && lamp.z() == z);
	}

	private boolean hasRoomForTree(int x, int z) {
		int clearance = settings.treeClearance();
		int wallMargin = Math.max(1, clearance - 1);
		return layout.lines().stream().noneMatch(line -> line.area().grown(clearance).contains(x, z))
			&& layout.blocked().stream().noneMatch(area -> area.grown(wallMargin).contains(x, z))
			&& layout.placed().stream().noneMatch(p -> !p.park() && p.area().grown(clearance).contains(x, z))
			&& layout.lamps().stream().noneMatch(lamp -> Math.abs(lamp.x() - x) <= 1 && Math.abs(lamp.z() - z) <= 1)
			&& plants.entrySet().stream().noneMatch(e -> e.getValue() == PlantKind.TREE
				&& Math.abs(e.getKey().x() - x) < TREE_SPACING && Math.abs(e.getKey().z() - z) < TREE_SPACING);
	}
}
