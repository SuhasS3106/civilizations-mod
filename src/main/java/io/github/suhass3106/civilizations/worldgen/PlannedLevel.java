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
	private static final int STRUCTURE_CHUNKS = 10;
	private static final int GRID = 8;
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
		List<GroundPad> pads = ground.padsNear(chunk, GroundShape.MAX_SLOPE + AQUIFER_REACH);
		return pads.isEmpty() ? Optional.empty() : Optional.of(new GroundShape(pads, this::naturalY));
	}

	public boolean touchesPad(ChunkPos chunk) {
		return !ground.padsNear(chunk, 0).isEmpty();
	}

	public boolean keepsFree(int x, int y, int z) {
		ChunkPos chunk = new ChunkPos(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z));
		return ground.padsNear(chunk, FREE_MARGIN).stream()
			.anyMatch(pad -> pad.distance(x, z) <= FREE_MARGIN && y >= pad.surfaceY() - FREE_DEPTH);
	}

	public boolean breaksPad(StructureStart start) {
		List<GroundPad> pads = ground.padsNear(start.getChunkPos(), STRUCTURE_CHUNKS * 16);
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
		return (quartX, quartY, quartZ, sampler) -> natural.getNoiseBiome(
			quartX, quartY + cutDepth(shape.get(), quartX, quartY, quartZ), quartZ, sampler);
	}

	private int cutDepth(GroundShape shape, int quartX, int quartY, int quartZ) {
		int x = QuartPos.toBlock(quartX);
		int z = QuartPos.toBlock(quartZ);
		return shape.at(x, z)
			.filter(column -> QuartPos.toBlock(quartY) >= column.surfaceY() - FREE_DEPTH)
			.map(column -> Math.max(0, QuartPos.fromBlock(Mth.ceil(naturalY(x, z) - column.surfaceY()))))
			.orElse(0);
	}

	public boolean replacesStructures(ChunkPos chunk) {
		return ground.padsNear(chunk, STRUCTURE_CHUNKS * 16).stream().anyMatch(pad ->
			Math.abs(SectionPos.blockToSectionCoord(pad.centreX()) - chunk.x()) <= STRUCTURE_CHUNKS
				&& Math.abs(SectionPos.blockToSectionCoord(pad.centreZ()) - chunk.z()) <= STRUCTURE_CHUNKS);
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
