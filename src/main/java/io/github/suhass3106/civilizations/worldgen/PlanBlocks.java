package io.github.suhass3106.civilizations.worldgen;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.construction.Template;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.Plant;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.Street;
import io.github.suhass3106.civilizations.sim.world.TemplateShapes;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.world.level.ChunkPos;

public final class PlanBlocks {
	private static final String BELL = "minecraft:bell[attachment=floor]";
	private static final int TRUNK = 4;
	private static final int CACTUS_HEIGHT = 2;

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
		result.put(plan.bell(), BELL);
		parts(plan, shapes).forEach(part -> part.template().blocks().forEach((pos, block) ->
			result.put(pos.offset(part.origin().x(), part.origin().y(), part.origin().z()), block)));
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
		int height = palette.hasLeaves() ? TRUNK : CACTUS_HEIGHT;
		for (int dy = 0; dy < height; dy++) {
			put(foot.offset(0, dy, 0), palette.log());
		}
		if (!palette.hasLeaves()) {
			return;
		}
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				int fromTrunk = Math.abs(dx) + Math.abs(dz);
				if (fromTrunk > 0) {
					put(foot.offset(dx, TRUNK - 1, dz), leaves(fromTrunk));
				}
				put(foot.offset(dx, TRUNK, dz), leaves(fromTrunk + 1));
			}
		}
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
