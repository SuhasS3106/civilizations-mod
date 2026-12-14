package io.github.suhass3106.civilizations.realm;

import io.github.suhass3106.civilizations.construction.PlacementService;
import io.github.suhass3106.civilizations.construction.WorldRoads;
import io.github.suhass3106.civilizations.construction.WorldTerrain;
import io.github.suhass3106.civilizations.network.RealmPayloads.ActionResult;
import io.github.suhass3106.civilizations.sim.rail.train.RailRules;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.sim.construction.ConstructionOrders;
import io.github.suhass3106.civilizations.sim.construction.PlacedTemplate;
import io.github.suhass3106.civilizations.sim.placement.PlacementValidator.Invalid;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class BuildActions {
	private BuildActions() {
	}

	public static ActionResult fail(String key, String... args) {
		return new ActionResult(false, key, List.of(args));
	}

	public static ActionResult upgrade(ServerPlayer player, int buildingId) {
		ServerLevel level = player.level().getServer().overworld();
		CivServer civ = CivServer.get(level.getServer());
		return ruled(civ, player).map(village -> upgrade(level, village, buildingId))
			.orElseGet(() -> fail("civilizations.message.no_village"));
	}

	public static ActionResult demolish(ServerPlayer player, int buildingId) {
		ServerLevel level = player.level().getServer().overworld();
		CivServer civ = CivServer.get(level.getServer());
		return ruled(civ, player).map(village -> demolish(level, village, buildingId))
			.orElseGet(() -> fail("civilizations.message.no_village"));
	}

	public static Optional<Village> ruled(CivServer civ, ServerPlayer player) {
		return Villages.ruledBy(civ.state(), new PlayerRef(player.getUUID()));
	}

	public static ActionResult upgrade(ServerLevel level, Village village, int buildingId) {
		CivServer civ = CivServer.get(level.getServer());
		Optional<Building> found = building(village, buildingId);
		if (found.isEmpty()) {
			return fail("civilizations.command.no_such_building", String.valueOf(buildingId));
		}
		Building building = found.get();
		Optional<BuildingDefinition> definition = civ.definitions().get(building.definitionId());
		if (definition.isEmpty()) {
			return fail("civilizations.command.unknown_definition", building.definitionId());
		}
		if (building.legacy() || building.level() >= definition.get().levels().size()) {
			return invalid(Invalid.NOT_UPGRADABLE);
		}
		Optional<PlacedTemplate> from = placed(civ, definition.get(), building.level(), building);
		Optional<PlacedTemplate> to = placed(civ, definition.get(), building.level() + 1, building);
		if (from.isEmpty() || to.isEmpty()) {
			return fail("civilizations.command.template_missing", building.definitionId());
		}
		int buffer = definition.get().buffer();
		if (!loaded(level, to.get().footprint(), buffer) || !scanAreaLoaded(level, village)) {
			return fail("civilizations.message.site_not_loaded");
		}
		if (RailRules.stationBusy(civ.state().rail, village.id, building.id())) {
			return invalid(Invalid.STATION_BUSY);
		}
		ConstructionOrders.Result result = ConstructionOrders.upgrade(village, building, definition.get(), from.get(),
			to.get(), new WorldTerrain(level), civ.roads().network(level, village), civ.state().villages,
			civ.config());
		return ordered(civ, result, "civilizations.command.upgrade_ordered", building.id());
	}

	public static ActionResult demolish(ServerLevel level, Village village, int buildingId) {
		CivServer civ = CivServer.get(level.getServer());
		Optional<Building> found = building(village, buildingId);
		if (found.isEmpty()) {
			return fail("civilizations.command.no_such_building", String.valueOf(buildingId));
		}
		Building building = found.get();
		int buffer = civ.definitions().get(building.definitionId()).map(BuildingDefinition::buffer).orElse(0);
		if (!loaded(level, building.footprint(), buffer)) {
			return fail("civilizations.message.site_not_loaded");
		}
		if (RailRules.stationBusy(civ.state().rail, village.id, building.id())) {
			return invalid(Invalid.STATION_BUSY);
		}
		ConstructionOrders.Result result = ConstructionOrders.demolish(village, building,
			PlacementService.blocksOf(level, village, building), civ.config());
		return ordered(civ, result, "civilizations.command.demolish_ordered", building.id());
	}

	private static Optional<Building> building(Village village, int id) {
		return village.buildings.stream().filter(b -> b.id() == id).findFirst();
	}

	private static Optional<PlacedTemplate> placed(CivServer civ, BuildingDefinition definition, int level,
			Building building) {
		String id = definition.levels().get(level - 1).template();
		return civ.templates().get(id, building.rotation()).map(t -> t.at(building.origin()));
	}

	private static ActionResult ordered(CivServer civ, ConstructionOrders.Result result, String key, int buildingId) {
		return switch (result) {
			case ConstructionOrders.Ordered ordered -> {
				civ.markDirty();
				yield new ActionResult(true, key, List.of(String.valueOf(buildingId),
					String.valueOf(ordered.jobIds().get(0))));
			}
			case ConstructionOrders.Rejected rejected -> invalid(rejected.problems().get(0));
		};
	}

	private static ActionResult invalid(Invalid problem) {
		return fail("civilizations.invalid." + problem.name().toLowerCase(Locale.ROOT));
	}

	private static boolean scanAreaLoaded(ServerLevel level, Village village) {
		int radius = village.buildRadius + WorldRoads.SCAN_MARGIN;
		return chunksLoaded(level, village.centre.x() - radius, village.centre.z() - radius,
			village.centre.x() + radius, village.centre.z() + radius);
	}

	private static boolean loaded(ServerLevel level, Set<Pos> footprint, int buffer) {
		int minX = footprint.stream().mapToInt(Pos::x).min().orElse(0) - buffer;
		int minZ = footprint.stream().mapToInt(Pos::z).min().orElse(0) - buffer;
		int maxX = footprint.stream().mapToInt(Pos::x).max().orElse(0) + buffer;
		int maxZ = footprint.stream().mapToInt(Pos::z).max().orElse(0) + buffer;
		return chunksLoaded(level, minX, minZ, maxX, maxZ);
	}

	private static boolean chunksLoaded(ServerLevel level, int minX, int minZ, int maxX, int maxZ) {
		for (int cx = minX >> 4; cx <= maxX >> 4; cx++) {
			for (int cz = minZ >> 4; cz <= maxZ >> 4; cz++) {
				if (level.getChunkSource().getChunkNow(cx, cz) == null) {
					return false;
				}
			}
		}
		return true;
	}
}
