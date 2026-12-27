package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.Crew;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.MockPlayers;
import io.github.suhass3106.civilizations.world.TestCleanup;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;

public final class SeatChangesGameTest {
	private static final String BATTLE_TANK = "civilizations:battle_tank";
	private static final Vec3 PLACE = new Vec3(4.5, 1, 4.5);

	private record Setup(CivServer civ, Craft craft, CraftBody body) {
	}

	private static Setup spawnTank(GameTestHelper h) {
		SeatChanges.reset();
		CivServer civ = CivServer.get(h.getLevel().getServer());
		CivWorldState state = civ.state();
		Vec3 at = h.absoluteVec(PLACE);
		Craft craft = new Craft(state.military.newId(), "Tank", BATTLE_TANK, Craft.NO_KINGDOM,
			CraftMotion.at(new Vec3d(at.x, at.y, at.z), 0));
		state.military.crafts.add(craft);
		civ.craftBodies().update(civ, h.getLevel());
		CraftBody body = civ.craftBodies().body(craft.id).orElseThrow();
		TestCleanup.onFinish(h, () -> {
			SeatChanges.reset();
			state.military.crafts.remove(craft);
			civ.craftBodies().update(civ, h.getLevel());
		});
		return new Setup(civ, craft, body);
	}

	private static ServerPlayer player(GameTestHelper h) {
		ServerPlayer player = MockPlayers.make(h);
		player.setPos(h.absoluteVec(PLACE));
		TestCleanup.onFinish(h, player::stopRiding);
		return player;
	}

	private static void board(ServerPlayer player, CraftBody body) {
		body.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
	}

	@GameTest
	public void seatNumberOutsideTheListIsRefused(GameTestHelper h) {
		Setup setup = spawnTank(h);
		ServerPlayer driver = player(h);
		board(driver, setup.body());
		h.assertFalse(SeatChanges.move(driver, setup.body().getId(), 8), "index 8 is outside tank seats");
		h.assertFalse(SeatChanges.move(driver, setup.body().getId(), -2), "negative index is refused");
		h.assertValueEqual(setup.body().seats().seatOf(driver), Optional.of(Crew.DRIVER), "still driver");
		h.succeed();
	}

	@GameTest
	public void aPlayerOutsideTheVehicleCannotMove(GameTestHelper h) {
		Setup setup = spawnTank(h);
		ServerPlayer outsider = player(h);
		h.assertFalse(SeatChanges.move(outsider, setup.body().getId(), 0), "outsider refused");
		h.succeed();
	}

	@GameTest
	public void yesSwapsTheTwoPlayers(GameTestHelper h) {
		Setup setup = spawnTank(h);
		ServerPlayer driver = player(h);
		ServerPlayer gunner = player(h);
		board(driver, setup.body());
		board(gunner, setup.body());
		h.assertTrue(SeatChanges.move(driver, setup.body().getId(), 1), "request sent");
		h.assertTrue(SeatChanges.answer(gunner, true), "accepted");
		h.assertValueEqual(setup.body().seats().seatOf(driver), Optional.of(Crew.GUNNER), "driver moved to gunner");
		h.assertValueEqual(setup.body().seats().seatOf(gunner), Optional.of(Crew.DRIVER), "gunner moved to driver");
		h.succeed();
	}

	@GameTest
	public void noKeepsThem(GameTestHelper h) {
		Setup setup = spawnTank(h);
		ServerPlayer driver = player(h);
		ServerPlayer gunner = player(h);
		board(driver, setup.body());
		board(gunner, setup.body());
		h.assertTrue(SeatChanges.move(driver, setup.body().getId(), 1), "request sent");
		h.assertTrue(SeatChanges.answer(gunner, false), "refused");
		h.assertValueEqual(setup.body().seats().seatOf(driver), Optional.of(Crew.DRIVER), "driver stayed");
		h.assertValueEqual(setup.body().seats().seatOf(gunner), Optional.of(Crew.GUNNER), "gunner stayed");
		h.succeed();
	}

	@GameTest
	public void theListIsSentOnlyWhenItChanges(GameTestHelper h) {
		Setup setup = spawnTank(h);
		ServerPlayer driver = player(h);
		board(driver, setup.body());
		int first = SeatChanges.sentCount(driver.getUUID());
		h.assertTrue(first >= 1, "sent on board");
		SeatChanges.sync(h.getLevel(), setup.civ(), setup.body());
		h.assertValueEqual(SeatChanges.sentCount(driver.getUUID()), first, "unchanged list not resent");
		SeatChanges.move(driver, setup.body().getId(), 1);
		h.assertValueEqual(SeatChanges.sentCount(driver.getUUID()), first + 1, "changed list sent once");
		h.succeed();
	}
}
