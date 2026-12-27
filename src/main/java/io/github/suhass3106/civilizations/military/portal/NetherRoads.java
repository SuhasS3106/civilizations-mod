package io.github.suhass3106.civilizations.military.portal;

import io.github.suhass3106.civilizations.construction.BlockStrings;
import io.github.suhass3106.civilizations.construction.TemplateLoader;
import io.github.suhass3106.civilizations.construction.TemplateTransform;
import io.github.suhass3106.civilizations.sim.military.portal.NetherRoad;
import io.github.suhass3106.civilizations.sim.military.portal.NetherRoad.RoadPart;
import io.github.suhass3106.civilizations.sim.military.portal.NetherRoad.Shape;
import io.github.suhass3106.civilizations.sim.military.portal.PortalLink;
import io.github.suhass3106.civilizations.sim.military.portal.RoadSize;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import io.github.suhass3106.civilizations.world.TickSlot;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;

public final class NetherRoads {
	private static final String STRAIGHT = "civilizations:nether_road_straight/level_1";
	private static final String CORNER = "civilizations:nether_road_corner/level_1";
	private static final int INTERVAL = 20;
	private static final int CHECK_INTERVAL = 100;
	private static final int DAMAGED_BLOCKS_OF_A_BROKEN_PART = 4;
	private static final int WITHOUT_UPDATES = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

	private record Look(Shape shape, int rotation, RoadSize size) {
	}

	private final MinecraftServer server;
	private final Map<Look, Map<BlockPos, BlockState>> looks = new HashMap<>();

