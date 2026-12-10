package io.github.suhass3106.civilizations.construction;

import com.mojang.datafixers.util.Either;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.ConstructionJob;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.sim.placement.PlacementValidator.Invalid;
import java.util.List;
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
	public void seatMovesToLedgerWhenTownHallIsDone(GameTestHelper context) {
		Fixture fixture = new Fixture(context);
		ServerPlayer player = fixture.player();
		try {
			Village village = fixture.rule(player, 9105, 200);
			fixture.roadEast(2, 13, 0);
			context.assertValueEqual(SeatLocator.seat(fixture.civ, village), village.centre, "seat before the town hall");
			BlockPos origin = fixture.at(5, 0, 1).atY(fixture.floorY);
			Either<String, Integer> confirmation = PlacementService.confirm(player, TOWN_HALL, 1, origin, 0, false);
			context.assertTrue(confirmation.right().isPresent(), "order accepted: " + confirmation.left().orElse(""));
			int jobId = village.constructionQueue.get(0).id;
			fixture.civ.simulation().finishJob(village, jobId);
			Pos expected = new Pos(origin.getX() + 3, origin.getY() + 1, origin.getZ() + 3);
			context.assertValueEqual(SeatLocator.seat(fixture.civ, village), expected, "seat after the town hall");
		} finally {
			fixture.forget();
		}
		context.succeed();
	}
}
