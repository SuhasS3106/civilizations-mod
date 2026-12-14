package io.github.suhass3106.civilizations.train;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.suhass3106.civilizations.citizen.CivEntities;
import java.util.Locale;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class TrainEntityGameTest {
	private static int run(GameTestHelper context, CommandSourceStack source, String command) throws CommandSyntaxException {
		return context.getLevel().getServer().getCommands().getDispatcher().execute(command, source);
	}

	@GameTest(setupTicks = 0)
	public void trainSpawnsWithExpectedDimensionsAndIdleState(GameTestHelper context) {
		ServerLevel level = context.getLevel();
		BlockPos pos = context.absolutePos(new BlockPos(2, 1, 2));
		TrainEntity train = CivEntities.TRAIN.spawn(level, pos, EntitySpawnReason.COMMAND);
		context.assertTrue(train != null, "train spawned");
		context.assertValueEqual(train.getBbWidth(), 2.125F, "width");
		context.assertValueEqual(train.getBbHeight(), 3.5625F, "height");
		context.assertValueEqual(train.animationState(), TrainEntity.State.IDLE, "initial state");
		train.discard();
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void trainCommandSpawnsAndSwitchesAllStates(GameTestHelper context) throws CommandSyntaxException {
		ServerPlayer player = context.makeMockServerPlayerInLevel();
		BlockPos pos = context.absolutePos(new BlockPos(3, 1, 3));
		player.setPos(Vec3.atBottomCenterOf(pos));
		CommandSourceStack source = player.createCommandSourceStack().withPermission(LevelBasedPermissionSet.GAMEMASTER);
		context.assertValueEqual(run(context, source, "civ train spawn"), 1, "spawn result");
		AABB area = new AABB(pos).inflate(8);
		TrainEntity train = context.getLevel().getEntitiesOfClass(TrainEntity.class, area).stream()
			.findFirst()
			.orElseThrow();
		try {
			for (TrainEntity.State state : TrainEntity.State.values()) {
				context.assertValueEqual(
					run(context, source, "civ train state " + state.name().toLowerCase(Locale.ROOT)), 1, "set " + state);
				context.assertValueEqual(train.animationState(), state, "state " + state);
				context.assertTrue(train.hasManualAnimationOverride(), "manual override " + state);
			}
			context.assertValueEqual(run(context, source, "civ train state auto"), 1, "auto result");
			context.assertTrue(!train.hasManualAnimationOverride(), "override cleared");
			context.assertValueEqual(train.animationState(), TrainEntity.State.IDLE, "back to idle");
		} finally {
			train.discard();
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void serverVelocityUpdatesSyncedState(GameTestHelper context) {
		ServerLevel level = context.getLevel();
		BlockPos pos = context.absolutePos(new BlockPos(2, 1, 2));
		TrainEntity train = CivEntities.TRAIN.spawn(level, pos, EntitySpawnReason.COMMAND);
		context.assertTrue(train != null, "train spawned");
		try {
			train.setDeltaMovement(new Vec3(0.05, 0.0, 0.0));
			train.tick();
			context.assertValueEqual(train.animationState(), TrainEntity.State.WALK, "walk on slow move");

			train.setDeltaMovement(new Vec3(0.20, 0.0, 0.0));
			train.tick();
			context.assertValueEqual(train.animationState(), TrainEntity.State.RUN, "run on fast move");
		} finally {
			train.discard();
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void trainStateSurvivesSaveAndLoad(GameTestHelper context) {
		ServerLevel level = context.getLevel();
		BlockPos pos = context.absolutePos(new BlockPos(2, 1, 2));
		TrainEntity train = CivEntities.TRAIN.spawn(level, pos, EntitySpawnReason.COMMAND);
		context.assertTrue(train != null, "train spawned");
		try {
			train.forceAnimationState(TrainEntity.State.BELL);
			TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
			train.saveWithoutId(output);
			TrainEntity loaded = CivEntities.TRAIN.create(level, EntitySpawnReason.LOAD);
			context.assertTrue(loaded != null, "loaded created");
			loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), output.buildResult()));
			context.assertValueEqual(loaded.animationState(), TrainEntity.State.BELL, "loaded state");
			context.assertTrue(loaded.hasManualAnimationOverride(), "loaded manual flag");
		} finally {
			train.discard();
		}
		context.succeed();
	}
}
