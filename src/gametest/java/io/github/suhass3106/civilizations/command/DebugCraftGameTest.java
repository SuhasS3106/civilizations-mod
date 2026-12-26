package io.github.suhass3106.civilizations.command;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.suhass3106.civilizations.military.craft.CraftBody;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class DebugCraftGameTest {
	private static final int VILLAGE = 9611;
	private static final String BUILD_JET = "civ army build civilizations:jet_fighter";

	private static void run(GameTestHelper h, ServerPlayer player, String command) throws CommandSyntaxException {
		CommandSourceStack source = player.createCommandSourceStack().withPermission(LevelBasedPermissionSet.GAMEMASTER);
		h.getLevel().getServer().getCommands().getDispatcher().execute(command, source);
	}

	private static ServerPlayer player(GameTestHelper h) {
		ServerPlayer player = h.makeMockServerPlayerInLevel();
		player.setPos(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(1, 1, 1))));
		return player;
	}

	private static long jetsNear(GameTestHelper h, ServerPlayer player) {
		return h.getLevel().getEntitiesOfClass(CraftBody.class, new AABB(player.blockPosition()).inflate(16)).stream()
			.filter(body -> body.shape().model().equals("civilizations:jet_fighter")).count();
	}

	private static void removeJets(GameTestHelper h, ServerPlayer player) {
		h.getLevel().getEntitiesOfClass(CraftBody.class, new AABB(player.blockPosition()).inflate(16))
			.forEach(CraftBody::discard);
	}

	@GameTest
	public void debugEverythingGivesAJetWithoutAKingdom(GameTestHelper h) throws CommandSyntaxException {
		ServerPlayer player = player(h);
		run(h, player, "civ debug everything");
		run(h, player, BUILD_JET);
		long jets = jetsNear(h, player);
		run(h, player, "civ debug everything");
		removeJets(h, player);
		h.assertValueEqual(jets, 1L, "jets without a kingdom");
		h.succeed();
	}

	@GameTest
	public void debugEverythingGivesAJetTheRulerMayFly(GameTestHelper h) throws CommandSyntaxException {
		ServerPlayer player = player(h);
		CivServer civ = CivServer.get(h.getLevel().getServer());
		Village village = new Village(VILLAGE, "Debug", Positions.toPos(h.absolutePos(new BlockPos(1, 1, 1))), 1L);
		var kingdom = TestKingdoms.ruled(civ.state(), village, new PlayerRef(player.getUUID()));
		run(h, player, "civ debug everything");
		run(h, player, BUILD_JET);
		var crafts = civ.state().military.crafts.stream().filter(craft -> craft.kingdomId == kingdom.id).toList();
		boolean boards = crafts.stream().map((Craft craft) -> civ.craftBodies().body(craft.id))
			.flatMap(java.util.Optional::stream)
			.anyMatch(body -> player.startRiding(body, true, true));
		run(h, player, "civ debug everything");
		player.stopRiding();
		civ.state().military.crafts.removeAll(crafts);
		civ.craftBodies().update(civ, h.getLevel());
		TestKingdoms.remove(civ.state(), village);
		h.assertValueEqual(crafts.size(), 1, "craft records");
		h.assertTrue(boards, "the ruler can sit in the jet");
		h.succeed();
	}
}
