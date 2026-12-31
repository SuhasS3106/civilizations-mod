package io.github.suhass3106.civilizations.village;

import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;

public final class FlagPreviewGameTest {
	@GameTest(environment = "civilizations:no_plan")
	public void aWorldWithoutAPlanHasNoPreview(GameTestHelper context) {
		ServerPlayer player = context.makeMockServerPlayerInLevel();
		CivServer civ = CivServer.get(context.getLevel().getServer());
		civ.territory().setTestPlan(null);
		context.assertValueEqual(
			new FlagPreviews().landFor(civ, player, Positions.toPos(player.blockPosition()), Optional.empty()),
			Optional.empty(), "the preview");
		context.succeed();
	}
}
