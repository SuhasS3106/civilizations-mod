package io.github.suhass3106.civilizations.worldgen;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import io.github.suhass3106.civilizations.sim.world.GroundPad;
import io.github.suhass3106.civilizations.sim.world.GroundShape;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.QuartPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.BiomeResolver;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

public final class PlannedLevel {
	public static final String TEST_PADS_PROPERTY = "civilizations.testPads";

	private static final int AQUIFER_REACH = 80;
	private static final int FREE_MARGIN = 8;
	private static final int FREE_DEPTH = 20;
	private static final int STRUCTURE_REACH = 160;
	private static final int GRID = 16;
	private static final int QUARTS = 4;
	private static final int MAX_GRID_HEIGHTS = 65536;

	private final GroundPlan ground;
	private final NoiseBasedChunkGenerator generator;
	private final LevelHeightAccessor heights;
	private final RandomState state;
	private final Cache<Long, Integer> gridHeights = CacheBuilder.newBuilder().maximumSize(MAX_GRID_HEIGHTS).build();

	public PlannedLevel(GroundPlan ground, NoiseBasedChunkGenerator generator, LevelHeightAccessor heights,
			RandomState state) {
		this.ground = ground;
		this.generator = generator;
		this.heights = heights;
		this.state = state;
	}

	public static Optional<PlannedLevel> of(RandomState state) {
		return Optional.ofNullable(((PlannedRandomState) (Object) state).civ$planned());
	}

	public void attach() {
		((PlannedRandomState) (Object) state).civ$plan(this);
	}

	public GroundPlan ground() {
		return ground;
	}

	public Optional<GroundShape> shape(ChunkPos chunk) {
		List<GroundPad> pads = ground.padsNear(chunk, GroundShape.REACH + AQUIFER_REACH);
		return pads.isEmpty() ? Optional.empty() : Optional.of(new GroundShape(pads, this::naturalY));
	}

	public boolean touchesPad(ChunkPos chunk) {
		return !ground.padsNear(chunk, 0).isEmpty();
	}

	public boolean keepsFree(int x, int y, int z) {
		ChunkPos chunk = new ChunkPos(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z));
		return ground.padsNear(chunk, FREE_MARGIN + GroundShape.APRON).stream()
			.anyMatch(pad -> pad.distance(x, z) <= FREE_MARGIN + GroundShape.apron(x, z) && y >= pad.surfaceY() - FREE_DEPTH);
	}

	public boolean breaksPad(StructureStart start) {
		List<GroundPad> pads = ground.padsNear(start.getChunkPos(), STRUCTURE_REACH);
		return pads.stream().anyMatch(pad -> start.getPieces().stream()
			.map(StructurePiece::getBoundingBox)
			.anyMatch(box -> box.maxY() >= pad.surfaceY() - GroundShape.SOLID_DEPTH
				&& box.intersects(pad.centreX() - pad.halfX(), pad.centreZ() - pad.halfZ(),
					pad.centreX() + pad.halfX(), pad.centreZ() + pad.halfZ())));
	}

	public BiomeResolver surfaceBiomes(ChunkPos chunk, BiomeResolver natural) {
		Optional<GroundShape> shape = shape(chunk);
		if (shape.isEmpty()) {
			return natural;
		}
		Cut[] cuts = new Cut[QUARTS * QUARTS];
		for (int index = 0; index < cuts.length; index++) {
			cuts[index] = cut(shape.get(), chunk.getMinBlockX() + QuartPos.toBlock(index / QUARTS),
				chunk.getMinBlockZ() + QuartPos.toBlock(index % QUARTS));
		}
		return (quartX, quartY, quartZ, sampler) -> {
			Cut cut = cuts[Math.floorMod(quartX, QUARTS) * QUARTS + Math.floorMod(quartZ, QUARTS)];
			int lift = QuartPos.toBlock(quartY) >= cut.bottomY() ? cut.quarts() : 0;
			return natural.getNoiseBiome(quartX, quartY + lift, quartZ, sampler);
		};
	}

	private record Cut(double bottomY, int quarts) {
		private static final Cut NONE = new Cut(0, 0);
	}

	private Cut cut(GroundShape shape, int x, int z) {
		return shape.at(x, z)
			.map(column -> new Cut(column.surfaceY() - FREE_DEPTH,
				Math.max(0, QuartPos.fromBlock(Mth.ceil(naturalY(x, z) - column.surfaceY())))))
			.orElse(Cut.NONE);
	}

	public boolean replacesStructures(ChunkPos chunk) {
		return !ground.padsNear(chunk, GroundShape.REACH).isEmpty();
	}

	public int naturalY(int x, int z) {
		int gridX = Math.floorDiv(x, GRID);
		int gridZ = Math.floorDiv(z, GRID);
		double alongX = Math.floorMod(x, GRID) / (double) GRID;
		double alongZ = Math.floorMod(z, GRID) / (double) GRID;
		return (int) Math.round(Mth.lerp2(alongX, alongZ,
			gridHeight(gridX, gridZ), gridHeight(gridX + 1, gridZ),
			gridHeight(gridX, gridZ + 1), gridHeight(gridX + 1, gridZ + 1)));
	}

	private int gridHeight(int gridX, int gridZ) {
		long key = ChunkPos.pack(gridX, gridZ);
		Integer known = gridHeights.getIfPresent(key);
		if (known != null) {
			return known;
		}
		int height = generator.getBaseHeight(gridX * GRID, gridZ * GRID, Heightmap.Types.OCEAN_FLOOR_WG, heights, state) - 1;
		gridHeights.put(key, height);
		return height;
	}
}
