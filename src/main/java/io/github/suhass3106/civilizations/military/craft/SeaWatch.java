package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.military.craft.SeaRoute.Cell;
import io.github.suhass3106.civilizations.sim.military.march.March;
import io.github.suhass3106.civilizations.sim.military.march.MarchCosts;
import io.github.suhass3106.civilizations.sim.military.march.SeaLookout;
import io.github.suhass3106.civilizations.sim.military.march.SeaMarch;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.Background;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.worldgen.WorldPlan;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Util;
import net.minecraft.world.level.block.state.BlockState;

public final class SeaWatch {
	private static final int INTERVAL = 20;

	private final SeaLookout lookout = new SeaLookout();

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			ServerLevel level = server.overworld();
			if (level.getGameTime() % INTERVAL == 0) {
				CivServer civ = CivServer.get(server);
				civ.seaWatch().look(civ, level);
			}
		});
	}

	private void look(CivServer civ, ServerLevel level) {
		lookout.look(civ.state(), CivilizationsMod.MILITARY.catalog(), place -> isWall(level, place),
			(march, depth, home, blocked, then) -> search(level, MarchCosts.of(civ.state()), march, depth, home, blocked,
				then));
	}

	static boolean isWall(ServerLevel level, Pos place) {
		if (!level.hasChunk(SectionPos.blockToSectionCoord(place.x()), SectionPos.blockToSectionCoord(place.z()))) {
			return false;
		}
		BlockPos surface = new BlockPos(place.x(), level.getSeaLevel() - 1, place.z());
		BlockState block = level.getBlockState(surface);
		return !block.is(BlockTags.ICE) && !block.getCollisionShape(level, surface).isEmpty();
	}

	private static void search(ServerLevel level, MarchCosts costs, March march, int depth, Vec3d home, Set<Cell> blocked,
			Consumer<Optional<March>> then) {
		WorldPlan.of(level).ifPresentOrElse(
			plan -> Background.compute("The sea route search", Util.backgroundExecutor(), level.getServer(),
				() -> SeaMarch.aroundOrLand(plan.sampler(), costs, march, depth, home, blocked), then, Optional.empty()),
			() -> then.accept(Optional.empty()));
	}
}
