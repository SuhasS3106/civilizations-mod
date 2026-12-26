package io.github.suhass3106.civilizations.world;

import io.github.suhass3106.civilizations.construction.BuilderDispatch;
import io.github.suhass3106.civilizations.military.craft.WreckDisplay;
import io.github.suhass3106.civilizations.military.news.TelegraphPoles;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;

public final class TimeDriver {
	private static final int TELEGRAPH_INTERVAL = 20;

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
		civ.simulation().advanceAtMostOneDay(state, simTime,
			village -> BuilderDispatch.watched(server.overworld(), civ, village));
		WreckDisplay.tick(server.overworld(), state);
		if (server.getTickCount() % TELEGRAPH_INTERVAL == 0) {
			TelegraphPoles.placeLoaded(server.overworld(), state);
		}
		if (state.lastTick != before) {
			civ.markDirty();
		}
	}
}
