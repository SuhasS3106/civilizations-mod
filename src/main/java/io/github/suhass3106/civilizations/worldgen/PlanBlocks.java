package io.github.suhass3106.civilizations.worldgen;

import io.github.suhass3106.civilizations.construction.SquareWaystone;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.construction.Template;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.Plant;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.Street;
import io.github.suhass3106.civilizations.sim.world.TemplateShapes;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.stream.Stream;
import net.minecraft.world.level.ChunkPos;

public final class PlanBlocks {
	private static final String BELL = "minecraft:bell[attachment=floor]";
	private static final int MAX_LEAF_DISTANCE = 6;

	public record Part(Template template, Pos origin) {
	}

	private final PlantPalette palette;
	private final ChunkPos chunk;
	private final Map<Pos, String> blocks = new HashMap<>();

	private PlanBlocks(PlantPalette palette, ChunkPos chunk) {
		this.palette = palette;
		this.chunk = chunk;
	}

	public static Map<Pos, String> blocks(SettlementPlan plan, TemplateShapes shapes, ChunkPos chunk) {
		PlanBlocks result = new PlanBlocks(PlantPalette.of(plan.site().biome()), chunk);
		plan.plants().forEach(result::plant);
		streets(plan).forEach(street -> result.street(street, plan.site().surfaceY()));
		plan.lamps().forEach(lamp -> result.lamp(lamp, plan.site().capital()));
		parts(plan, shapes).forEach(part -> part.template().blocks().forEach((pos, block) ->
			result.put(pos.offset(part.origin().x(), part.origin().y(), part.origin().z()), block)));
		String centre = result.blocks.getOrDefault(plan.bell(), "");
		if (!centre.startsWith("minecraft:bell") && !SquareWaystone.isWaystone(centre)) {
			result.put(plan.bell(), BELL);
		}
		return result.blocks;
	}

	public static Stream<Street> streets(SettlementPlan plan) {
		return Stream.concat(Stream.of(plan.square()), plan.streets().stream());
	}

	public static List<Part> parts(SettlementPlan plan, TemplateShapes shapes) {
		return Stream.concat(
			plan.plots().stream().map(plot -> new Part(shapes.get(plot.templateId(), plot.rotation()), plot.origin())),
			plan.wall().stream().map(wall -> new Part(shapes.get(wall.templateId(), wall.rotation()), wall.origin())))
			.toList();
	}

	private void street(Street street, int surfaceY) {
		for (int x = Math.max(street.minX(), chunk.getMinBlockX()); x <= Math.min(street.maxX(), chunk.getMaxBlockX()); x++) {
			for (int z = Math.max(street.minZ(), chunk.getMinBlockZ()); z <= Math.min(street.maxZ(), chunk.getMaxBlockZ()); z++) {
				put(new Pos(x, surfaceY, z), palette.street());
			}
		}
	}

	private void lamp(Pos foot, boolean capital) {
		put(foot.offset(0, -1, 0), capital ? "minecraft:stone_bricks" : "minecraft:cobblestone");
		put(foot, capital ? "minecraft:deepslate_brick_wall" : "minecraft:cobblestone_wall");
		put(foot.offset(0, 1, 0), palette.fence());
		put(foot.offset(0, 2, 0), palette.fence());
		put(foot.offset(0, 3, 0), "minecraft:lantern[hanging=false]");
	}

	private void plant(Plant plant) {
		Pos pos = plant.pos();
		put(pos.offset(0, -1, 0), palette.soil());
		switch (plant.kind()) {
			case TREE -> tree(pos);
			case BUSH -> put(pos, palette.bush());
			case FLOWER -> put(pos, palette.flowers().get(Math.floorMod(pos.x() * 31 + pos.z(), palette.flowers().size())));
		}
	}

	private void tree(Pos foot) {
		SplittableRandom rng = new SplittableRandom(
			foot.x() * 341873128712L + foot.z() * 132897987541L + foot.y() * 42317861L);
		if (!palette.hasLeaves()) {
			int height = 2 + rng.nextInt(2);
			for (int dy = 0; dy < height; dy++) {
				put(foot.offset(0, dy, 0), palette.log());
			}
			return;
		}
		Set<Pos> logs = new HashSet<>();
		Set<Pos> leaves = new HashSet<>();
		if (palette.leaves().contains("spruce")) {
			spruceTree(foot, rng, logs, leaves);
		} else if (palette.leaves().contains("acacia")) {
			acaciaTree(foot, rng, logs, leaves);
		} else {
			oakTree(foot, rng, logs, leaves);
		}
		placeTreeBlocks(logs, leaves);
	}

