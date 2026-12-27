package io.github.suhass3106.civilizations.citizen;

import io.github.suhass3106.civilizations.world.TestCleanup;
import java.util.List;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;

public final class CitizenPathGameTest {
	private static final int LENGTH = 20;

	private static CitizenEntity walker(GameTestHelper context, BlockPos start) {
		CitizenEntity citizen = CivEntities.CITIZEN.spawn(context.getLevel(), start, EntitySpawnReason.COMMAND);
		TestCleanup.onFinish(context, citizen::discard);
		List<Node> nodes = IntStream.range(0, LENGTH)
			.mapToObj(i -> new Node(start.getX() + i, start.getY(), start.getZ())).toList();
		citizen.getNavigation().moveTo(new Path(nodes, start.offset(LENGTH - 1, 0, 0), true), 0.5);
		return citizen;
	}

	@GameTest
	public void aBlockOnThePathChangesThePath(GameTestHelper context) {
		BlockPos start = context.absolutePos(new BlockPos(1, 1, 1));
		CitizenEntity citizen = walker(context, start);
		context.assertTrue(citizen.getNavigation().shouldRecomputePath(start.offset(10, 0, 0)), "a block on the path");
		context.assertTrue(citizen.getNavigation().shouldRecomputePath(start.offset(10, -1, 0)), "the floor of the path");
		context.assertTrue(citizen.getNavigation().shouldRecomputePath(start.offset(10, 1, 1)), "a block at the side");
		context.succeed();
	}

	@GameTest
	public void aBlockAwayFromThePathChangesNothing(GameTestHelper context) {
		BlockPos start = context.absolutePos(new BlockPos(1, 1, 1));
		CitizenEntity citizen = walker(context, start);
		context.assertFalse(citizen.getNavigation().shouldRecomputePath(start.offset(10, 0, 6)), "a block at 6 blocks");
		context.assertFalse(citizen.getNavigation().shouldRecomputePath(start.offset(10, 6, 0)), "a roof above the path");
		context.succeed();
	}
}
