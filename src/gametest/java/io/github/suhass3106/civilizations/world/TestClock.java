package io.github.suhass3106.civilizations.world;

import net.minecraft.core.Holder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;

public final class TestClock {
	private static final long DAY = 24_000;
	private static final long MORNING = 2000;
	private static final long LATEST_START = 9000;

	private TestClock() {
	}

	public static void dayShift(MinecraftServer server) {
		long now = Math.floorMod(server.overworld().getOverworldClockTime(), DAY);
		if (now < MORNING || now > LATEST_START) {
			Holder<WorldClock> clock = server.registryAccess().get(WorldClocks.OVERWORLD).orElseThrow();
			server.clockManager().addTicks(clock, (int) Math.floorMod(MORNING - now, DAY));
		}
	}
}
