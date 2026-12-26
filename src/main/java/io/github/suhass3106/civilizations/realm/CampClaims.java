package io.github.suhass3106.civilizations.realm;

import com.mojang.datafixers.util.Either;
import io.github.suhass3106.civilizations.construction.PlacementService;
import io.github.suhass3106.civilizations.construction.WorldTerrain;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.sim.construction.ConstructionOrders;
import io.github.suhass3106.civilizations.sim.construction.PlacedTemplate;
import io.github.suhass3106.civilizations.sim.construction.StandingBlocks;
import io.github.suhass3106.civilizations.sim.growth.OutpostNeeds;
import io.github.suhass3106.civilizations.sim.growth.SiteSearch;
import io.github.suhass3106.civilizations.sim.kingdom.ClaimRefusal;
import io.github.suhass3106.civilizations.sim.kingdom.Claims;
import io.github.suhass3106.civilizations.sim.kingdom.OutpostGround;
import io.github.suhass3106.civilizations.sim.kingdom.Territory;
import io.github.suhass3106.civilizations.sim.placement.EntranceSide;
import io.github.suhass3106.civilizations.sim.placement.PlacementValidator;
import io.github.suhass3106.civilizations.sim.placement.PlacementValidator.Invalid;
import io.github.suhass3106.civilizations.sim.placement.RoadNetwork;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.server.level.ServerLevel;

public final class CampClaims {
	public record Plan(Village parent, Territory.District district, OutpostGround ground, BuildingDefinition outpost,
			SiteSearch.Site outpostSite) {
		public Village emptyOutpost() {
			return ClaimActions.plannedOutpost(ground);
		}
	}

	private CampClaims() {
	}

	public static boolean isOnLandOf(ServerLevel overworld, CivServer civ, Village village, Pos pos) {
		return village.kind == VillageKind.OUTPOST && LandSurvey.isOn(civ, overworld, village.districtKey, pos);
	}

	public static Either<ClaimRefusal, Plan> plan(ServerLevel overworld, CivServer civ, PlayerRef player, Village parent,
			BuildingDefinition camp, PlacedTemplate site) {
		Pos entrance = site.entrance();
		if (!LandSurvey.ready(civ, overworld, player, entrance) || !ClaimActions.areaLoaded(overworld, entrance)) {
			return Either.left(ClaimRefusal.SURVEYING);
		}
		Optional<Territory.District> under = LandSurvey.campLandAt(civ, overworld, player, camp.id(), entrance);
		if (under.isEmpty()) {
			return Either.left(ClaimRefusal.NOT_RESOURCE_LAND);
		}
		Territory.District district = under.get();
		if (!civ.territory().holderReady(civ, overworld, district.key())) {
			return Either.left(ClaimRefusal.SURVEYING);
		}
		Optional<ClaimRefusal> refusal = Claims.refusal(civ.state(), district,
			civ.territory().holder(civ, overworld, district.key()), parent, entrance);
		if (refusal.isPresent()) {
			return Either.left(refusal.get());
		}
		if (!OutpostNeeds.campFor(district.resource()).equals(camp.id())) {
			return Either.left(ClaimRefusal.WRONG_CAMP);
		}
		return ClaimActions.prepaidOutpost(civ)
			.flatMap(outpost -> beside(overworld, civ, parent, camp, site, district, outpost))
			.<Either<ClaimRefusal, Plan>>map(Either::right)
			.orElseGet(() -> Either.left(ClaimRefusal.NO_FLAT_GROUND));
	}

	private static Optional<Plan> beside(ServerLevel overworld, CivServer civ, Village parent, BuildingDefinition camp,
			PlacedTemplate site, Territory.District district, BuildingDefinition outpost) {
		Set<Pos> columns = site.footprint().stream().map(p -> new Pos(p.x(), 0, p.z())).collect(Collectors.toSet());
		return EntranceSide.outward(columns, site.entrance()).flatMap(outward ->
			OutpostGround.beside(new WorldTerrain(overworld), site.entrance(), outward,
					pos -> LandSurvey.isOn(civ, overworld, district.key(), pos))
				.filter(ground -> holds(ground, camp, site))
				.flatMap(ground -> ClaimActions.site(civ, outpost, ground, columns)
					.map(place -> new Plan(parent, district, ground, outpost, place)).stream())
				.findFirst());
	}

	private static boolean holds(OutpostGround ground, BuildingDefinition camp, PlacedTemplate site) {
		Village planned = ClaimActions.plannedOutpost(ground);
		List<Invalid> problems = PlacementValidator.validate(planned, camp.levels().getFirst(), site.footprint(),
			site.entrance(), ground.track(), camp.buffer(), false);
		return RoadNetwork.touches(site.entrance(), ground.track())
			&& Collections.disjoint(problems, Set.of(Invalid.OUTSIDE_RADIUS, Invalid.OVERLAPS_CENTRE));
	}

	public static Either<ClaimRefusal, Village> start(ServerLevel overworld, CivServer civ, Plan plan,
			BuildingDefinition camp, int level, PlacedTemplate site, Pos origin, int rotation) {
		Claims.ClaimResult result = Claims.start(civ.state(), plan.district(),
			civ.territory().holder(civ, overworld, plan.district().key()), plan.parent(), plan.ground().centre(),
			civ.state().lastTick / Simulation.DAY_TICKS);
		return switch (result) {
			case Claims.Refused refused -> Either.left(refused.reason());
			case Claims.Started started -> {
				Village outpost = Villages.byId(civ.state(), started.villageId()).orElseThrow();
				WorldTerrain terrain = new WorldTerrain(overworld);
				ClaimActions.order(civ, terrain, outpost, plan.outpost(), plan.ground(), plan.outpostSite());
				ConstructionOrders.Result ordered = ConstructionOrders.build(outpost, plan.parent(), camp, level, site,
					origin, rotation, plan.ground().track(), false, building -> StandingBlocks.NONE, terrain, civ.config());
				if (ordered instanceof ConstructionOrders.Rejected rejected) {
					throw new IllegalStateException("camp site changed while ordering: "
						+ PlacementService.describeAll(rejected.problems()));
				}
				yield Either.right(outpost);
			}
		};
	}
}
