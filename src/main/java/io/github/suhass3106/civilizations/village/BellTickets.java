package io.github.suhass3106.civilizations.village;

import io.github.suhass3106.civilizations.construction.SquareConversion;
import io.github.suhass3106.civilizations.construction.TownBell;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import io.github.suhass3106.civilizations.world.TickSlot;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.block.Blocks;

public final class BellTickets {
	private static final int INTERVAL_TICKS = 100;

	private BellTickets() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (!TickSlot.BELL_TICKETS.isDue(server.getTickCount(), INTERVAL_TICKS)) {
				return;
			}
			ServerLevel overworld = server.overworld();
			CivServer civ = CivServer.get(server);
			for (Village village : civ.state().villages) {
				SquareConversion.convert(overworld, village);
				occupy(overworld, village);
			}
		});
	}

	public static boolean occupy(ServerLevel level, Village village) {
		BlockPos bell = Positions.toBlockPos(TownBell.at(level, village));
		if (!level.isLoaded(bell) || !level.getBlockState(bell).is(Blocks.BELL)) {
			return false;
		}
		PoiManager poi = level.getPoiManager();
		if (!poi.existsAtPosition(PoiTypes.MEETING, bell)) {
			Holder<PoiType> meeting = level.registryAccess()
				.lookupOrThrow(Registries.POINT_OF_INTEREST_TYPE)
				.getOrThrow(PoiTypes.MEETING);
			poi.add(bell, meeting);
		}
		boolean occupied = poi.getInRange(type -> type.is(PoiTypes.MEETING), bell, 1, PoiManager.Occupancy.IS_OCCUPIED)
			.anyMatch(record -> record.getPos().equals(bell));
		if (occupied) {
			return false;
		}
		return poi.take(type -> type.is(PoiTypes.MEETING), (type, pos) -> pos.equals(bell), bell, 1).isPresent();
	}
}
