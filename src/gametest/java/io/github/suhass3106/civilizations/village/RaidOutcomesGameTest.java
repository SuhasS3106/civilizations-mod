package io.github.suhass3106.civilizations.village;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.world.CivServer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;

public final class RaidOutcomesGameTest {
	private static final BlockPos CENTRE = new BlockPos(2, 1, 2);

	private static Village village(GameTestHelper context, Village.Status status) {
		BlockPos bell = context.absolutePos(CENTRE);
		Village village = new Village(9100, "Raid village", new Pos(bell.getX(), bell.getY(), bell.getZ()), 1L);
		village.status = status;
		village.buildRadius = 40;
		CivServer.get(context.getLevel().getServer()).state().villages.add(village);
		return village;
	}

	private static void forget(GameTestHelper context, Village village) {
		CivServer.get(context.getLevel().getServer()).state().villages.remove(village);
	}

	@GameTest(setupTicks = 0)
	public void victoryInRuledVillageAddsApprovalEvent(GameTestHelper context) {
		Village village = village(context, Village.Status.RULED);
		try {
			RaidOutcomes.victory(context.getLevel(), context.absolutePos(CENTRE));
			context.assertTrue(village.approval.events().containsKey("raid_defended"), "the raid event exists");
		} finally {
			forget(context, village);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void victoryOutsideEveryVillageChangesNothing(GameTestHelper context) {
		Village village = village(context, Village.Status.RULED);
		try {
			RaidOutcomes.victory(context.getLevel(), context.absolutePos(CENTRE).offset(500, 0, 500));
			context.assertTrue(village.approval.events().isEmpty(), "no event");
		} finally {
			forget(context, village);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void victoryInUnclaimedVillageChangesNothing(GameTestHelper context) {
		Village village = village(context, Village.Status.UNCLAIMED);
		try {
			RaidOutcomes.victory(context.getLevel(), context.absolutePos(CENTRE));
			context.assertTrue(village.approval.events().isEmpty(), "no event");
		} finally {
			forget(context, village);
		}
		context.succeed();
	}
}
