package io.github.suhass3106.civilizations.world;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.air.AirDrop;
import io.github.suhass3106.civilizations.sim.military.air.SampledGround;
import io.github.suhass3106.civilizations.sim.military.craft.Voyages;
import io.github.suhass3106.civilizations.sim.military.march.March;
import io.github.suhass3106.civilizations.sim.military.march.MarchCosts;
import io.github.suhass3106.civilizations.sim.military.march.MarchRoute;
import io.github.suhass3106.civilizations.sim.military.march.RoutePlanner;
import io.github.suhass3106.civilizations.sim.military.march.TrainMarch;
import io.github.suhass3106.civilizations.sim.military.march.SeaMarch;
import io.github.suhass3106.civilizations.sim.military.march.Supply;
import io.github.suhass3106.civilizations.sim.military.portal.Passage;
import io.github.suhass3106.civilizations.sim.military.tactic.Landing;
import io.github.suhass3106.civilizations.sim.military.tactic.LandingSearch;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.worldgen.WorldPlan;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Util;

public record LandRoutes(MinecraftServer server) implements RoutePlanner {
	@Override
	public void plan(CivWorldState state, Army army, Vec3d from, Vec3d to, Consumer<March> then) {
		find(state, army, from, to, route -> route.ifPresent(then));
	}

	@Override
	public void planAttack(CivWorldState state, Army army, Vec3d from, Vec3d to, Village town, Consumer<March> byLand,
			Consumer<Optional<Landing>> bySea) {
		find(state, army, from, to, route ->
			route.ifPresentOrElse(byLand, () -> findLanding(state, army, town, bySea)));
	}

	@Override
	public Optional<AirDrop.Ground> ground() {
		return WorldPlan.of(server.overworld()).map(plan -> new SampledGround(plan.sampler()));
	}

	public void findLanding(CivWorldState state, Army army, Village town, Consumer<Optional<Landing>> then) {
		Optional<LandingSearch> search =
			LandingSearch.of(state, CivilizationsMod.MILITARY.catalog(), army.id, town);
		Optional<WorldPlan> plan = WorldPlan.of(server.overworld());
		if (search.isEmpty() || plan.isEmpty()) {
			then.accept(Optional.empty());
			return;
		}
		Background.compute("The landing search", Util.backgroundExecutor(), server,
			() -> search.get().find(plan.get().sampler()), then, Optional.empty());
	}

	public void find(CivWorldState state, Army army, Vec3d from, Vec3d to, Consumer<Optional<March>> then) {
		findWithShips(state, army, new Voyages.Refused(Voyages.NO_SHIP), false, from, to, then);
	}

	public void findWithShips(CivWorldState state, Army army, Voyages.Result fleet, boolean onlyBySea, Vec3d from,
			Vec3d to, Consumer<Optional<March>> then) {
		Optional<WorldPlan> plan = WorldPlan.of(server.overworld());
		if (plan.isEmpty() && onlyBySea) {
			then.accept(Optional.empty());
			return;
		}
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
		Background.compute("The route search", Util.backgroundExecutor(), server,
			() -> onlyBySea ? bySea.get() : byLand.get().or(bySea),
			route -> then.accept(onlyBySea ? route : TrainMarch.planTroopTrain(state, army, from, to,
				CivServer.get(server).railSettings(), route)), Optional.<March>empty());
	}
}
