package io.github.suhass3106.civilizations.command;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.suhass3106.civilizations.growth.GrowthSite;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.growth.Need;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.LevelBasedPermissionSet;

public final class GrowthCommandsGameTest {
	private static int run(GameTestHelper context, String command) throws CommandSyntaxException {
		ServerPlayer player = context.makeMockServerPlayerInLevel();
		CommandSourceStack source = player.createCommandSourceStack().withPermission(LevelBasedPermissionSet.GAMEMASTER);
		return context.getLevel().getServer().getCommands().getDispatcher().execute(command, source);
	}

	@GameTest(setupTicks = 0)
	public void onOffToggles(GameTestHelper context) throws CommandSyntaxException {
		GrowthSite site = new GrowthSite(context, 9501, 0);
		try {
			site.village.autoGrowth = false;
			context.assertValueEqual(run(context, "civ growth on 9501"), 1, "result of on");
			context.assertTrue(site.village.autoGrowth, "growth is on");
			context.assertValueEqual(run(context, "civ growth off 9501"), 1, "result of off");
			context.assertTrue(!site.village.autoGrowth, "growth is off");
		} finally {
			site.close();
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void statusShowsNeed(GameTestHelper context) throws CommandSyntaxException {
		GrowthSite site = new GrowthSite(context, 9502, 0);
		try {
			site.village.need = Need.BEDS;
			Village before = site.village.copy();
			context.assertValueEqual(run(context, "civ growth status 9502"), 1, "result");
			context.assertValueEqual(site.village, before, "status changes nothing");
		} finally {
			site.close();
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void nowOrdersWhenNeeded(GameTestHelper context) throws CommandSyntaxException {
		GrowthSite site = new GrowthSite(context, 9503, 300);
		try {
			site.road(2, 16);
			context.assertValueEqual(run(context, "civ growth now 9503"), 1, "result");
			context.assertValueEqual(site.village.constructionQueue.size(), 1, "jobs");
			context.assertTrue(site.village.growthJobId != null, "growth job id is set");
		} finally {
			site.close();
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void nowWithoutNeedSaysNothingNeeded(GameTestHelper context) throws CommandSyntaxException {
		GrowthSite site = new GrowthSite(context, 9504, 300);
		try {
			site.road(2, 16);
			site.village.buildings.add(new Building(site.village.newId(), Building.HOUSE, 1,
				new Pos(site.base.getX() + 30, site.floorY, site.base.getZ()), 0, Set.of(), true, 20, 0));
			context.assertValueEqual(run(context, "civ growth now 9504"), 1, "result");
			context.assertValueEqual(site.village.constructionQueue.size(), 0, "jobs");
		} finally {
			site.close();
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void villageOfAnNpcKingdomIsRefused(GameTestHelper context) throws CommandSyntaxException {
		GrowthSite site = new GrowthSite(context, 9505, 0);
		Kingdoms.of(site.civ.state(), site.village.id).orElseThrow().rulers.clear();
		try {
			site.village.autoGrowth = false;
			context.assertValueEqual(run(context, "civ growth on 9505"), 0, "result");
			context.assertTrue(!site.village.autoGrowth, "growth stays off");
		} finally {
			site.close();
		}
		context.succeed();
	}
}
