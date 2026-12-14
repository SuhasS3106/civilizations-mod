package io.github.suhass3106.civilizations.train;

import io.github.suhass3106.civilizations.citizen.CivEntities;
import io.github.suhass3106.civilizations.sim.rail.train.CarKind;
import io.github.suhass3106.civilizations.sim.rail.train.TrainPhase;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntitySpawnReason;

public final class TrainEntityGameTest {
	private static TrainEntity spawn(GameTestHelper context) {
		TrainEntity train = CivEntities.TRAIN.spawn(context.getLevel(), context.absolutePos(new BlockPos(2, 1, 2)),
			EntitySpawnReason.COMMAND);
		context.assertTrue(train != null, "train spawned");
		return train;
	}

	@GameTest(setupTicks = 0)
	public void trainIsNotSaved(GameTestHelper context) {
		TrainEntity train = spawn(context);
		context.assertFalse(train.shouldBeSaved(), "never saved");
		train.discard();
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void trainIsPickable(GameTestHelper context) {
		TrainEntity train = spawn(context);
		context.assertTrue(train.isPickable(), "pickable");
		context.assertFalse(train.isPushable(), "not pushable");
		train.discard();
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void phaseSetsTheAnimation(GameTestHelper context) {
		TrainEntity train = spawn(context);
		try {
			check(context, train, TrainPhase.DOCKED, TrainEntity.State.IDLE);
			check(context, train, TrainPhase.DEPARTING, TrainEntity.State.BELL);
			check(context, train, TrainPhase.ARRIVING, TrainEntity.State.BELL);
			check(context, train, TrainPhase.ACCELERATING, TrainEntity.State.WALK);
			check(context, train, TrainPhase.BRAKING, TrainEntity.State.WALK);
			check(context, train, TrainPhase.CRUISING, TrainEntity.State.RUN);
		} finally {
			train.discard();
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void bindIsSynched(GameTestHelper context) {
		TrainEntity train = spawn(context);
		train.bind(7, 2, CarKind.COACH);
		context.assertValueEqual(train.trainId(), 7, "train id");
		context.assertValueEqual(train.carIndex(), 2, "car index");
		context.assertValueEqual(train.kind(), CarKind.COACH, "kind");
		train.discard();
		context.succeed();
	}

	private static void check(GameTestHelper context, TrainEntity train, TrainPhase phase, TrainEntity.State state) {
		train.showPhase(phase);
		context.assertValueEqual(train.animationState(), state, phase.name());
	}
}
