package io.github.suhass3106.civilizations.construction;

import com.mojang.datafixers.util.Either;
import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.network.CivPayloads.PlacementQuery;
import io.github.suhass3106.civilizations.network.CivPayloads.PlacementVerdict;
import io.github.suhass3106.civilizations.network.PlacementPayloadHandler;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.sim.construction.WorkKind;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.placement.PlacementValidator.Invalid;
import io.github.suhass3106.civilizations.world.ForcedChunks;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class DockGameTest {
	private static final String DOCK = "civilizations:dock";
	private static final int COAST = 34;
	private static final int DOCK_X = 2;
	private static final int DOCK_Z = 22;
	private static final int ENTRANCE_X = DOCK_X + 16;
	private static final int ENTRANCE_Z = DOCK_Z + 23;
	private static final int TOWN_X = 70;
	private static final int TOWN_Z = 130;
	private static final int WALL = 10;
	private static final int FAR_EAST = 84;
	private static final int FAR_SOUTH = 144;

	private static Fixture coast(GameTestHelper h, int offsetX, int depth) {
		Fixture fixture = new Fixture(h, offsetX);
		for (int x = Fixture.FLOOR_MIN; x <= Fixture.FLOOR_MAX; x++) {
			for (int z = Fixture.FLOOR_MIN; z < COAST; z++) {
				for (int down = 1; down <= depth; down++) {
					fixture.level.setBlock(fixture.at(x, -down, z), Blocks.WATER.defaultBlockState(), 2);
				}
			}
		}
		for (int x = ENTRANCE_X - 2; x <= ENTRANCE_X + 2; x++) {
			fixture.level.setBlock(fixture.at(x, -1, ENTRANCE_Z + 1), Blocks.DIRT_PATH.defaultBlockState(), 2);
		}
		return fixture;
	}

	private static Either<String, PlacementService.Evaluation> evaluate(Fixture fixture, ServerPlayer player) {
		return PlacementService.evaluate(player, DOCK, 1, aimed(fixture), 0, false);
	}

	private static BlockPos aimed(Fixture fixture) {
		return fixture.at(DOCK_X, 0, DOCK_Z).atY(fixture.floorY);
	}

	private static void prepare(Fixture fixture, ServerPlayer player, int villageId) {
		fixture.rule(player, villageId, 1000);
		fixture.village.stockpile.setCapacity(1000);
		fixture.village.stockpile.add(Goods.WOOD, 200);
		BlockPos centre = fixture.at(ENTRANCE_X, 0, ENTRANCE_Z + 8);
		for (int z = ENTRANCE_Z + 1; z <= ENTRANCE_Z + 8; z++) {
			fixture.level.setBlock(fixture.at(ENTRANCE_X, -1, z), Blocks.DIRT_PATH.defaultBlockState(), 2);
		}
		fixture.village.centre = new Pos(centre.getX(), centre.getY(), centre.getZ());
		fixture.village.buildRadius = 80;
		fixture.civ.roads().clear();
	}

	@GameTest(setupTicks = 0)
	public void dockTakesTheHeightOfTheWater(GameTestHelper h) {
		Fixture fixture = coast(h, 7641, 3);
		ServerPlayer player = fixture.player();
		prepare(fixture, player, 9991);
		PlacementService.Evaluation evaluation = evaluate(fixture, player).right().orElseThrow();
		h.assertValueEqual(evaluation.problems(), List.of(), "problems of a dock at the coast");
		h.assertValueEqual(evaluation.origin().getY(), fixture.floorY - 2, "height of the lowest layer");
		h.assertValueEqual(evaluation.site().entrance().y(), fixture.floorY + 1, "height of the entrance");
		BlockPos aimed = aimed(fixture);
		PlacementVerdict verdict = PlacementPayloadHandler.answer(player, new PlacementQuery(DOCK, 1, aimed, 0))
			.orElseThrow();
		h.assertValueEqual(verdict.origin(), aimed, "aimed place in the answer");
		h.assertValueEqual(verdict.shownAt(aimed), aimed.atY(fixture.floorY - 2), "place of the ghost");
		h.succeed();
	}

	private static Fixture farTown(GameTestHelper h, int offsetX, int villageId, ServerPlayer player) {
		Fixture fixture = coast(h, offsetX, 3);
		for (int cx = fixture.at(Fixture.FLOOR_MIN, 0, 0).getX() >> 4; cx <= fixture.at(FAR_EAST, 0, 0).getX() >> 4; cx++) {
			for (int cz = fixture.base.getZ() >> 4; cz <= fixture.at(0, 0, FAR_SOUTH).getZ() >> 4; cz++) {
				ForcedChunks.force(fixture.level, cx, cz);
			}
		}
		for (int x = Fixture.FLOOR_MIN; x <= FAR_EAST; x++) {
			for (int z = x > Fixture.FLOOR_MAX ? Fixture.FLOOR_MIN : Fixture.FLOOR_MAX + 1; z <= FAR_SOUTH; z++) {
				for (int y = -1; y < Fixture.AIR_HEIGHT; y++) {
					fixture.level.setBlock(fixture.at(x, y, z),
						(y < 0 ? Blocks.STONE : Blocks.AIR).defaultBlockState(), 2);
				}
			}
		}
		for (int x = ENTRANCE_X - 2; x <= ENTRANCE_X + 2; x++) {
			fixture.level.setBlock(fixture.at(x, -1, ENTRANCE_Z + 1), Blocks.STONE.defaultBlockState(), 2);
		}
		fixture.rule(player, villageId, 1000);
		fixture.village.stockpile.setCapacity(1000);
		fixture.village.stockpile.add(Goods.WOOD, 200);
		BlockPos centre = fixture.at(TOWN_X, 0, TOWN_Z);
		fixture.village.centre = new Pos(centre.getX(), centre.getY(), centre.getZ());
		fixture.village.buildRadius = 12;
		fixture.roadEast(TOWN_X - 5, TOWN_X + 5, TOWN_Z);
		fixture.civ.roads().clear();
		return fixture;
	}

	@GameTest(setupTicks = 0)
	public void farDockGetsAnLShapedPathToTheTown(GameTestHelper h) {
		ServerPlayer player = h.makeMockServerPlayerInLevel();
		Fixture fixture = farTown(h, 16_600, 29991, player);
		PlacementService.Evaluation evaluation = evaluate(fixture, player).right().orElseThrow();
		h.assertValueEqual(evaluation.problems(), List.of(), "problems of a far dock");
		h.assertValueEqual(evaluation.path().corners(), 1, "corners of the path");
		PlacementVerdict verdict = PlacementPayloadHandler.answer(player,
			new PlacementQuery(DOCK, 1, aimed(fixture), 0)).orElseThrow();
		h.assertValueEqual(verdict.pathBoxes().size(), 4, "corners of the two legs in the preview");
		h.assertTrue(PlacementService.confirm(player, DOCK, 1, aimed(fixture), 0, false).right().isPresent(),
			"the order is refused");
		h.assertValueEqual(fixture.village.paths, evaluation.path().blocks(), "path of the town");
		FarDocks.build(fixture.level, fixture.civ, fixture.village);
		FarDocks.assertPathInTheNetwork(h, fixture.level, fixture.civ, fixture.village);
		h.succeed();
	}

	private static WorkItem stoneAtTheDock(Fixture fixture) {
		return new WorkItem(WorkKind.PLACE, Positions.toPos(fixture.at(ENTRANCE_X + 3, 0, ENTRANCE_Z + 2)),
			"minecraft:stone", 1);
	}

	private static double awayFromThePath(Fixture fixture, CitizenEntity body) {
		Pos feet = Positions.toPos(body.blockPosition());
		return fixture.village.paths.stream().mapToDouble(feet::horizontalDistance).min().orElseThrow();
	}

	@GameTest(setupTicks = 0, maxTicks = 9000)
	public void aBuilderOfTheTownWalksAlongThePathToTheFarDock(GameTestHelper h) {
		ServerPlayer player = h.makeMockServerPlayerInLevel();
		Fixture fixture = farTown(h, 18_400, 29994, player);
		h.assertTrue(PlacementService.confirm(player, DOCK, 1, aimed(fixture), 0, false).right().isPresent(),
			"the order is refused");
		FarDocks.build(fixture.level, fixture.civ, fixture.village);
		player.setPos(Vec3.atBottomCenterOf(fixture.at(ENTRANCE_X - 3, 0, ENTRANCE_Z + 2)));
		h.runAfterDelay(20, () -> {
			CitizenEntity body = BuilderBehaviourGameTest.builder(fixture, fixture.village,
				fixture.at(TOWN_X, 0, TOWN_Z));
			WorkItem stone = stoneAtTheDock(fixture);
			fixture.village.backlog.add(stone);
			AtomicReference<Double> farthest = new AtomicReference<>(0.0);
			h.succeedWhen(() -> {
				farthest.accumulateAndGet(awayFromThePath(fixture, body), Math::max);
				h.assertTrue(fixture.level.getBlockState(Positions.toBlockPos(stone.pos())).is(Blocks.STONE),
					"the builder is at " + body.blockPosition().subtract(fixture.base) + " and does not build at the dock");
				h.assertTrue(farthest.get() <= 12, "the builder left the path by " + farthest.get());
			});
		});
	}

	private static void buildWithoutABody(GameTestHelper h, int offsetX, int villageId, int townAwayX, boolean built) {
		ServerPlayer player = h.makeMockServerPlayerInLevel();
		Fixture fixture = coast(h, offsetX, 3);
		fixture.rule(player, villageId, 1000);
		player.setPos(Vec3.atBottomCenterOf(fixture.at(ENTRANCE_X - 3, 0, ENTRANCE_Z - 6)));
		Citizen citizen = new Citizen(fixture.village.newId(), "Ann", false, false);
		citizen.job = Job.BUILDER;
		fixture.village.citizens.add(citizen);
		fixture.village.centre = Positions.toPos(fixture.at(ENTRANCE_X + townAwayX, 0, ENTRANCE_Z - 6));
		WorkItem stone = new WorkItem(WorkKind.PLACE, Positions.toPos(fixture.at(ENTRANCE_X, 0, ENTRANCE_Z - 6)),
			"minecraft:stone", 1);
		fixture.village.paths.add(Positions.toPos(fixture.at(ENTRANCE_X, -1, ENTRANCE_Z + 1)));
		h.runAfterDelay(20, () -> {
			fixture.village.backlog.add(stone);
			for (int i = 0; i < 100; i++) {
				fixture.tickAlone();
			}
			h.assertValueEqual(fixture.level.getBlockState(Positions.toBlockPos(stone.pos())).is(Blocks.STONE), built,
				"the work at the dock is done without a builder");
			h.succeed();
		});
	}

	@GameTest(setupTicks = 0, maxTicks = 200)
	public void workAtTheFarDockContinuesWhenTheTownIsNotLoaded(GameTestHelper h) {
		buildWithoutABody(h, 19_000, 29995, 196, true);
	}

	@GameTest(setupTicks = 0, maxTicks = 200)
	public void workInALoadedTownWaitsForTheBuilders(GameTestHelper h) {
		buildWithoutABody(h, 19_600, 29996, 0, false);
	}

	@GameTest(setupTicks = 0)
	public void buildersOfTheTownMakeTheFarPath(GameTestHelper h) {
		ServerPlayer player = h.makeMockServerPlayerInLevel();
		Fixture fixture = farTown(h, 17_200, 29992, player);
		h.assertTrue(PlacementService.confirm(player, DOCK, 1, aimed(fixture), 0, false).right().isPresent(),
			"the order is refused");
		fixture.village.backlog.addAll(fixture.village.constructionQueue.getFirst().addLabour(fixture.village.paths.size() * 3));
		for (int i = 0; i < 2000 && !fixture.village.backlog.isEmpty(); i++) {
			fixture.tickAlone();
		}
		h.assertTrue(fixture.village.backlog.isEmpty(), fixture.village.backlog.size() + " items are left");
		fixture.civ.roads().clear();
		FarDocks.assertPathInTheNetwork(h, fixture.level, fixture.civ, fixture.village);
		h.succeed();
	}

	@GameTest(setupTicks = 0)
	public void farDockOfATownBehindAStoneWallIsRefused(GameTestHelper h) {
		ServerPlayer player = h.makeMockServerPlayerInLevel();
		Fixture fixture = farTown(h, 17_800, 29993, player);
		for (int along = -WALL; along <= WALL; along++) {
			for (BlockPos stone : List.of(fixture.at(TOWN_X + along, 0, TOWN_Z - WALL),
					fixture.at(TOWN_X + along, 0, TOWN_Z + WALL), fixture.at(TOWN_X - WALL, 0, TOWN_Z + along),
					fixture.at(TOWN_X + WALL, 0, TOWN_Z + along))) {
				fixture.level.setBlock(stone, Blocks.COBBLESTONE.defaultBlockState(), 2);
			}
		}
		h.assertTrue(evaluate(fixture, player).right().orElseThrow().problems().contains(Invalid.NO_PATH),
			"a dock without a way to the town is accepted");
		h.succeed();
	}

	@GameTest(setupTicks = 0)
	public void dockNeedsACoastAndTheDepth(GameTestHelper h) {
		Fixture fixture = coast(h, 9600, 1);
		ServerPlayer player = fixture.player();
		prepare(fixture, player, 9992);
		h.assertTrue(evaluate(fixture, player).right().orElseThrow().problems().contains(Invalid.NO_DEEP_WATER),
			"a dock in shallow water is accepted");
		h.succeed();
	}

	@GameTest(setupTicks = 0)
	public void dockOnDryLandIsRefused(GameTestHelper h) {
		Fixture fixture = coast(h, 10000, 0);
		ServerPlayer player = fixture.player();
		prepare(fixture, player, 9993);
		PlacementService.Evaluation evaluation = evaluate(fixture, player).right().orElseThrow();
		h.assertTrue(evaluation.problems().contains(Invalid.NO_DEEP_WATER),
			"a dock on dry land is accepted");
		h.assertValueEqual(evaluation.origin().getY(), fixture.floorY, "origin height on dry land");
		h.succeed();
	}
}
