package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.persist.StateCodecs;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.craft.CraftControl;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.Crew;
import io.github.suhass3106.civilizations.sim.military.craft.SeatPlan;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.MockPlayers;
import io.github.suhass3106.civilizations.world.TestCleanup;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.Vec3;

public final class CraftSeatsGameTest {
	private static final String BATTLE_TANK = "civilizations:battle_tank";
	private static final Vec3 PLACE = new Vec3(4.5, 1, 4.5);

	private record Setup(CivServer civ, Craft craft, CraftBody body) {
	}

	private static Setup spawnTank(GameTestHelper h) {
		CivServer civ = CivServer.get(h.getLevel().getServer());
		CivWorldState state = civ.state();
		Vec3 at = h.absoluteVec(PLACE);
		Craft craft = new Craft(state.military.newId(), "Tank", BATTLE_TANK, Craft.NO_KINGDOM,
			CraftMotion.at(new Vec3d(at.x, at.y, at.z), 0));
		state.military.crafts.add(craft);
		civ.craftBodies().update(civ, h.getLevel());
		CraftBody body = civ.craftBodies().body(craft.id).orElseThrow();
		TestCleanup.onFinish(h, () -> {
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

	private static InteractionResult board(ServerPlayer player, CraftBody body) {
		return body.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
	}

	@GameTest
	public void threePlayersSitInATank(GameTestHelper h) {
		Setup setup = spawnTank(h);
		ServerPlayer first = player(h);
		ServerPlayer second = player(h);
		ServerPlayer third = player(h);
		h.assertValueEqual(board(first, setup.body()), InteractionResult.SUCCESS, "first player");
		h.assertValueEqual(board(second, setup.body()), InteractionResult.SUCCESS, "second player");
		h.assertValueEqual(board(third, setup.body()), InteractionResult.SUCCESS, "third player");
		h.assertValueEqual(setup.body().getPassengers().size(), 3, "passengers");
		h.assertValueEqual(setup.body().seats().seatOf(first), Optional.of(Crew.DRIVER), "first seat");
		h.assertValueEqual(setup.body().seats().seatOf(second), Optional.of(Crew.GUNNER), "second seat");
		h.assertValueEqual(setup.body().seats().seatOf(third), Optional.of("loader"), "third seat");
		h.succeed();
	}

	@GameTest
	public void onlyTheDriverSteers(GameTestHelper h) {
		Setup setup = spawnTank(h);
		ServerPlayer driver = player(h);
		ServerPlayer gunner = player(h);
		board(driver, setup.body());
		board(gunner, setup.body());
		CraftMotion next = setup.body().movement().step(setup.body().motion(),
			new CraftControl(1, 0, 0, 0, false), setup.body().profile(), setup.body().ground());
		h.assertFalse(CraftDriving.move(gunner, setup.body().getId(), next), "gunner cannot steer");
		h.assertTrue(CraftDriving.move(driver, setup.body().getId(), next), "driver steers");
		h.succeed();
	}

	@GameTest
	public void aSoldierTakesTheOldSeat(GameTestHelper h) {
		Setup setup = spawnTank(h);
		SoldierId soldier = new SoldierId(99, 1);
		setup.craft().crew.put(Crew.GUNNER, soldier);
		ServerPlayer player = player(h);
		board(player, setup.body());
		SeatPlan plan = setup.body().seats().plan(setup.civ().state());
		SeatPlan.Change change = plan.move(player.getUUID(), Crew.GUNNER);
		setup.body().seats().apply(setup.civ().state(), change);
		h.assertValueEqual(setup.body().seats().seatOf(player), Optional.of(Crew.GUNNER), "player seat");
		h.assertValueEqual(setup.craft().crew.get(Crew.DRIVER), soldier, "soldier took driver seat");
		h.assertFalse(setup.craft().crew.containsKey(Crew.GUNNER), "soldier left gunner seat");
		h.succeed();
	}

	@GameTest
	public void destructionPutsAllPlayersOut(GameTestHelper h) {
		Setup setup = spawnTank(h);
		ServerPlayer first = player(h);
		ServerPlayer second = player(h);
		ServerPlayer third = player(h);
		board(first, setup.body());
		board(second, setup.body());
		board(third, setup.body());
		CraftHits.destroy(h.getLevel(), setup.civ(), setup.body(), setup.craft());
		h.assertFalse(first.isPassenger(), "first is out");
		h.assertFalse(second.isPassenger(), "second is out");
		h.assertFalse(third.isPassenger(), "third is out");
		h.succeed();
	}

	@GameTest
	public void aSaveDoesNotKeepPlayersInSeats(GameTestHelper h) {
		Setup setup = spawnTank(h);
		SoldierId soldier = new SoldierId(99, 2);
		setup.craft().crew.put(Crew.GUNNER, soldier);
		ServerPlayer player = player(h);
		board(player, setup.body());
		CompoundTag saved = (CompoundTag) StateCodecs.STATE
			.encodeStart(NbtOps.INSTANCE, setup.civ().state()).getOrThrow();
		CivWorldState loaded = StateCodecs.STATE
			.parse(NbtOps.INSTANCE, saved).getOrThrow();
		Craft reloaded = Crew.craft(loaded, setup.craft().id).orElseThrow();
		h.assertFalse(reloaded.crew.containsKey(Crew.DRIVER), "player not saved in driver seat");
		h.assertValueEqual(reloaded.crew.get(Crew.GUNNER), soldier, "soldier kept in gunner seat");
		h.succeed();
	}
}
