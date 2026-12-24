package io.github.suhass3106.civilizations.worldgen;

import io.github.suhass3106.civilizations.river.RiverMap;
import io.github.suhass3106.civilizations.sim.world.GroundPad;
import io.github.suhass3106.civilizations.sim.world.GroundShape;
import io.github.suhass3106.civilizations.sim.world.RoadPlan.RoadColumn;
import io.github.suhass3106.civilizations.sim.world.WorldSampler;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.BiomeResolver;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.OreFeature;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

public final class PlannedLevel {
	private static final Set<Feature<?>> PLANTS = Set.of(Feature.TREE, Feature.SIMPLE_BLOCK, Feature.BLOCK_COLUMN,
		Feature.RANDOM_SELECTOR, Feature.WEIGHTED_RANDOM_SELECTOR, Feature.SIMPLE_RANDOM_SELECTOR,
		Feature.RANDOM_BOOLEAN_SELECTOR, Feature.SEQUENCE);
	private static final int CROWN_RADIUS = 4;
	private static final int ROAD_MARGIN = 2;
	private static final int LAKE_MARGIN = 16;
	private static final int AQUIFER_REACH = 80;
	private static final int FREE_MARGIN = 8;
	private static final int FREE_DEPTH = 20;
	private static final int STRUCTURE_REACH = 160;
	private static final int QUARTS = 4;

	private final GroundPlan ground;
	private final WorldSampler sampler;
	private final RiverMap rivers;
	private final SurfaceLevels surfaceLevels = new SurfaceLevels();
	private final ThreadLocal<PlantedChunk> lastPlanted = new ThreadLocal<>();

	private record PlantedChunk(int x, int z, boolean nearPlan) {
	}

	public PlannedLevel(GroundPlan ground, WorldSampler sampler) {
		this.ground = ground;
		this.sampler = sampler;
		this.rivers = new RiverMap(sampler);
	}

	public static Optional<PlannedLevel> of(RandomState state) {
		return Optional.ofNullable(((PlannedRandomState) (Object) state).civ$planned());
	}

	public void attach(RandomState state) {
		((PlannedRandomState) (Object) state).civ$plan(this);
	}

	public GroundPlan ground() {
		return ground;
	}

	public RiverMap rivers() {
		return rivers;
	}

	public SurfaceLevels surfaceLevels() {
		return surfaceLevels;
	}

	public Optional<GroundShape> shape(ChunkPos chunk) {
		List<GroundPad> pads = ground.padsNear(chunk, GroundShape.REACH + AQUIFER_REACH);
		List<RoadColumn> roads = ground.roadColumns(chunk, AQUIFER_REACH);
		return pads.isEmpty() && roads.isEmpty() ? Optional.empty()
			: Optional.of(new GroundShape(pads, roads, sampler::naturalY));
	}

	public boolean touchesPlan(ChunkPos chunk) {
		return !ground.padsNear(chunk, 0).isEmpty()
			|| ground.roadColumns(chunk, GroundShape.ROAD_SLOPE).stream().anyMatch(RoadColumn::shapesGround);
	}

	private boolean keepsFree(int x, int y, int z) {
		ChunkPos chunk = new ChunkPos(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z));
		return ground.padsNear(chunk, FREE_MARGIN + GroundShape.APRON).stream()
			.anyMatch(pad -> pad.distance(x, z) <= FREE_MARGIN + GroundShape.apron(x, z) && y >= pad.surfaceY() - FREE_DEPTH);
	}

	public boolean refuses(ConfiguredFeature<?, ?> configured, BlockPos origin) {
		Feature<?> feature = configured.feature();
		if (feature instanceof OreFeature || !isNearPlan(origin)) {
			return false;
		}
		return refusesFeature(feature, hasTree(configured, 0), origin);
	}

	private boolean isNearPlan(BlockPos origin) {
		int x = SectionPos.blockToSectionCoord(origin.getX());
		int z = SectionPos.blockToSectionCoord(origin.getZ());
		PlantedChunk last = lastPlanted.get();
		if (last == null || last.x() != x || last.z() != z) {
			ChunkPos chunk = new ChunkPos(x, z);
			last = new PlantedChunk(x, z, !ground.padsNear(chunk, FREE_MARGIN + GroundShape.APRON).isEmpty()
				|| !ground.roadColumns(chunk, LAKE_MARGIN).isEmpty());
			lastPlanted.set(last);
		}
		return last.nearPlan();
	}

	private static boolean hasTree(ConfiguredFeature<?, ?> configured, int depth) {
		if (configured.feature() == Feature.TREE) {
			return true;
		}
		return depth < 4 && configured.getSubFeatures().anyMatch(entry -> hasTree(entry.value(), depth + 1));
	}

	public boolean refuses(Feature<?> feature, BlockPos origin) {
		if (feature instanceof OreFeature || !isNearPlan(origin)) {
			return false;
		}
		return refusesFeature(feature, feature == Feature.TREE, origin);
	}

	private boolean refusesFeature(Feature<?> feature, boolean hasTree, BlockPos origin) {
		if (blocksRoad(feature, hasTree, origin)) {
			return true;
		}
		return keepsFree(origin.getX(), origin.getY(), origin.getZ()) && (!PLANTS.contains(feature)
			|| !ground.hasRoomForPlant(origin.getX(), origin.getZ(), hasTree ? CROWN_RADIUS : 0));
	}

	private boolean blocksRoad(Feature<?> feature, boolean hasTree, BlockPos origin) {
		int margin = !PLANTS.contains(feature) ? LAKE_MARGIN : hasTree ? CROWN_RADIUS : ROAD_MARGIN;
		return hasRoad(origin.getX() - margin, origin.getZ() - margin, origin.getX() + margin, origin.getZ() + margin,
			origin.getY(), origin.getY() + FREE_DEPTH);
	}

	private boolean hasRoad(int minX, int minZ, int maxX, int maxZ, int minY, int maxY) {
		return ground.roadColumns(minX, minZ, maxX, maxZ).stream().anyMatch(column ->
			column.y() <= maxY && (!column.tunnel() || minY <= RoadDecorator.topY(column)));
	}

	public boolean breaksPlan(StructureStart start) {
		List<GroundPad> pads = ground.padsNear(start.getChunkPos(), STRUCTURE_REACH);
		return start.getPieces().stream().map(StructurePiece::getBoundingBox).anyMatch(box ->
			hasRoad(box.minX(), box.minZ(), box.maxX(), box.maxZ(), box.minY(), box.maxY() + GroundShape.SOLID_DEPTH))
			|| pads.stream().anyMatch(pad -> start.getPieces().stream()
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
				Math.max(0, QuartPos.fromBlock(Mth.ceil(sampler.naturalY(x, z) - column.surfaceY())))))
			.orElse(Cut.NONE);
	}

	public boolean replacesStructures(ChunkPos chunk) {
		return !ground.padsNear(chunk, GroundShape.REACH).isEmpty();
	}
}
