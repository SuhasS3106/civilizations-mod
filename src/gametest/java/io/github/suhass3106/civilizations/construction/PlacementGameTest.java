package io.github.suhass3106.civilizations.construction;

import com.mojang.datafixers.util.Either;
import io.github.suhass3106.civilizations.rail.StationPorts;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.sim.construction.ConstructionJob;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.sim.placement.PlacementValidator.Invalid;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.RailNode;
import io.github.suhass3106.civilizations.sim.rail.StationGeometry;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;

public final class PlacementGameTest {
	private static final String HOUSE = "civilizations:house";
	private static final String TOWN_HALL = "civilizations:town_hall";

	private static List<Invalid> problems(Either<String, PlacementService.Evaluation> evaluation) {
		return evaluation.right().orElseThrow().problems();
	}

	@GameTest(setupTicks = 0)
	public void entranceOnConnectedPathIsValid(GameTestHelper context) {
		Fixture fixture = new Fixture(context);
		ServerPlayer player = fixture.player();
		try {
			fixture.rule(player, 9101, 200);
			fixture.roadEast(2, 13, 0);
			BlockPos onRoad = fixture.at(5, 0, 1);
			context.assertValueEqual(
				problems(PlacementService.evaluate(player, HOUSE, 1, onRoad.atY(fixture.floorY), 0, false)),
				List.of(), "problems next to the road");
			BlockPos away = fixture.at(5, 0, -4);
			context.assertValueEqual(
				problems(PlacementService.evaluate(player, HOUSE, 1, away.atY(fixture.floorY), 0, false)),
				List.of(Invalid.NOT_ON_ROAD), "problems away from the road");
		} finally {
			fixture.forget();
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void townHallWithEntranceAwayFromPathIsRefusedWithReason(GameTestHelper context) {
		Fixture fixture = new Fixture(context);
		ServerPlayer player = fixture.player();
		try {
			Village village = fixture.rule(player, 9108, 200);
			fixture.roadEast(2, 13, 0);
			BlockPos clearedNextToPath = fixture.at(5, 0, 3).atY(fixture.floorY);
			context.assertValueEqual(
				problems(PlacementService.evaluate(player, TOWN_HALL, 1, clearedNextToPath, 0, false)),
				List.of(Invalid.NOT_ON_ROAD), "problems of the cleared site near the path");
			Either<String, Integer> confirmation = PlacementService.confirm(player, TOWN_HALL, 1, clearedNextToPath, 0, false);
			context.assertValueEqual(confirmation.left().orElse(""),
				"the entrance of the building does not touch the village road", "message");
			context.assertTrue(village.constructionQueue.isEmpty(), "no job queued");
			BlockPos entranceOnPath = fixture.at(5, 0, -10).atY(fixture.floorY);
			context.assertTrue(PlacementService.confirm(player, TOWN_HALL, 1, entranceOnPath, 0, false).right().isPresent(),
				"order with the entrance on the path");
		} finally {
			fixture.forget();
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void isolatedPathPatchDoesNotCount(GameTestHelper context) {
		Fixture fixture = new Fixture(context);
		ServerPlayer player = fixture.player();
		try {
			fixture.rule(player, 9102, 200);
			fixture.roadEast(2, 6, 0);
			fixture.roadEast(20, 22, 10);
			BlockPos nextToPatch = fixture.at(18, 0, 11);
			context.assertValueEqual(
				problems(PlacementService.evaluate(player, HOUSE, 1, nextToPatch.atY(fixture.floorY), 0, false)),
				List.of(Invalid.NOT_ON_ROAD), "problems next to an isolated patch");
		} finally {
			fixture.forget();
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void missingTemplateRefusesWithMessage(GameTestHelper context) {
		Fixture fixture = new Fixture(context);
		ServerPlayer player = fixture.player();
		try {
			Village village = fixture.rule(player, 9103, 200);
			Village before = village.copy();
			Either<String, PlacementService.Evaluation> evaluation = PlacementService.evaluate(
				player, "civilizations:missing_template", 1, fixture.at(5, 0, 1).atY(fixture.floorY), 0, false);
			context.assertValueEqual(evaluation.left().orElse(""), "template civilizations:missing_template/level_1 is missing",
				"message");
			Either<String, Integer> confirmation = PlacementService.confirm(
				player, "civilizations:missing_template", 1, fixture.at(5, 0, 1).atY(fixture.floorY), 0, false);
			context.assertTrue(confirmation.left().isPresent(), "confirm refuses");
			context.assertValueEqual(village, before, "village after the refusal");
		} finally {
			fixture.forget();
		}
		context.succeed();
	}

	@GameTest(setupTicks = 250, maxTicks = 400)
	public void plannedJobSurvivesReload(GameTestHelper context) {
		Fixture fixture = new Fixture(context);
		ServerPlayer player = fixture.player();
		Village village = fixture.rule(player, 9104, 200);
		fixture.roadEast(2, 13, 0);
		Either<String, Integer> confirmation = PlacementService.confirm(
			player, HOUSE, 1, fixture.at(5, 0, 1).atY(fixture.floorY), 0, false);
		context.assertTrue(confirmation.right().isPresent(), "order accepted: " + confirmation.left().orElse(""));
		ConstructionJob job = village.constructionQueue.get(0);
		List<WorkItem> planned = List.copyOf(job.items());
		CompletableFuture<Void> reload = context.getLevel().getServer()
			.reloadResources(context.getLevel().getServer().getPackRepository().getSelectedIds());
		context.succeedWhen(() -> {
			context.assertTrue(reload.isDone(), "reload finished");
			context.assertValueEqual(village.constructionQueue.get(0).items(), planned, "items after the reload");
			fixture.forget();
		});
	}

	@GameTest(setupTicks = 0)
	public void blockTagsLoad(GameTestHelper context) {
		context.assertTrue(Blocks.POPPY.defaultBlockState().is(WorldTerrain.CLEARABLE), "poppy is clearable");
		context.assertTrue(Blocks.OAK_LOG.defaultBlockState().is(WorldTerrain.CLEARABLE), "log is clearable");
		context.assertTrue(Blocks.SHORT_GRASS.defaultBlockState().is(WorldTerrain.CLEARABLE), "grass is clearable");
		context.assertTrue(!Blocks.WATER.defaultBlockState().is(WorldTerrain.CLEARABLE), "water is not clearable");
		context.assertTrue(Blocks.OAK_DOOR.defaultBlockState().is(WorldTerrain.ATTACHMENT), "door is an attachment");
		context.assertTrue(BlockStrings.parse("minecraft:red_bed").orElseThrow().is(WorldTerrain.ATTACHMENT), "bed is an attachment");
		context.assertTrue(Blocks.TORCH.defaultBlockState().is(WorldTerrain.ATTACHMENT), "torch is an attachment");
		context.assertTrue(Blocks.WHEAT.defaultBlockState().is(WorldTerrain.ATTACHMENT), "wheat is an attachment");
		context.assertTrue(Blocks.GRASS_BLOCK.defaultBlockState().is(WorldTerrain.NATURAL_GROUND), "grass block is ground");
		context.assertTrue(!Blocks.STONE_BRICKS.defaultBlockState().is(WorldTerrain.NATURAL_GROUND), "bricks are not ground");
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void legacyBlocksSkipGroundAndRoad(GameTestHelper context) {
		Fixture fixture = new Fixture(context);
		try {
			int y = fixture.floorY;
			Village village = fixture.ruled(9131);
			BlockPos wall = fixture.at(10, 0, 10).atY(y + 1);
			BlockPos torch = fixture.at(11, 0, 10).atY(y + 1);
			BlockPos road = fixture.at(12, 0, 10).atY(y);
			fixture.level.setBlock(fixture.at(10, 0, 10).atY(y), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
			fixture.level.setBlock(wall, Blocks.STONE_BRICKS.defaultBlockState(), 2);
			fixture.level.setBlock(torch, Blocks.TORCH.defaultBlockState(), 2);
			fixture.level.setBlock(road, Blocks.COBBLESTONE.defaultBlockState(), 2);
			Set<Pos> footprint = new HashSet<>();
			for (int x = 10; x <= 12; x++) {
				footprint.add(new Pos(fixture.at(x, 0, 10).getX(), y, fixture.at(x, 0, 10).getZ()));
			}
			Building building = new Building(village.newId(), "civilizations:house", 1,
				new Pos(wall.getX(), y, wall.getZ()), 0, footprint, true, 2, 0);
			Set<Pos> network = Set.of(new Pos(road.getX(), road.getY(), road.getZ()));
			Map<Pos, String> blocks = LegacyScan.blocks(fixture.level, building, network);
			context.assertValueEqual(blocks.get(new Pos(wall.getX(), wall.getY(), wall.getZ())),
				"minecraft:stone_bricks", "wall");
			context.assertValueEqual(blocks.get(new Pos(torch.getX(), torch.getY(), torch.getZ())),
				"minecraft:torch", "torch");
			context.assertValueEqual(blocks.size(), 2, "blocks: " + blocks);
		} finally {
			fixture.forget();
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void orderOverAnotherVillagesBuildingIsRefused(GameTestHelper context) {
		Fixture fixture = new Fixture(context);
		ServerPlayer player = fixture.player();
		Village other = new Village(9107, "Other", new Pos(fixture.base.getX() + 400, fixture.floorY + 1, fixture.base.getZ()), 2L);
		try {
			fixture.rule(player, 9106, 200);
			fixture.roadEast(2, 13, 0);
			BlockPos origin = fixture.at(5, 0, 1).atY(fixture.floorY);
			Set<Pos> footprint = new HashSet<>();
			for (int x = 5; x < 8; x++) {
				for (int z = 1; z < 4; z++) {
					footprint.add(new Pos(fixture.base.getX() + x, fixture.floorY, fixture.base.getZ() + z));
				}
			}
			other.buildings.add(new Building(other.newId(), Building.HOUSE, 1, Positions.toPos(origin), 0, footprint, false, 2, 0));
			fixture.civ.state().villages.add(other);
			context.assertTrue(problems(PlacementService.evaluate(player, HOUSE, 1, origin, 0, false))
				.contains(Invalid.OTHER_VILLAGE), "evaluation names the other village");
			Either<String, Integer> confirmation = PlacementService.confirm(player, HOUSE, 1, origin, 0, true);
			context.assertTrue(confirmation.left().isPresent(), "order refused");
			context.assertTrue(fixture.village.constructionQueue.isEmpty(), "no job queued");
		} finally {
			fixture.civ.state().villages.remove(other);
			fixture.forget();
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void seatMovesToLedgerWhenTownHallIsDone(GameTestHelper context) {
		Fixture fixture = new Fixture(context);
		ServerPlayer player = fixture.player();
		try {
			Village village = fixture.rule(player, 9105, 200);
			fixture.roadEast(2, 13, 0);
			context.assertValueEqual(SeatLocator.seat(fixture.civ, village), village.centre, "seat before the town hall");
			BlockPos origin = fixture.at(5, 0, -10).atY(fixture.floorY);
			Either<String, Integer> confirmation = PlacementService.confirm(player, TOWN_HALL, 1, origin, 0, false);
			context.assertTrue(confirmation.right().isPresent(), "order accepted: " + confirmation.left().orElse(""));
			int jobId = village.constructionQueue.get(0).id;
			fixture.civ.simulation().finishJob(village, jobId);
			Pos expected = new Pos(origin.getX() + 6, origin.getY() + 2, origin.getZ() + 3);
			context.assertValueEqual(SeatLocator.seat(fixture.civ, village), expected, "seat after the town hall");
		} finally {
			fixture.forget();
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void worldRoadsSkipsReservedStationThroatColumns(GameTestHelper context) {
		Fixture fixture = new Fixture(context);
		ServerPlayer player = fixture.player();
		RailNetwork rail = fixture.civ.state().rail;
		RailNode node = new RailNode(rail.newId(), new Vec3d(fixture.base.getX() + 7, fixture.floorY, fixture.base.getZ()),
			CardinalDir.EAST, 9109, 1);
		try {
			Village village = fixture.rule(player, 9109, 200);
			fixture.roadEast(2, 13, 0);
			Pos blocked = new Pos(fixture.base.getX() + 7, 0, fixture.base.getZ());
			rail.nodes.add(node);
			rail.reservedByNode.put(node.id(), Set.of(blocked));
			Set<Pos> network = fixture.civ.roads().network(fixture.level, village);
			context.assertTrue(network.stream().anyMatch(p -> p.x() == fixture.base.getX() + 5), "unreserved road is found");
			context.assertTrue(network.stream().noneMatch(p -> p.x() == blocked.x() && p.z() == blocked.z()),
				"reserved column is excluded from road network");
		} finally {
			rail.nodes.remove(node);
			rail.reservedByNode.remove(node.id());
			fixture.civ.roads().clear();
			fixture.forget();
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void newStationWithOverlappingThroatIsRefused(GameTestHelper context) {
		Fixture fixture = new Fixture(context);
		ServerPlayer player = fixture.player();
		RailNetwork rail = fixture.civ.state().rail;
		RailNode other = new RailNode(rail.newId(), new Vec3d(0, 0, 0), CardinalDir.WEST, 9111, 99);
		try {
			Village village = fixture.rule(player, 9110, 2000);
			village.buildRadius = 200;
			fixture.roadEast(2, 13, 0);
			BlockPos origin = fixture.at(5, 0, 1).atY(fixture.floorY);
			BuildingDefinition stationDef = fixture.civ.definitions().get(StationPorts.STATION).orElseThrow();
			var lvl5Template = fixture.civ.templates().get(stationDef.level(5).orElseThrow().template(), 0).orElseThrow();
			Set<Pos> throat = StationGeometry.reservedColumns(
				StationGeometry.worldPorts(lvl5Template.trackPorts(), Positions.toPos(origin)));
			Pos firstCol = throat.iterator().next();
			Pos throatSpot = new Pos(firstCol.x(), fixture.floorY, firstCol.z());
			Building blocking = new Building(village.newId(), Building.HOUSE, 1, throatSpot, 0, Set.of(throatSpot), false, 2, 0);
			village.buildings.add(blocking);
			context.assertTrue(problems(PlacementService.evaluate(player, StationPorts.STATION, 1, origin, 0, false))
				.contains(Invalid.TRACKS_BLOCKED), "throat over building refused");
			context.assertTrue(PlacementService.evaluate(player, StationPorts.STATION, 1, origin, 0, false).right()
				.orElseThrow().trackBlockers().size() == 1, "throat blocker is named");
			context.assertTrue(PlacementService.confirm(player, StationPorts.STATION, 1, origin, 0, true).left().isPresent(),
				"confirm refuses throat overlap even with demolishConfirmed");

			village.buildings.remove(blocking);
			rail.nodes.add(other);
			rail.reservedByNode.put(other.id(), Set.of(firstCol));
			context.assertTrue(problems(PlacementService.evaluate(player, StationPorts.STATION, 1, origin, 0, false))
				.contains(Invalid.RAIL_RESERVED), "throat over other station throat refused");
			context.assertTrue(PlacementService.confirm(player, StationPorts.STATION, 1, origin, 0, false).left().isPresent(),
				"confirm refuses overlapping station throat");
		} finally {
			rail.nodes.remove(other);
			rail.reservedByNode.remove(other.id());
			fixture.forget();
		}
		context.succeed();
	}
}
