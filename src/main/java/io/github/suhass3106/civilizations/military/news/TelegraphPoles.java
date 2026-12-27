package io.github.suhass3106.civilizations.military.news;

import io.github.suhass3106.civilizations.construction.TemplateLoader;
import io.github.suhass3106.civilizations.construction.TemplateTransform;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.military.news.Telegraph;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

public final class TelegraphPoles {
	private static final Identifier POLE = Identifier.parse("civilizations:telegraph_pole/level_1");
	private static final int HALF_AN_ARM = 1;
	private static final int WITHOUT_UPDATES = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
	private static final Set<Block> PARTS = Set.of(Blocks.COBBLESTONE_WALL, Blocks.SPRUCE_FENCE, Blocks.DARK_OAK_FENCE,
		Blocks.END_ROD, Blocks.OAK_FENCE, Blocks.IRON_BARS);

	private TelegraphPoles() {
	}

	private static BlockPos foot(ServerLevel level, int x, int z) {
		BlockPos foot = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
		while (isPolePart(level, foot.below())) {
			foot = foot.below();
		}
		return foot;
	}

	private static boolean isPolePart(ServerLevel level, BlockPos place) {
		BlockState block = level.getBlockState(place);
		return PARTS.contains(block.getBlock()) || block.is(BlockTags.LIGHTNING_RODS);
	}

	public static List<WireSpan> placeLoaded(ServerLevel level, CivWorldState state) {
		Map<Integer, Map<BlockPos, BlockState>> poles = new HashMap<>();
		List<WireSpan> spans = new ArrayList<>();
		for (Kingdom kingdom : state.kingdoms) {
			for (Telegraph.Line line : Telegraph.lines(state, kingdom)) {
				int rotation = rotation(state, line);
				Map<BlockPos, BlockState> blocks = poles.computeIfAbsent(rotation, turn -> blocks(level, turn));
				Optional<BlockPos> last = Optional.empty();
				for (Pos pole : Telegraph.polePositions(state, line)) {
					Optional<BlockPos> next = areaIsLoaded(level, pole) && !isInABuilding(state, pole)
						? Optional.of(foot(level, pole.x(), pole.z())).filter(foot -> place(level, foot, blocks, line.cut()))
						: Optional.empty();
					if (last.isPresent() && next.isPresent() && !line.cut()) {
						spans.add(new WireSpan(last.get(), next.get(), rotation == 0));
					}
					last = next;
				}
			}
		}
		return spans;
	}

	private static int rotation(CivWorldState state, Telegraph.Line line) {
		Pos from = Villages.byId(state, line.fromVillageId()).orElseThrow().centre;
		Pos to = Villages.byId(state, line.toVillageId()).orElseThrow().centre;
		return Math.abs(to.x() - from.x()) > Math.abs(to.z() - from.z()) ? 1 : 0;
	}

	private static Map<BlockPos, BlockState> blocks(ServerLevel level, int rotation) {
		BlockPos middle = TemplateTransform.rotate(new BlockPos(HALF_AN_ARM, 1, 0), rotation);
		Map<BlockPos, BlockState> blocks = new HashMap<>();
		level.getServer().getStructureManager().get(POLE).ifPresent(pole ->
			TemplateLoader.solidBlocks(pole, rotation).forEach((pos, block) -> blocks.put(pos.subtract(middle), block)));
		return blocks;
	}

	private static boolean areaIsLoaded(ServerLevel level, Pos pole) {
		return level.isLoaded(new BlockPos(pole.x() - HALF_AN_ARM, pole.y(), pole.z() - HALF_AN_ARM))
			&& level.isLoaded(new BlockPos(pole.x() + HALF_AN_ARM, pole.y(), pole.z() + HALF_AN_ARM));
	}

	private static boolean isInABuilding(CivWorldState state, Pos pole) {
		return state.villages.stream().flatMap(village -> village.buildings.stream())
			.flatMap(building -> building.footprint().stream())
			.anyMatch(column -> column.x() == pole.x() && column.z() == pole.z());
	}

	private static boolean place(ServerLevel level, BlockPos foot, Map<BlockPos, BlockState> blocks, boolean cut) {
		if (!level.getFluidState(foot.below()).isEmpty()
				|| !level.getBlockState(foot).isAir() && !isPolePart(level, foot)) {
			return false;
		}
		blocks.forEach((pos, block) -> {
			BlockPos place = foot.offset(pos);
			BlockState wanted = cut && block.is(Blocks.END_ROD) ? Blocks.AIR.defaultBlockState() : block;
			boolean free = pos.getY() < 0 || level.getBlockState(place).isAir() || isPolePart(level, place);
			if (free && level.getBlockState(place) != wanted) {
				level.setBlock(place, wanted, WITHOUT_UPDATES);
			}
		});
		return true;
	}
}
