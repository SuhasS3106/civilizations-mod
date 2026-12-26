package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;

public final class ScaffoldingTeardownGameTest {
	private static final int OFFSET_TWO_TOWERS = 7400;
	private static final int OFFSET_WALLED_TOWER = 7600;
	private static final int OFFSET_STATION = 7800;
	private static final int CHUNK_SETTLE_TICKS = 20;
	private static final int TOWER_HEIGHT = 6;
	private static final int WALL_HEIGHT = 4;
	private static final int WALL_DISTANCE = 7;

	private static List<Pos> tower(Fixture fixture, Village village, int x, int z, int height) {
		List<Pos> tower = new ArrayList<>();
		for (int y = 0; y < height; y++) {
			BlockPos pos = fixture.at(x, y, z);
			if (!ScaffoldingSupport.placeScaffolding(fixture.level, village, pos)) {
				throw new IllegalStateException("no scaffolding at " + pos);
			}
			tower.add(Positions.toPos(pos));
		}
		return tower;
	}

	private static long standing(Village village, List<Pos> tower) {
		return tower.stream().filter(village.scaffolding::contains).count();
	}

	@GameTest(setupTicks = 0, maxTicks = 3000)
	public void aBuilderFinishesOneTowerBeforeTheNext(GameTestHelper context) {
		Fixture fixture = Fixture.fenced(context, OFFSET_TWO_TOWERS);
		context.runAfterDelay(CHUNK_SETTLE_TICKS, () -> {
			Village village = fixture.ruled(9801);
			ServerPlayer player = fixture.player();
			List<Pos> near = tower(fixture, village, 6, 6, TOWER_HEIGHT);
			List<Pos> far = tower(fixture, village, 34, 34, TOWER_HEIGHT);
			CitizenEntity body = BuilderBehaviourGameTest.builder(fixture, village, fixture.at(10, 0, 10));
			boolean[] mixed = {false};
			context.succeedWhen(() -> {
				long nearLeft = standing(village, near);
				long farLeft = standing(village, far);
				mixed[0] |= nearLeft > 0 && nearLeft < TOWER_HEIGHT && farLeft > 0 && farLeft < TOWER_HEIGHT;
				context.assertTrue(!mixed[0], "the builder walks between two towers");
				context.assertTrue(village.scaffolding.isEmpty(), "scaffolding left: near " + nearLeft + ", far " + farLeft
					+ " builder at " + body.blockPosition().subtract(fixture.base));
				player.discard();
				fixture.forget();
			});
		});
	}

	@GameTest(setupTicks = 0, maxTicks = 4000)
	public void aTowerThatNobodyReachesDoesNotStopTheOthers(GameTestHelper context) {
		Fixture fixture = Fixture.fenced(context, OFFSET_WALLED_TOWER);
		context.runAfterDelay(CHUNK_SETTLE_TICKS, () -> {
			Village village = fixture.ruled(9802);
			ServerPlayer player = fixture.player();
			int middle = 30;
			for (int along = -WALL_DISTANCE; along <= WALL_DISTANCE; along++) {
				for (int y = 0; y < WALL_HEIGHT; y++) {
					wall(fixture, middle + along, y, middle - WALL_DISTANCE);
					wall(fixture, middle + along, y, middle + WALL_DISTANCE);
					wall(fixture, middle - WALL_DISTANCE, y, middle + along);
					wall(fixture, middle + WALL_DISTANCE, y, middle + along);
				}
			}
			List<Pos> walled = tower(fixture, village, middle, middle, TOWER_HEIGHT + 2);
			List<Pos> open = tower(fixture, village, 6, 6, TOWER_HEIGHT);
			CitizenEntity body = BuilderBehaviourGameTest.builder(fixture, village, fixture.at(20, 0, 20));
			context.succeedWhen(() -> {
				context.assertTrue(village.scaffolding.isEmpty(), "scaffolding left: open " + standing(village, open)
					+ ", walled " + standing(village, walled) + " builder at "
					+ body.blockPosition().subtract(fixture.base));
				player.discard();
				fixture.forget();
			});
		});
	}

	@GameTest(setupTicks = 0, maxTicks = 40000)
	public void aRealTrainStationLosesItsScaffolding(GameTestHelper context) {
		BuilderBehaviourGameTest.buildReal(context, OFFSET_STATION, 9803, "civilizations:train_station/level_1", 3);
	}

	private static void wall(Fixture fixture, int x, int y, int z) {
		fixture.level.setBlock(fixture.at(x, y, z), Blocks.STONE.defaultBlockState(), 2);
	}
}
