package io.github.suhass3106.civilizations.military;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.suhass3106.civilizations.military.body.SoldierBody;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class BattleCommandsGameTest {
	private static final BlockPos CENTRE = new BlockPos(4, 1, 4);
	private static final double SEARCH_SIZE = 80;
	private static final int START_LINE = 12;

	private static int run(GameTestHelper context, LevelBasedPermissionSet permission, String command)
			throws CommandSyntaxException {
		CommandSourceStack source = context.getLevel().getServer().createCommandSourceStack()
			.withLevel(context.getLevel())
			.withPosition(Vec3.atBottomCenterOf(context.absolutePos(CENTRE)))
			.withPermission(permission);
		return context.getLevel().getServer().getCommands().getDispatcher().execute(command, source);
	}

	private static int bodies(GameTestHelper context) {
		return found(context).size();
	}

	private static List<SoldierBody> found(GameTestHelper context) {
		AABB area = AABB.ofSize(Vec3.atCenterOf(context.absolutePos(CENTRE)), SEARCH_SIZE, SEARCH_SIZE, SEARCH_SIZE);
		return context.getLevel().getEntitiesOfClass(SoldierBody.class, area,
			body -> body.getClass() != SoldierBody.class);
	}

	@GameTest
	public void bodiesDoNotStartInsideBlocks(GameTestHelper context) throws CommandSyntaxException {
		ServerLevel level = context.getLevel();
		BlockPos wall = context.absolutePos(CENTRE).offset(START_LINE, 0, 0);
		BlockState before = level.getBlockState(wall);
		level.setBlock(wall, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
		run(context, LevelBasedPermissionSet.GAMEMASTER, "civ debug battle 80");
		long inside = found(context).stream()
			.filter(body -> !level.noBlockCollision(null, body.getBoundingBox())).count();
		run(context, LevelBasedPermissionSet.GAMEMASTER, "civ debug battle stop");
		level.setBlock(wall, before, Block.UPDATE_CLIENTS);
		context.assertValueEqual(inside, 0L, "bodies inside blocks");
		context.succeed();
	}

	@GameTest
	public void battleCommandMakesAndRemovesBodies(GameTestHelper context) throws CommandSyntaxException {
		int before = bodies(context);
		run(context, LevelBasedPermissionSet.GAMEMASTER, "civ debug battle 80");
		int during = bodies(context);
		run(context, LevelBasedPermissionSet.GAMEMASTER, "civ debug battle stop");
		context.assertValueEqual(during - before, 80, "bodies during the battle");
		context.assertValueEqual(bodies(context), before, "bodies after the stop");
		context.succeed();
	}

	@GameTest
	public void secondBattleReplacesTheFirst(GameTestHelper context) throws CommandSyntaxException {
		run(context, LevelBasedPermissionSet.GAMEMASTER, "civ debug battle 80");
		run(context, LevelBasedPermissionSet.GAMEMASTER, "civ debug battle 81");
		int during = bodies(context);
		run(context, LevelBasedPermissionSet.GAMEMASTER, "civ debug battle stop");
		context.assertValueEqual(during, 80, "bodies of one battle with an even size");
		context.succeed();
	}

	@GameTest
	public void stopWithoutABattleIsRefused(GameTestHelper context) throws CommandSyntaxException {
		context.assertValueEqual(run(context, LevelBasedPermissionSet.GAMEMASTER, "civ debug battle stop"), 0,
			"command result");
		context.succeed();
	}

	@GameTest
	public void battleCommandNeedsPermission(GameTestHelper context) {
		try {
			run(context, LevelBasedPermissionSet.ALL, "civ debug battle 80");
		} catch (CommandSyntaxException refused) {
			context.succeed();
			return;
		}
		context.fail("a player without permission started a battle");
	}
}
