package io.github.suhass3106.civilizations.growth;

import io.github.suhass3106.civilizations.construction.BuildingModels;
import io.github.suhass3106.civilizations.construction.WorldRoads;
import io.github.suhass3106.civilizations.construction.WorldTerrain;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.sim.construction.ConstructionOrders;
import io.github.suhass3106.civilizations.sim.construction.Cost;
import io.github.suhass3106.civilizations.sim.construction.LevelDefinition;
import io.github.suhass3106.civilizations.sim.growth.OutpostNeeds;
import io.github.suhass3106.civilizations.sim.growth.SiteSearch;
import io.github.suhass3106.civilizations.sim.kingdom.Claims;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

public final class OutpostService {
	private OutpostService() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(OutpostService::tick);
	}

	private static void tick(MinecraftServer server) {
		List<Village> outposts = CivServer.get(server).state().villages.stream()
			.filter(v -> v.kind == VillageKind.OUTPOST && GrowthService.isTurnOf(v, server.getTickCount()))
			.toList();
		outposts.forEach(outpost -> runNow(server.overworld(), outpost));
		KingClaims.tick(server.overworld(), CivServer.get(server));
	}

	public static boolean runNow(ServerLevel level, Village outpost) {
		CivServer civ = CivServer.get(level.getServer());
		if (!WorldRoads.isScanAreaLoaded(level, outpost)) {
			return FarOutposts.grow(civ, outpost);
		}
		Optional<BuildingDefinition> needed = OutpostNeeds.next(civ.state(), outpost)
			.flatMap(civ.definitions()::get)
			.filter(definition -> hasTemplate(civ, definition));
		Optional<Village> payer = Claims.payer(civ.state(), outpost);
		return needed.isPresent() && payer.isPresent()
			&& canPay(payer.get(), needed.get()) && order(level, civ, outpost, payer.get(), needed.get());
	}

	private static boolean hasTemplate(CivServer civ, BuildingDefinition definition) {
		return definition.level(1).flatMap(first -> civ.templates().get(first.template(), 0)).isPresent();
	}

	private static boolean canPay(Village payer, BuildingDefinition definition) {
		return Cost.canPayAll(definition.levels().getFirst().cost(), payer);
	}

	private static boolean order(ServerLevel level, CivServer civ, Village outpost, Village payer,
			BuildingDefinition definition) {
		LevelDefinition first = definition.levels().getFirst();
		Set<Pos> network = civ.roads().network(level, outpost);
		Optional<SiteSearch.Site> found = SiteSearch.find(outpost, payer, first, definition.buffer(),
			GrowthService.rotations(civ, first), network, civ.config().growthSiteTries(), civ.state().villages,
			civ.state().rail);
		if (found.isEmpty()) {
			return false;
		}
		SiteSearch.Site site = found.get();
		ConstructionOrders.Result result = ConstructionOrders.build(outpost, payer, definition, 1, site.placed(),
			site.origin(), site.rotation(), network, false,
			building -> BuildingModels.blocks(level, building), new WorldTerrain(level), civ.config());
		civ.markDirty();
		return result instanceof ConstructionOrders.Ordered;
	}
}
