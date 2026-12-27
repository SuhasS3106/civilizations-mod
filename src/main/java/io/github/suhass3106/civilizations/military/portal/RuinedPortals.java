package io.github.suhass3106.civilizations.military.portal;

import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.military.portal.PortalLinks;
import io.github.suhass3106.civilizations.sim.research.Research;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import io.github.suhass3106.civilizations.world.TickSlot;
import java.util.Comparator;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.block.Blocks;

public final class RuinedPortals {
	private static final int INTERVAL = 200;
	private static final int OUTSIDE_THE_TOWN = 48;

	private RuinedPortals() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (TickSlot.RUINED_PORTALS.isDue(server.getTickCount(), INTERVAL)) {
				update(server.overworld(), CivServer.get(server));
			}
		});
	}

	public static void update(ServerLevel level, CivServer civ) {
		Map<Integer, Pos> known = civ.state().military.ruinedPortals;
		boolean changed = known.values().removeIf(portal -> isGone(level, Positions.toBlockPos(portal)));
		for (Kingdom kingdom : civ.state().kingdoms) {
			if (!Research.has(civ.state(), kingdom, PortalLinks.MESSENGERS)) {
				continue;
			}
			for (Village village : civ.state().villages) {
				if (kingdom.villageIds.contains(village.id) && !known.containsKey(village.id)) {
					Optional<BlockPos> portal = find(level, village);
					portal.ifPresent(pos -> known.put(village.id, Positions.toPos(pos)));
					changed |= portal.isPresent();
				}
			}
		}
		if (changed) {
			civ.markDirty();
		}
	}

	private static boolean isGone(ServerLevel level, BlockPos portal) {
		return isLoaded(level, portal) && !level.getBlockState(portal).is(Blocks.NETHER_PORTAL);
	}

	private static Optional<BlockPos> find(ServerLevel level, Village village) {
		BlockPos centre = Positions.toBlockPos(village.centre);
		if (!isLoaded(level, centre)) {
			return Optional.empty();
		}
		return level.getPoiManager()
			.getInRange(type -> type.is(PoiTypes.NETHER_PORTAL), centre, village.buildRadius + OUTSIDE_THE_TOWN,
				PoiManager.Occupancy.ANY)
			.map(PoiRecord::getPos)
			.sorted(Comparator.<BlockPos>comparingDouble(centre::distSqr).thenComparing(BlockPos::getY))
			.filter(pos -> isLoaded(level, pos) && level.getBlockState(pos).is(Blocks.NETHER_PORTAL)
				&& level.structureManager().getStructureWithPieceAt(pos, StructureTags.RUINED_PORTAL).isValid())
			.findFirst()
			.map(pos -> bottom(level, pos));
	}

	private static BlockPos bottom(ServerLevel level, BlockPos portal) {
		BlockPos bottom = portal;
		while (level.getBlockState(bottom.below()).is(Blocks.NETHER_PORTAL)) {
			bottom = bottom.below();
		}
		return bottom;
	}

	private static boolean isLoaded(ServerLevel level, BlockPos pos) {
		return level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) != null;
	}
}