	private static void oakTree(Pos foot, SplittableRandom rng, Set<Pos> logs, Set<Pos> leaves) {
		int height = 4 + rng.nextInt(3);
		for (int dy = 0; dy < height; dy++) {
			logs.add(foot.offset(0, dy, 0));
		}
		if (height >= 5 && rng.nextInt(3) > 0) {
			int dx = rng.nextBoolean() ? (rng.nextBoolean() ? 1 : -1) : 0;
			int dz = dx == 0 ? (rng.nextBoolean() ? 1 : -1) : 0;
			logs.add(foot.offset(dx, height - 2, dz));
		}
		int canopyBase = Math.max(3, height - 2);
		addRoundedLayer(foot, canopyBase, 4, true, rng, leaves);
		addRoundedLayer(foot, canopyBase + 1, 5, true, rng, leaves);
		if (height >= 5) {
			addRoundedLayer(foot, canopyBase + 2, 4, true, rng, leaves);
		}
		addRoundedLayer(foot, height, 2, false, rng, leaves);
	}

	private static void spruceTree(Pos foot, SplittableRandom rng, Set<Pos> logs, Set<Pos> leaves) {
		int height = 5 + rng.nextInt(3);
		for (int dy = 0; dy < height; dy++) {
			logs.add(foot.offset(0, dy, 0));
		}
		int topLeaf = height + 1;
		leaves.add(foot.offset(0, topLeaf, 0));
		for (int dy = 2; dy < topLeaf; dy++) {
			int fromTop = topLeaf - dy;
			int radiusSq = fromTop == 1 ? 1 : (dy % 2 == 0 ? (fromTop >= 3 ? 4 : 2) : 1);
			for (int dx = -2; dx <= 2; dx++) {
				for (int dz = -2; dz <= 2; dz++) {
					if (dx * dx + dz * dz <= radiusSq) {
						leaves.add(foot.offset(dx, dy, dz));
					}
				}
			}
		}
	}

	private static void acaciaTree(Pos foot, SplittableRandom rng, Set<Pos> logs, Set<Pos> leaves) {
		int straight = 2 + rng.nextInt(2);
		for (int dy = 0; dy < straight; dy++) {
			logs.add(foot.offset(0, dy, 0));
		}
		int bdx = rng.nextInt(-1, 2);
		int bdz = bdx == 0 ? (rng.nextBoolean() ? 1 : -1) : rng.nextInt(-1, 2);
		int topY = straight + 1;
		logs.add(foot.offset(bdx, straight, bdz));
		logs.add(foot.offset(bdx, topY, bdz));
		Pos crown = foot.offset(bdx, 0, bdz);
		addRoundedLayer(crown, topY, 5, true, rng, leaves);
		addRoundedLayer(crown, topY + 1, 2, false, rng, leaves);
		if (rng.nextBoolean()) {
			addRoundedLayer(foot, straight, 1, false, rng, leaves);
		}
	}

	private static void addRoundedLayer(Pos centre, int dy, int maxDistSq, boolean nibble, SplittableRandom rng,
			Set<Pos> leaves) {
		int range = maxDistSq >= 4 ? 2 : 1;
		for (int dx = -range; dx <= range; dx++) {
			for (int dz = -range; dz <= range; dz++) {
				int distSq = dx * dx + dz * dz;
				if (distSq <= maxDistSq) {
					if (nibble && distSq == maxDistSq && rng.nextInt(4) == 0) {
						continue;
					}
					leaves.add(centre.offset(dx, dy, dz));
				}
			}
		}
	}

	private void placeTreeBlocks(Set<Pos> logs, Set<Pos> leaves) {
		Map<Pos, Integer> distances = new HashMap<>();
		Deque<Pos> queue = new ArrayDeque<>();
		for (Pos log : logs) {
			distances.put(log, 0);
			queue.add(log);
		}
		while (!queue.isEmpty()) {
			Pos current = queue.poll();
			int nextDist = distances.get(current) + 1;
			if (nextDist > MAX_LEAF_DISTANCE) {
				continue;
			}
			for (Pos neighbour : current.neighbours6()) {
				if (leaves.contains(neighbour) && !logs.contains(neighbour) && !distances.containsKey(neighbour)) {
					distances.put(neighbour, nextDist);
					queue.add(neighbour);
				}
			}
		}
		leaves.forEach(pos -> {
			if (!logs.contains(pos) && !blocks.containsKey(pos)) {
				put(pos, leaves(distances.getOrDefault(pos, MAX_LEAF_DISTANCE)));
			}
		});
		logs.forEach(pos -> put(pos, palette.log()));
	}

	private String leaves(int distance) {
		return palette.leaves() + "[distance=" + distance + "]";
	}

	private void put(Pos pos, String block) {
		if (pos.x() >= chunk.getMinBlockX() && pos.x() <= chunk.getMaxBlockX()
				&& pos.z() >= chunk.getMinBlockZ() && pos.z() <= chunk.getMaxBlockZ()) {
			blocks.put(pos, block);
		}
	}
}
