package io.github.suhass3106.civilizations.construction;

import com.mojang.datafixers.util.Either;
import io.github.suhass3106.civilizations.network.CivPayloads.PlacementQuery;
import io.github.suhass3106.civilizations.network.CivPayloads.PlacementVerdict;
import io.github.suhass3106.civilizations.network.PlacementPayloadHandler;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.placement.PlacementValidator.Invalid;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;

public final class DockGameTest {
	private static final String DOCK = "civilizations:dock";
	private static final int COAST = 34;
	private static final int DOCK_X = 2;
	private static final int DOCK_Z = 22;
	private static final int ENTRANCE_X = DOCK_X + 16;
	private static final int ENTRANCE_Z = DOCK_Z + 23;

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
