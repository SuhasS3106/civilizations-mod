package io.github.suhass3106.civilizations.world;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.level.block.Blocks;

public final class GolemSpawnsGameTest {
	private static final int CAPITAL_GOLEMS = 2;
	private static final int FAR_AWAY = 4000;
	private static final int ROOF_HEIGHT = 6;

	private static Village village(GameTestHelper context, int id) {
		ServerLevel level = context.getLevel();
		BlockPos base = context.absolutePos(new BlockPos(2, 1, 2));
		Village village = new Village(id, "Golem village " + id, new Pos(base.getX(), base.getY(), base.getZ()), 1L);
		village.buildRadius = 8;
		TestKingdoms.ruled(civ(level).state(), village).capitalId = id;
		TestCleanup.onFinish(context, () -> {
			golems(level, village).forEach(IronGolem::discard);
			TestKingdoms.remove(civ(level).state(), village);
		});
		return village;
	}

	private static CivServer civ(ServerLevel level) {
		return CivServer.get(level.getServer());
	}

	private static List<? extends IronGolem> golems(ServerLevel level, Village village) {
		return level.getEntities(EntityTypes.IRON_GOLEM,
			golem -> golem.isAlive() && golem.entityTags().contains("civ_village_" + village.id));
	}

	@GameTest
	public void golemInAnUnloadedChunkIsNotReplaced(GameTestHelper context) {
		ServerLevel level = context.getLevel();
		Village village = village(context, 9701);
		GolemSpawns.maintain(civ(level), level, village, 0);
		context.assertValueEqual(golems(level, village).size(), CAPITAL_GOLEMS, "golems of a new capital");
		IronGolem wanderer = golems(level, village).getFirst();
		wanderer.setPos(wanderer.getX() + FAR_AWAY, wanderer.getY(), wanderer.getZ());
		context.runAfterDelay(2, () -> {
			context.assertValueEqual(golems(level, village).size(), 1, "loaded golems");
			GolemSpawns.maintain(civ(level), level, village, 0);
			context.assertValueEqual(golems(level, village).size(), 1, "loaded golems after the check");
			context.assertValueEqual(village.golems.size(), CAPITAL_GOLEMS, "golems of the village");
			context.succeed();
		});
	}

	@GameTest
	public void golemOutsideTheVillageIsNotReplaced(GameTestHelper context) {
		ServerLevel level = context.getLevel();
		Village village = village(context, 9702);
		GolemSpawns.maintain(civ(level), level, village, 0);
		IronGolem led = golems(level, village).getFirst();
		led.setPos(led.getX(), led.getY() + 80, led.getZ());
		GolemSpawns.maintain(civ(level), level, village, 0);
		context.assertValueEqual(golems(level, village).size(), CAPITAL_GOLEMS, "golems after one was led away");
		context.succeed();
	}

	@GameTest
	public void deadGolemComesBackAfterTheRespawnDays(GameTestHelper context) {
		ServerLevel level = context.getLevel();
		Village village = village(context, 9703);
		GolemSpawns.maintain(civ(level), level, village, 0);
		golems(level, village).getFirst().kill(level);
		long day = village.golemDeathDays.getFirst();
		GolemSpawns.maintain(civ(level), level, village, day);
		context.assertValueEqual(village.golems.size(), 1, "golems on the day of the death");
		GolemSpawns.maintain(civ(level), level, village, day + GolemSpawns.RESPAWN_DAYS);
		context.assertValueEqual(village.golems.size(), CAPITAL_GOLEMS, "golems after the respawn days");
		context.succeed();
	}

	@GameTest
	public void golemThatDisappearedIsReplaced(GameTestHelper context) {
		ServerLevel level = context.getLevel();
		Village village = village(context, 9704);
		GolemSpawns.maintain(civ(level), level, village, 0);
		golems(level, village).getFirst().discard();
		GolemSpawns.maintain(civ(level), level, village, 0);
		context.assertValueEqual(golems(level, village).size(), CAPITAL_GOLEMS, "golems after one disappeared");
		context.succeed();
	}

	@GameTest
	public void golemSpawnsOnTheGroundBesideATallCentre(GameTestHelper context) {
		ServerLevel level = context.getLevel();
		BlockPos centre = new BlockPos(2, 1, 2);
		for (BlockPos roof : BlockPos.betweenClosed(centre.offset(-1, ROOF_HEIGHT, -1), centre.offset(1, ROOF_HEIGHT, 1))) {
			context.setBlock(roof, Blocks.STONE_BRICKS);
		}
		context.setBlock(centre.above(ROOF_HEIGHT + 1), Blocks.END_ROD);
		Village village = village(context, 9705);
		GolemSpawns.maintain(civ(level), level, village, 0);
		List<? extends IronGolem> golems = golems(level, village);
		context.assertValueEqual(golems.size(), CAPITAL_GOLEMS, "golems of a new capital");
		for (IronGolem golem : golems) {
			context.assertTrue(golem.getY() <= village.centre.y() + 1, "the golem stands at " + golem.blockPosition()
				+ " above the centre " + village.centre);
		}
		context.succeed();
	}
}
