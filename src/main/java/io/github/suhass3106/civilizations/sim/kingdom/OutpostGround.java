package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.construction.ConstructionPlanner;
import io.github.suhass3106.civilizations.sim.construction.TerrainView;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.sim.construction.WorkKind;
import io.github.suhass3106.civilizations.sim.placement.RoadNetwork;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public record OutpostGround(Pos centre, Set<Pos> track) {
	public static final String TRACK_BLOCK = "minecraft:dirt_path";
	public static final int SEARCH_RADIUS = 24;
	public static final int HALF_LENGTH = 24;
	private static final int SEARCH_STEP = 8;
	private static final int TRACK_HALF_LENGTH = 14;
	private static final int ENTRANCE_TO_MIDDLE = 2;
	private static final int HALF_WIDTH = 16;
	private static final int SAMPLE_STEP = 4;
	private static final int MAX_RELIEF = 16;
	private static final Set<String> UNDER_LIQUID = Set.of("minecraft:water", "minecraft:lava", "minecraft:seagrass",
		"minecraft:tall_seagrass", "minecraft:kelp", "minecraft:kelp_plant", "minecraft:bubble_column");

	private record Candidate(OutpostGround ground, int relief, double distance) {
	}

	private record Axis(int x, int z) {
		Pos at(Pos centre, int along, int across) {
			return new Pos(centre.x() + along * x + across * z, 0, centre.z() + along * z + across * x);
		}
	}

	private static final List<Axis> AXES = List.of(new Axis(1, 0), new Axis(0, 1));

	public static Optional<OutpostGround> find(TerrainView terrain, Pos near, Predicate<Pos> onLand) {
		List<Candidate> candidates = new ArrayList<>();
		for (int dx = -SEARCH_RADIUS; dx <= SEARCH_RADIUS; dx += SEARCH_STEP) {
			for (int dz = -SEARCH_RADIUS; dz <= SEARCH_RADIUS; dz += SEARCH_STEP) {
				Pos middle = near.offset(dx, 0, dz);
				if (!onLand.test(middle)) {
					continue;
				}
				for (Axis axis : AXES) {
					candidate(terrain, near, middle, axis).ifPresent(candidates::add);
				}
			}
		}
		return candidates.stream()
			.min(Comparator.comparingInt(Candidate::relief).thenComparingDouble(Candidate::distance))
			.map(Candidate::ground);
	}

	public static List<OutpostGround> around(TerrainView terrain, Pos centre) {
		return AXES.stream()
			.map(axis -> new OutpostGround(centre, track(terrain, centre, axis).stream()
				.filter(ground -> ground.x() != centre.x() || ground.z() != centre.z())
				.collect(Collectors.toUnmodifiableSet())))
			.toList();
	}

	public static Stream<OutpostGround> beside(TerrainView terrain, Pos entrance, Pos outward, Predicate<Pos> onLand) {
		Axis alongTheFront = outward.x() == 0 ? AXES.getFirst() : AXES.getLast();
		Pos front = entrance.offset(outward.x() * ENTRANCE_TO_MIDDLE, 0, outward.z() * ENTRANCE_TO_MIDDLE);
		return IntStream.range(-TRACK_HALF_LENGTH, TRACK_HALF_LENGTH + 1)
			.boxed()
			.sorted(Comparator.comparingInt(Math::abs))
			.map(along -> alongTheFront.at(front, along, 0))
			.filter(onLand)
			.flatMap(middle -> candidate(terrain, entrance, middle, alongTheFront).stream())
			.map(Candidate::ground);
	}

	private static Optional<Candidate> candidate(TerrainView terrain, Pos near, Pos middle, Axis axis) {
		if (!walkable(terrain, middle, axis)) {
			return Optional.empty();
		}
		int lowest = Integer.MAX_VALUE;
		int highest = Integer.MIN_VALUE;
		for (int along = -HALF_LENGTH; along <= HALF_LENGTH; along += SAMPLE_STEP) {
			for (int across = -HALF_WIDTH; across <= HALF_WIDTH; across += SAMPLE_STEP) {
				Pos column = axis.at(middle, along, across);
				int height = terrain.surfaceY(column.x(), column.z());
				if (isWet(terrain, column, height)) {
					return Optional.empty();
				}
				lowest = Math.min(lowest, height);
				highest = Math.max(highest, height);
			}
		}
		if (highest - lowest > MAX_RELIEF) {
			return Optional.empty();
		}
		Pos centre = new Pos(middle.x(), terrain.surfaceY(middle.x(), middle.z()) + 1, middle.z());
		return Optional.of(new Candidate(new OutpostGround(centre, track(terrain, centre, axis)), highest - lowest,
			centre.horizontalDistance(near)));
	}

	private static boolean walkable(TerrainView terrain, Pos middle, Axis axis) {
		int previous = 0;
		for (int along = -TRACK_HALF_LENGTH; along <= TRACK_HALF_LENGTH; along++) {
			Pos column = axis.at(middle, along, 0);
			int height = terrain.surfaceY(column.x(), column.z());
			if (isWet(terrain, column, height) || along > -TRACK_HALF_LENGTH && Math.abs(height - previous) > 1) {
				return false;
			}
			previous = height;
		}
		return true;
	}

	static boolean isWet(TerrainView terrain, Pos column, int surface) {
		return UNDER_LIQUID.contains(id(terrain.blockAt(new Pos(column.x(), surface + 1, column.z()))))
			|| id(terrain.blockAt(new Pos(column.x(), surface, column.z()))).equals("minecraft:ice");
	}

	private static String id(String block) {
		int properties = block.indexOf('[');
		return properties < 0 ? block : block.substring(0, properties);
	}

	private static Set<Pos> track(TerrainView terrain, Pos centre, Axis axis) {
		Set<Pos> blocks = new HashSet<>();
		for (int along = -TRACK_HALF_LENGTH; along <= TRACK_HALF_LENGTH; along++) {
			for (int across = -1; across <= 1; across++) {
				Pos column = axis.at(centre, along, across);
				int height = terrain.surfaceY(column.x(), column.z());
				if (!isWet(terrain, column, height)) {
					blocks.add(new Pos(column.x(), height, column.z()));
				}
			}
		}
		return RoadNetwork.connected(centre, blocks);
	}

	public List<WorkItem> trackWork(TerrainView terrain) {
		List<Pos> ordered = track.stream()
			.sorted(Comparator.comparingInt(Pos::x).thenComparingInt(Pos::z))
			.toList();
		List<WorkItem> work = new ArrayList<>();
		for (Pos ground : ordered) {
			for (int up = ConstructionPlanner.CLEAR_HEIGHT; up > 0; up--) {
				Pos above = ground.offset(0, up, 0);
				String block = terrain.blockAt(above);
				if (terrain.isLoose(block)) {
					work.add(new WorkItem(WorkKind.CLEAR, above, ConstructionPlanner.AIR, block,
						ConstructionPlanner.LABOUR_PER_ITEM));
				}
			}
		}
		for (Pos ground : ordered) {
			work.add(new WorkItem(WorkKind.LEVEL, ground, TRACK_BLOCK, terrain.blockAt(ground),
				ConstructionPlanner.LABOUR_PER_ITEM));
		}
		return work;
	}
}
