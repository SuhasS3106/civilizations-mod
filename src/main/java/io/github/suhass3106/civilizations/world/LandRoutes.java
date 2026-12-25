package io.github.suhass3106.civilizations.world;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.craft.Voyages;
import io.github.suhass3106.civilizations.sim.military.march.March;
import io.github.suhass3106.civilizations.sim.military.march.MarchCosts;
import io.github.suhass3106.civilizations.sim.military.march.MarchRoute;
import io.github.suhass3106.civilizations.sim.military.march.RoutePlanner;
import io.github.suhass3106.civilizations.sim.military.march.SeaMarch;
import io.github.suhass3106.civilizations.sim.military.march.Supply;
import io.github.suhass3106.civilizations.sim.military.portal.Passage;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.worldgen.WorldPlan;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Util;

public record LandRoutes(MinecraftServer server) implements RoutePlanner {
	@Override
	public void plan(CivWorldState state, Army army, Vec3d from, Vec3d to, Consumer<March> then) {
		find(state, army, from, to, route -> route.ifPresent(then));
	}

	public void find(CivWorldState state, Army army, Vec3d from, Vec3d to, Consumer<Optional<March>> then) {
		findWithShips(state, army, new Voyages.Refused(Voyages.NO_SHIP), false, from, to, then);
	}

	public void findWithShips(CivWorldState state, Army army, Voyages.Result fleet, boolean onlyBySea, Vec3d from,
			Vec3d to, Consumer<Optional<March>> then) {
		Optional<WorldPlan> plan = WorldPlan.of(server.overworld());
		if (plan.isEmpty()) {
			STRAIGHT.plan(state, army, from, to, march -> then.accept(Optional.of(march)));
			return;
		}
		MarchCosts costs = MarchCosts.of(state);
		Optional<Passage> passage = RoutePlanner.passage(state, army,
			craft -> Supply.isWagon(CivilizationsMod.MILITARY.catalog(), craft), from, to);
		Supplier<Optional<March>> byLand = () -> Passage.fastest(passage, from, to,
			(start, end) -> MarchRoute.find(plan.get().sampler(), costs, start, end));
		Supplier<Optional<March>> bySea = () -> fleet instanceof Voyages.Ready ready
			? SeaMarch.find(plan.get().sampler(), costs, from, ready.place(), ready.depth(), to) : Optional.empty();
		CompletableFuture
			.supplyAsync(() -> onlyBySea ? bySea.get() : byLand.get().or(bySea), Util.backgroundExecutor())
			.thenAcceptAsync(then, server);
	}
}
