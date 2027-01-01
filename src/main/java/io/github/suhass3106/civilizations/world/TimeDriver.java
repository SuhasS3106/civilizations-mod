package io.github.suhass3106.civilizations.world;

import io.github.suhass3106.civilizations.construction.BuilderDispatch;
import io.github.suhass3106.civilizations.military.craft.WreckDisplay;
import io.github.suhass3106.civilizations.military.news.TelegraphPoles;
import io.github.suhass3106.civilizations.military.news.WireSync;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.kingdom.Territory;
import net.minecraft.server.level.ServerLevel;
import io.github.suhass3106.civilizations.sim.rail.RailMaintenance;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;

public final class TimeDriver {
	private static final int TELEGRAPH_INTERVAL = 20;
	private static final int RAIL_REPAIR_INTERVAL = 200;

	private TimeDriver() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(TimeDriver::tick);
	}

	public static void tick(MinecraftServer server) {
		CivServer civ = CivServer.get(server);
		CivWorldState state = civ.state();
		long before = state.lastTick;
		long simTime = civ.clock().simTime(civ.worldTime(server));
		state.military.storm = server.overworld().isThundering();
		civ.simulation().advanceAtMostOneDay(state, simTime,
			village -> BuilderDispatch.watched(server.overworld(), civ, village));
		WreckDisplay.tick(server.overworld(), state);
		if (TickSlot.TELEGRAPH_POLES.isDue(server.getTickCount(), TELEGRAPH_INTERVAL)) {
			WireSync.send(server.overworld(), TelegraphPoles.placeLoaded(server.overworld(), state));
		}
		if (TickSlot.RAIL_REPAIR.isDue(server.getTickCount(), RAIL_REPAIR_INTERVAL)) {
			Map<ChunkKey, Integer> owners = new HashMap<>();
			RailMaintenance.checkLand(state, chunk -> owners.computeIfAbsent(chunk, key ->
				kingdomAt(civ, server.overworld(), key)));
			if (RailMaintenance.repairBrokenBeds(state) > 0) {
				civ.markDirty();
			}
		}
		if (state.lastTick != before) {
			civ.knownVillages().update(state);
			civ.markDirty();
		}
	}

	private static int kingdomAt(CivServer civ, ServerLevel level, ChunkKey chunk) {
		TerritoryService land = civ.territory();
		return land.at(civ, level, chunk.x(), chunk.z())
			.filter(district -> land.holderReady(civ, level, district.key()))
			.map(district -> land.holder(civ, level, district.key()).map(Territory.Holder::kingdomId)
				.orElse(RailEdge.NONE))
			.orElse(RailMaintenance.NOT_READY);
	}
}
