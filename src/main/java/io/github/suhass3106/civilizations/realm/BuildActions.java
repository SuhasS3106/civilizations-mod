package io.github.suhass3106.civilizations.realm;

import io.github.suhass3106.civilizations.construction.BuildingModels;
import io.github.suhass3106.civilizations.construction.MovingParts;
import io.github.suhass3106.civilizations.construction.PlacementService;
import io.github.suhass3106.civilizations.construction.WorldRoads;
import io.github.suhass3106.civilizations.construction.WorldTerrain;
import io.github.suhass3106.civilizations.network.RealmPayloads.ActionResult;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Right;
import io.github.suhass3106.civilizations.sim.kingdom.Rights;
import io.github.suhass3106.civilizations.sim.military.Roles;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.sim.construction.ConstructionOrders;
import io.github.suhass3106.civilizations.sim.construction.PlacedTemplate;
import io.github.suhass3106.civilizations.sim.construction.Template;
import io.github.suhass3106.civilizations.sim.placement.PlacementValidator.Invalid;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.LoadedLand;
import io.github.suhass3106.civilizations.world.Positions;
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
		ActionResult denied = checkBuildRight(civ, player);
		if (denied != null) {
			return denied;
		}
		return ruled(civ, player).map(village -> upgrade(level, village, buildingId))
			.orElseGet(() -> fail("civilizations.message.no_village"));
	}

	public static ActionResult demolish(ServerPlayer player, int buildingId) {
		ServerLevel level = player.level().getServer().overworld();
		CivServer civ = CivServer.get(level.getServer());
		ActionResult denied = checkBuildRight(civ, player);
		if (denied != null) {
			return denied;
		}
		return ruled(civ, player).map(village -> demolish(level, village, buildingId))
			.orElseGet(() -> fail("civilizations.message.no_village"));
	}

	private static ActionResult checkBuildRight(CivServer civ, ServerPlayer player) {
		PlayerRef ref = new PlayerRef(player.getUUID());
		Optional<Kingdom> kingdom = Roles.kingdomOf(civ.state(), ref);
		if (kingdom.isEmpty()) {
			return fail("civilizations.message.no_village");
		}
		if (!Rights.has(civ.state(), kingdom.get().id, ref, Right.BUILD)) {
			return fail("civilizations.message.no_right", Right.BUILD.name().toLowerCase(Locale.ROOT));
		}
		return null;
	}

	public static Optional<Village> ruled(CivServer civ, ServerPlayer player) {
		return civ.viewSync().villageFor(civ, player);
	}

	public static ActionResult upgrade(ServerLevel level, Village village, int buildingId) {
		CivServer civ = CivServer.get(level.getServer());
		Optional<Building> found = building(village, buildingId);
		if (found.isEmpty()) {
			return fail("civilizations.command.no_such_building", String.valueOf(buildingId));
		}
		Building building = found.get();
		Optional<BuildingDefinition> definition = civ.definitionFor(village, building.definitionId());
		if (definition.isEmpty()) {
			return fail("civilizations.command.unknown_definition", building.definitionId());
		}
		if (building.level() >= definition.get().levels().size()) {
			return invalid(Invalid.NOT_UPGRADABLE);
		}
		int buffer = definition.get().buffer();
		if (!PlacementService.loaded(level, building.footprint(), buffer)) {
			return fail("civilizations.message.site_not_loaded");
		}
		Optional<Template> standing = BuildingModels.standing(level, building);
		Optional<PlacedTemplate> from = standing.map(template -> template.at(building.origin()))
			.map(placed -> new PlacedTemplate(MovingParts.asBuilt(level, placed.blocks()), placed.footprint(),
				placed.entrance(), placed.ledger()));
		Optional<PlacedTemplate> to = standing.flatMap(template ->
			placedUpgrade(civ, definition.get(), building.level() + 1, building, template, village));
		if (from.isEmpty() || to.isEmpty()) {
			return fail("civilizations.command.template_missing", building.definitionId());
		}
		if (!PlacementService.loaded(level, to.get().footprint(), buffer) || !scanAreaLoaded(level, village)) {
			return fail("civilizations.message.site_not_loaded");
		}
		WorldTerrain terrain = new WorldTerrain(level);
		Set<Pos> network = civ.roads().network(level, village);
		ConstructionOrders.Result result = upgradeOrigin(civ, definition.get(), building, standing.get())
			.map(origin -> ConstructionOrders.upgrade(village, building, definition.get(), from.get(), to.get(), origin,
				terrain, network, civ.state().villages, civ.state().rail))
			.orElseGet(() -> ConstructionOrders.upgrade(village, building, definition.get(), from.get(), to.get(),
				terrain, network, civ.state().villages, civ.config(), civ.state().rail));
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
		if (!PlacementService.loaded(level, building.footprint(), buffer)) {
			return fail("civilizations.message.site_not_loaded");
		}
		ConstructionOrders.Result result = ConstructionOrders.demolish(village, building,
			BuildingModels.blocks(level, building), civ.config(), civ.state().rail);
		return ordered(civ, result, "civilizations.command.demolish_ordered", building.id());
	}

	private static Optional<Building> building(Village village, int id) {
		return village.buildings.stream().filter(b -> b.id() == id).findFirst();
	}

	private static Optional<Pos> upgradeOrigin(CivServer civ, BuildingDefinition definition, Building building,
			Template from) {
		if (building.definitionId().equals(Building.TOWN_SQUARE)) {
			return Optional.empty();
		}
		return civ.templates().get(definition.levels().get(building.level()).template(), building.rotation())
			.map(to -> ConstructionOrders.upgradeOrigin(building, from, to));
	}

	private static Optional<PlacedTemplate> placedUpgrade(CivServer civ, BuildingDefinition definition, int level,
			Building building, Template from, Village village) {
		if (!building.definitionId().equals(Building.TOWN_SQUARE)) {
			return upgradeOrigin(civ, definition, building, from).flatMap(origin ->
				civ.templates().get(definition.levels().get(level - 1).template(), building.rotation())
					.map(t -> t.at(origin)));
		}
		String id = definition.levels().get(level - 1).template();
		return civ.templates().get(id, building.rotation()).map(t -> {
			Pos origin = building.origin();
			if (!t.footprint().isEmpty()) {
				int minX = t.footprint().stream().mapToInt(Pos::x).min().orElse(0);
				int maxX = t.footprint().stream().mapToInt(Pos::x).max().orElse(0);
				int minZ = t.footprint().stream().mapToInt(Pos::z).min().orElse(0);
				int maxZ = t.footprint().stream().mapToInt(Pos::z).max().orElse(0);
				origin = new Pos(village.centre.x() - (minX + maxX) / 2, building.origin().y(),
					village.centre.z() - (minZ + maxZ) / 2);
			}
			return t.at(origin);
		});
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
		return LoadedLand.isLoaded(level, village.centre.x() - radius, village.centre.z() - radius,
			village.centre.x() + radius, village.centre.z() + radius);
	}
}
