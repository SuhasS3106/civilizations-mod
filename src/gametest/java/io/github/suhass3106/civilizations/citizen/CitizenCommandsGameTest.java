package io.github.suhass3106.civilizations.citizen;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.LevelBasedPermissionSet;

public final class CitizenCommandsGameTest {
	private static final int FIRST_ID = 9381;

	private static int run(GameTestHelper context, String command) throws CommandSyntaxException {
		ServerPlayer player = context.makeMockServerPlayerInLevel();
		CommandSourceStack source = player.createCommandSourceStack().withPermission(LevelBasedPermissionSet.GAMEMASTER);
		return context.getLevel().getServer().getCommands().getDispatcher().execute(command, source);
	}

	private static Village village(GameTestHelper context, int id, Citizen citizen) {
		Village village = TestVillages.contented(context.getLevel().getServer(), id, new Pos(0, 64, 0));
		citizen.job = Job.IDLE;
		village.citizens.add(citizen);
		return village;
	}

	private static void forget(GameTestHelper context, Village village) {
		TestKingdoms.remove(CivServer.get(context.getLevel().getServer()).state(), village);
	}

	@GameTest(setupTicks = 0)
	public void jobOverrideAndAuto(GameTestHelper context) throws CommandSyntaxException {
		Citizen citizen = new Citizen(7, "Ann", false, false);
		Village village = village(context, FIRST_ID, citizen);
		try {
			run(context, "civ citizen job 7 farmer " + village.id);
			context.assertValueEqual(citizen.jobOverride, Job.FARMER, "override");
			context.assertValueEqual(citizen.job, Job.FARMER, "job");
			run(context, "civ citizen job 7 auto " + village.id);
			context.assertTrue(citizen.jobOverride == null, "override cleared");
			context.assertTrue(run(context, "civ citizen list " + village.id) > 0, "list works");
		} finally {
			forget(context, village);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void nitwitCannotBeTrader(GameTestHelper context) throws CommandSyntaxException {
		Citizen citizen = new Citizen(7, "Nit", false, true);
		Village village = village(context, FIRST_ID + 1, citizen);
		try {
			int result = run(context, "civ citizen job 7 trader " + village.id);
			context.assertValueEqual(result, 0, "result");
			context.assertTrue(citizen.jobOverride == null, "override unchanged");
		} finally {
			forget(context, village);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void unknownCitizenGivesMessage(GameTestHelper context) throws CommandSyntaxException {
		Citizen citizen = new Citizen(7, "Ann", false, false);
		Village village = village(context, FIRST_ID + 2, citizen);
		try {
			context.assertValueEqual(run(context, "civ citizen job 99 builder " + village.id), 0, "result");
		} finally {
			forget(context, village);
		}
		context.succeed();
	}
}
