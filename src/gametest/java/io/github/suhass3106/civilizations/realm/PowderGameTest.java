package io.github.suhass3106.civilizations.realm;

import io.github.suhass3106.civilizations.network.RealmPayloads.ActionResult;
import io.github.suhass3106.civilizations.network.RealmPayloads.TakePowder;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.MockPlayers;
import io.github.suhass3106.civilizations.world.Positions;
import io.github.suhass3106.civilizations.world.TestCleanup;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public final class PowderGameTest {
	private static final int FIRST_ID = 9861;

	private static Village ruled(GameTestHelper context, int id, ServerPlayer player, BlockPos centre) {
		CivWorldState state = CivServer.get(context.getLevel().getServer()).state();
		Village village = new Village(FIRST_ID + id, "Powder " + id, Positions.toPos(centre), 1L);
		village.buildRadius = 32;
		village.stockpile.setCapacity(256);
		village.stockpile.add(Goods.POWDER, 100);
		TestKingdoms.ruled(state, village, new PlayerRef(player.getUUID())).capitalId = village.id;
		TestCleanup.onFinish(context, () -> TestKingdoms.remove(state, village));
		return village;
	}

	private static ServerPlayer player(GameTestHelper context) {
		ServerPlayer player = MockPlayers.make(context);
		player.setPos(context.absoluteVec(new Vec3(4.5, 2, 4.5)));
		player.getInventory().clearContent();
		return player;
	}

	@GameTest(maxTicks = 40)
	public void onePowderIsOneGunpowder(GameTestHelper context) {
		ServerPlayer player = player(context);
		Village village = ruled(context, 0, player, player.blockPosition());
		Optional<ActionResult> result = RealmRequests.takePowder(player, new TakePowder(1000));
		context.assertTrue(result.filter(ActionResult::ok).isPresent(), "the request works: " + result);
		context.assertValueEqual(player.getInventory().countItem(Items.GUNPOWDER), 64, "gunpowder");
		context.assertValueEqual(village.stockpile.count(Goods.POWDER), 36L, "powder");
		context.succeed();
	}

	@GameTest(maxTicks = 40)
	public void farPlayerGetsNoPowder(GameTestHelper context) {
		ServerPlayer player = player(context);
		Village village = ruled(context, 1, player, player.blockPosition().offset(200, 0, 0));
		Optional<ActionResult> result = RealmRequests.takePowder(player, new TakePowder(64));
		context.assertTrue(result.filter(r -> !r.ok()).isPresent(), "the request fails: " + result);
		context.assertValueEqual(village.stockpile.count(Goods.POWDER), 100L, "powder");
		context.succeed();
	}
}
