package io.github.suhass3106.civilizations.worldgen;

import io.github.suhass3106.civilizations.sim.world.GroundPad;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.ChunkPos;

public final class GroundPlanGameTest {
	@GameTest
	public void noPlanOutsideANoiseOverworld(GameTestHelper context) {
		context.assertTrue(PlannedLevel.of(context.getLevel().getChunkSource().randomState()).isEmpty(),
			"a superflat world has no plan");
		context.succeed();
	}

	@GameTest
	public void padsNearAChunkAreWithinTheReach(GameTestHelper context) {
		GroundPad pad = new GroundPad(8, 8, 8, 8, 70);
		GroundPlan plan = GroundPlan.of(List.of(pad));
		context.assertTrue(plan.padsNear(new ChunkPos(0, 0), 0).equals(List.of(pad)), "the pad is in its own chunk");
		context.assertTrue(plan.padsNear(new ChunkPos(2, 0), 0).isEmpty(), "the pad does not touch the chunk");
		context.assertTrue(plan.padsNear(new ChunkPos(2, 0), 16).equals(List.of(pad)), "the pad is 16 blocks away");
		context.assertTrue(plan.padsNear(new ChunkPos(-2, 0), 16).isEmpty(), "the pad is 17 blocks away");
		context.succeed();
	}

	@GameTest
	public void padsAreReadFromText(GameTestHelper context) {
		context.assertTrue(GroundPlan.parse("1,-2,3,4,70;5,6,7,8,90").padsNear(new ChunkPos(0, 0), 64)
			.equals(List.of(new GroundPad(1, -2, 3, 4, 70), new GroundPad(5, 6, 7, 8, 90))), "both pads are read");
		context.assertTrue(GroundPlan.parse("") == GroundPlan.NONE, "no text is no plan");
		context.succeed();
	}
}
