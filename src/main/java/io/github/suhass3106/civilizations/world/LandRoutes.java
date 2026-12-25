package io.github.suhass3106.civilizations.world;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.march.March;
import io.github.suhass3106.civilizations.sim.military.march.MarchCosts;
import io.github.suhass3106.civilizations.sim.military.march.MarchRoute;
import io.github.suhass3106.civilizations.sim.military.march.RoutePlanner;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.worldgen.WorldPlan;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Util;

record LandRoutes(MinecraftServer server) implements RoutePlanner {
	@Override
	public void plan(CivWorldState state, Vec3d from, Vec3d to, Consumer<March> then) {
		Optional<WorldPlan> plan = WorldPlan.of(server.overworld());
		if (plan.isEmpty()) {
			STRAIGHT.plan(state, from, to, then);
			return;
		}
		MarchCosts costs = MarchCosts.of(state);
		CompletableFuture
			.supplyAsync(() -> MarchRoute.find(plan.get().sampler(), costs, from, to), Util.backgroundExecutor())
			.thenAcceptAsync(route -> route.ifPresent(then), server);
	}
}
