package io.github.suhass3106.civilizations.worldgen;

import io.github.suhass3106.civilizations.command.WorldPlanCommands;
import io.github.suhass3106.civilizations.sim.world.SettlementSite;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

final class StartChecks {
	private static final int MIN_DISTANCE = 90;
	private static final int MAX_DISTANCE = 140;

	private StartChecks() {
	}

	static void register() {
		WorldgenCheck.register("spawnIsNearAVillage", StartChecks::spawnNearAVillage);
		WorldgenCheck.register("commandsFindSettlements", StartChecks::commandsFindSettlements);
	}

	private static void spawnNearAVillage(CheckContext context) {
		ServerLevel level = context.level();
		BlockPos spawn = level.getRespawnData().pos();
		SettlementSite village = SettlementChecks.site(context, false, spawn.getX(), spawn.getZ());
		long distance = Math.round(Math.hypot(spawn.getX() - village.x(), spawn.getZ() - village.z()));
		context.note("the start " + spawn.toShortString() + " is " + distance + " blocks from " + village);
		if (distance < MIN_DISTANCE || distance > MAX_DISTANCE) {
			context.fail("the distance is not " + MIN_DISTANCE + " to " + MAX_DISTANCE);
		}
		if (!level.getFluidState(spawn).isEmpty() || !level.getFluidState(spawn.below()).isEmpty()) {
			context.fail("the start is wet");
		}
	}

	private static void commandsFindSettlements(CheckContext context) {
		for (boolean capital : new boolean[] {false, true}) {
			SettlementSite site = SettlementChecks.site(context, capital, 0, 0);
			String found = WorldPlanCommands.locate(context.level(), BlockPos.ZERO, capital).orElseThrow().getString();
			if (!found.contains((site.x() + 2) + ", " + (site.surfaceY() + 1) + ", " + site.z())) {
				context.fail(found + " does not show " + site);
			}
			String here = WorldPlanCommands.here(context.level(), new BlockPos(site.x(), 0, site.z())).orElseThrow()
				.getString();
			if (!here.contains(site.key().cellX() + ", " + site.key().cellZ()) || !here.contains("farmland")) {
				context.fail(here + " does not describe " + site);
			}
		}
	}
}
