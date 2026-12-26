package io.github.suhass3106.civilizations.realm;

import io.github.suhass3106.civilizations.construction.PlacementService;
import io.github.suhass3106.civilizations.construction.WorldTerrain;
import io.github.suhass3106.civilizations.growth.GrowthService;
import io.github.suhass3106.civilizations.network.RealmPayloads.ActionResult;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.sim.construction.ConstructionOrders;
import io.github.suhass3106.civilizations.sim.construction.LevelDefinition;
import io.github.suhass3106.civilizations.sim.construction.StandingBlocks;
import io.github.suhass3106.civilizations.sim.growth.OutpostNeeds;
import io.github.suhass3106.civilizations.sim.growth.SiteSearch;
import io.github.suhass3106.civilizations.sim.kingdom.ClaimRefusal;
import io.github.suhass3106.civilizations.sim.kingdom.Claims;
import io.github.suhass3106.civilizations.sim.kingdom.OutpostGround;
import io.github.suhass3106.civilizations.sim.kingdom.Territory;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class ClaimActions {
	private static final int NEEDED_RADIUS = 64;
	private static final int NO_VILLAGE = -1;

	private ClaimActions() {
	}

	public static ActionResult claim(ServerPlayer player, Village village, String districtKey) {
		ServerLevel overworld = player.level().getServer().overworld();
		CivServer civ = CivServer.get(overworld.getServer());
		Pos ruler = Positions.toPos(player.blockPosition());
		if (player.level() != overworld) {
			return refused(ClaimRefusal.NOT_THERE);
		}
		PlayerRef claimant = new PlayerRef(player.getUUID());
		if (!LandSurvey.ready(civ, overworld, claimant, ruler)) {
			return refused(ClaimRefusal.SURVEYING);
		}
		Optional<Territory.District> under = LandSurvey.claimAt(civ, overworld, claimant, ruler)
			.filter(district -> district.key().equals(districtKey));
		if (under.isEmpty()) {
			return refused(ClaimRefusal.NOT_THERE);
		}
		Optional<Village> parent = Claims.payer(civ.state(), village);
		if (parent.isEmpty()) {
			return BuildActions.fail("civilizations.message.no_village");
		}
		return claim(overworld, civ, parent.get(), under.get(), ruler);
	}

	public static ActionResult claim(ServerLevel overworld, CivServer civ, Village parent,
			Territory.District district, Pos ruler) {
		Optional<Territory.Holder> holder = civ.territory().holder(civ, overworld, district.key());
		Optional<ClaimRefusal> refusal = Claims.refusal(civ.state(), district, holder, parent, ruler);
		if (refusal.isPresent()) {
			return refused(refusal.get());
		}
		if (!areaLoaded(overworld, ruler)) {
			return BuildActions.fail("civilizations.message.site_not_loaded");
		}
		Optional<BuildingDefinition> definition = prepaidOutpost(civ);
		if (definition.isEmpty()) {
			return BuildActions.fail("civilizations.command.template_missing", OutpostNeeds.OUTPOST);
		}
		WorldTerrain terrain = new WorldTerrain(overworld);
		Optional<OutpostGround> ground = OutpostGround.find(terrain, ruler,
			pos -> LandSurvey.isOn(civ, overworld, district.key(), pos));
		Optional<SiteSearch.Site> site = ground.flatMap(found -> site(civ, definition.get(), found, Set.of()));
		if (site.isEmpty()) {
			return refused(ClaimRefusal.NO_FLAT_GROUND);
		}
		return switch (Claims.start(civ.state(), district, holder, parent, ground.get().centre(),
				civ.state().lastTick / Simulation.DAY_TICKS)) {
			case Claims.Refused refused -> refused(refused.reason());
			case Claims.Started started -> {
				Village outpost = Villages.byId(civ.state(), started.villageId()).orElseThrow();
				order(civ, terrain, outpost, definition.get(), ground.get(), site.get());
				yield new ActionResult(true, "civilizations.claim.started",
					List.of(outpost.name, String.valueOf(outpost.centre.x()), String.valueOf(outpost.centre.z())));
			}
		};
	}

	static boolean areaLoaded(ServerLevel overworld, Pos middle) {
		return PlacementService.chunksLoaded(overworld, middle.x() - NEEDED_RADIUS, middle.z() - NEEDED_RADIUS,
			middle.x() + NEEDED_RADIUS, middle.z() + NEEDED_RADIUS);
	}

	static Optional<BuildingDefinition> prepaidOutpost(CivServer civ) {
		return civ.definitions().get(OutpostNeeds.OUTPOST)
			.filter(definition -> definition.level(1)
				.flatMap(first -> civ.templates().get(first.template(), 0)).isPresent())
			.map(definition -> {
				LevelDefinition first = definition.levels().getFirst();
				return new BuildingDefinition(definition.id(), definition.category(), List.of(new LevelDefinition(
					first.template(), first.variants(), List.of(), first.requires(), first.effects())),
					definition.buffer());
			});
	}

	static Village plannedOutpost(OutpostGround ground) {
		Village planned = new Village(NO_VILLAGE, "", ground.centre(), 0);
		planned.kind = VillageKind.OUTPOST;
		planned.buildRadius = Claims.OUTPOST_BUILD_RADIUS;
		return planned;
	}

	static Optional<SiteSearch.Site> site(CivServer civ, BuildingDefinition definition, OutpostGround ground,
			Set<Pos> takenColumns) {
		Village planned = plannedOutpost(ground);
		LevelDefinition first = definition.levels().getFirst();
		return SiteSearch.find(planned, planned, first, definition.buffer(), GrowthService.rotations(civ, first),
			ground.track(), civ.config().growthSiteTries(), civ.state().villages, civ.state().rail, takenColumns);
	}

	static void order(CivServer civ, WorldTerrain terrain, Village outpost, BuildingDefinition definition,
			OutpostGround ground, SiteSearch.Site site) {
		outpost.backlog.addAll(ground.trackWork(terrain));
		ConstructionOrders.Result result = ConstructionOrders.build(outpost, definition, 1, site.placed(),
			site.origin(), site.rotation(), ground.track(), false, building -> StandingBlocks.NONE, terrain, civ.config());
		if (result instanceof ConstructionOrders.Rejected rejected) {
			throw new IllegalStateException("outpost site changed while ordering: " + rejected.problems());
		}
	}

	private static ActionResult refused(ClaimRefusal reason) {
		return BuildActions.fail(reason.textKey());
	}
}
