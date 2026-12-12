package io.github.suhass3106.civilizations.world;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;

public final class TimeDriver {
	private TimeDriver() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(TimeDriver::tick);
	}

	public static void tick(MinecraftServer server) {
		CivServer civ = CivServer.get(server);
		CivWorldState state = civ.state();
		long before = state.lastTick;
		long simTime = civ.clock().simTime(server.overworld().getOverworldClockTime());
		civ.simulation().advanceAtMostOneDay(state, simTime);
		if (state.lastTick != before) {
			civ.markDirty();
		}
	}
}