	public NetherRoads(MinecraftServer server) {
		this.server = server;
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (TickSlot.NETHER_ROADS.isDue(server.getTickCount(), INTERVAL)) {
				CivServer civ = CivServer.get(server);
				civ.netherRoads().update(civ, TickSlot.NETHER_ROADS.isDue(server.getTickCount(), CHECK_INTERVAL));
			}
		});
	}

	public void clear() {
		looks.clear();
	}

	public Optional<RoadSize> size() {
		if (server.getLevel(Level.NETHER) == null) {
			return Optional.empty();
		}
		return template(STRAIGHT).map(StructureTemplate::getSize).flatMap(straight -> template(CORNER)
			.map(StructureTemplate::getSize)
			.filter(new Vec3i(straight.getX(), straight.getY(), straight.getX())::equals)
			.map(corner -> new RoadSize(straight.getX(), straight.getZ(), straight.getY())));
	}

	private Optional<StructureTemplate> template(String id) {
		return server.getStructureManager().get(Identifier.parse(id));
	}

	public void update(CivServer civ, boolean check) {
		ServerLevel nether = server.getLevel(Level.NETHER);
		if (nether == null) {
			return;
		}
		boolean changed = false;
		for (PortalLink link : civ.state().military.portalLinks) {
			List<RoadPart> parts = link.road().parts();
			for (int i = 0; i < Math.min(link.finishedParts, parts.size()); i++) {
				changed |= update(nether, link, i, parts.get(i), check);
			}
		}
		changed |= clearRetired(nether, civ.state().military.retiredPortalLinks);
		if (changed) {
			civ.markDirty();
		}
	}

	private boolean update(ServerLevel nether, PortalLink link, int index, RoadPart part, boolean check) {
		boolean laid = link.laid.contains(index);
		if (laid && (!check || link.broken.contains(index)) || !isLoaded(nether, part, link.size)) {
			return false;
		}
		Map<BlockPos, BlockState> blocks = looks.computeIfAbsent(new Look(part.shape(), part.rotation(), link.size),
			this::blocks);
		BlockPos corner = Positions.toBlockPos(part.corner());
		if (laid) {
			return isBroken(nether, corner, blocks) && link.broken.add(index);
		}
		if (!nether.getPlayers(player -> player.getBoundingBox().intersects(box(part, link.size))).isEmpty()) {
			return false;
		}
		lay(nether, corner, blocks);
		return link.laid.add(index);
	}

	private static Vec3i size(Shape shape, int rotation, RoadSize size) {
		int depth = switch (shape) {
			case STRAIGHT -> size.length();
			case CORNER -> size.width();
			case END -> NetherRoad.END_DEPTH;
		};
		return rotation % 2 == 0 ? new Vec3i(size.width(), size.height(), depth)
			: new Vec3i(depth, size.height(), size.width());
	}

	private static AABB box(RoadPart part, RoadSize size) {
		BlockPos corner = Positions.toBlockPos(part.corner());
		return AABB.encapsulatingFullBlocks(corner,
			corner.offset(size(part.shape(), part.rotation(), size)).offset(-1, -1, -1));
	}

	private static boolean isLoaded(ServerLevel nether, RoadPart part, RoadSize size) {
		BlockPos first = Positions.toBlockPos(part.corner());
		BlockPos last = first.offset(size(part.shape(), part.rotation(), size)).offset(-1, -1, -1);
		for (int x = first.getX() >> 4; x <= last.getX() >> 4; x++) {
			for (int z = first.getZ() >> 4; z <= last.getZ() >> 4; z++) {
				if (nether.getChunkSource().getChunkNow(x, z) == null) {
					return false;
				}
			}
		}
		return true;
	}

	private Map<BlockPos, BlockState> blocks(Look look) {
		Map<BlockPos, BlockState> rotated = look.shape == Shape.END ? endBlocks(look.size, look.rotation)
			: template(look.shape == Shape.CORNER ? CORNER : STRAIGHT)
				.map(structure -> TemplateLoader.solidBlocks(structure, look.rotation)).orElse(Map.of());
		Vec3i size = size(look.shape, look.rotation, look.size);
		Vec3i unrotated = size(look.shape, 0, look.size);
		BlockPos opposite = TemplateTransform.rotate(new BlockPos(unrotated.getX() - 1, 0, unrotated.getZ() - 1),
			look.rotation);
		BlockPos corner = new BlockPos(Math.min(0, opposite.getX()), 0, Math.min(0, opposite.getZ()));
		Map<BlockPos, BlockState> blocks = new HashMap<>();
		BlockPos.betweenClosedStream(BlockPos.ZERO, new BlockPos(size).offset(-1, -1, -1))
			.forEach(pos -> blocks.put(pos.immutable(), Blocks.AIR.defaultBlockState()));
		rotated.forEach((pos, state) -> blocks.put(pos.subtract(corner), state));
		return blocks;
	}

	private static Map<BlockPos, BlockState> endBlocks(RoadSize size, int rotation) {
		Map<BlockPos, BlockState> blocks = new HashMap<>();
		NetherRoad.endBlocks(size).forEach((pos, block) -> blocks.put(
			TemplateTransform.rotate(Positions.toBlockPos(pos), rotation),
			TemplateTransform.rotate(BlockStrings.parse(block).orElseThrow(), rotation)));
		return blocks;
	}

	private boolean clearRetired(ServerLevel nether, List<PortalLink> retired) {
		boolean changed = false;
		for (PortalLink link : List.copyOf(retired)) {
			List<RoadPart> parts = link.road().parts();
			for (int index : List.copyOf(link.laid)) {
				if (index < 0 || index >= parts.size()) {
					link.laid.remove(index);
					changed = true;
					continue;
				}
				RoadPart part = parts.get(index);
				if (!isLoaded(nether, part, link.size)) {
					continue;
				}
				Map<BlockPos, BlockState> blocks = looks.computeIfAbsent(new Look(part.shape(), part.rotation(), link.size),
					this::blocks);
				BlockPos corner = Positions.toBlockPos(part.corner());
				blocks.forEach((pos, state) -> {
					if (!state.isAir() && nether.getBlockState(corner.offset(pos)).is(state.getBlock())) {
						nether.setBlock(corner.offset(pos), Blocks.AIR.defaultBlockState(), WITHOUT_UPDATES);
					}
				});
				link.laid.remove(index);
				changed = true;
			}
			if (link.laid.isEmpty()) {
				retired.remove(link);
				changed = true;
			}
		}
		return changed;
	}

	private static void lay(ServerLevel nether, BlockPos corner, Map<BlockPos, BlockState> blocks) {
		blocks.forEach((pos, state) -> nether.setBlock(corner.offset(pos), state, WITHOUT_UPDATES));
	}

	private static boolean isBroken(ServerLevel nether, BlockPos corner, Map<BlockPos, BlockState> blocks) {
		return blocks.entrySet().stream()
			.filter(entry -> isDamaged(nether, corner.offset(entry.getKey()), entry.getValue()))
			.limit(DAMAGED_BLOCKS_OF_A_BROKEN_PART).count() == DAMAGED_BLOCKS_OF_A_BROKEN_PART;
	}

	private static boolean isDamaged(ServerLevel nether, BlockPos pos, BlockState wanted) {
		BlockState now = nether.getBlockState(pos);
		return wanted.isAir() ? !now.getCollisionShape(nether, pos).isEmpty() || !now.getFluidState().isEmpty()
			: !now.is(wanted.getBlock());
	}
}
