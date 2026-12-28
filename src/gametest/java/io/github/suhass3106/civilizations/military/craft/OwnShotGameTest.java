package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.DebugCraft;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.ForcedChunks;
import io.github.suhass3106.civilizations.world.MockPlayers;
import io.github.suhass3106.civilizations.world.TestCleanup;
import java.util.Optional;
import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public final class OwnShotGameTest {
	private static final Vec3 PLACE = new Vec3(4.5, 40, 4.5);

	private static WeaponType weapon(String id) {
		return CivilizationsMod.MILITARY.catalog().weapon("civilizations:" + id).orElseThrow();
	}

	private static void withACrew(GameTestHelper h, String unit, BiConsumer<CraftBody, ServerPlayer> check) {
		CivServer civ = CivServer.get(h.getLevel().getServer());
		UnitType type = CivilizationsMod.MILITARY.catalog().unit("civilizations:" + unit).orElseThrow();
		Vec3 at = h.absoluteVec(PLACE);
		Craft craft = DebugCraft.give(civ.state(), type, Optional.empty(), CraftMotion.at(new Vec3d(at.x, at.y, at.z), 0));
		ServerPlayer player = MockPlayers.make(h);
		TestCleanup.onFinish(h, () -> {
			player.stopRiding();
			civ.state().military.crafts.remove(craft);
			civ.craftBodies().update(civ, h.getLevel());
			player.discard();
		});
		BlockPos place = BlockPos.containing(at);
		ForcedChunks.force(h.getLevel(), place.getX() >> 4, place.getZ() >> 4);
		h.startSequence()
			.thenWaitUntil(() -> h.assertTrue(h.getLevel().isPositionEntityTicking(place), "the chunk is not active"))
			.thenExecute(() -> {
				civ.craftBodies().update(civ, h.getLevel());
				CraftBody body = civ.craftBodies().body(craft.id).orElseThrow();
				player.startRiding(body, true, true);
				body.positionRider(player);
				check.accept(body, player);
			})
			.thenSucceed();
	}

	private static void fillTheSeats(GameTestHelper h, CraftBody ship) {
		boolean hasASeat = true;
		while (hasASeat) {
			ServerPlayer other = MockPlayers.make(h);
			TestCleanup.onFinish(h, () -> {
				other.stopRiding();
				other.discard();
			});
			other.setPos(ship.position());
			hasASeat = ship.seats().enter(other);
		}
	}

	private static void isNotHit(GameTestHelper h, StoneProjectile shot, CraftBody body, ServerPlayer player) {
		TestCleanup.onFinish(h, shot::discard);
		h.assertFalse(shot.canHitEntity(body), "the shot hits its own craft");
		h.assertFalse(shot.canHitEntity(player), "the shot hits the player in its own craft");
	}

	@GameTest(maxTicks = 100)
	public void missileDoesNotHitItsOwnPilot(GameTestHelper h) {
		withACrew(h, "jet_fighter", (body, pilot) -> isNotHit(h, MissileProjectile.launch(h.getLevel(),
			body.position(), body.position().add(0, -20, 90), weapon("guided_missile"), body, Optional.empty()), body, pilot));
	}

	@GameTest(maxTicks = 100)
	public void ballDoesNotHitItsOwnGunner(GameTestHelper h) {
		withACrew(h, "battle_tank", (body, gunner) -> isNotHit(h, BallProjectile.launch(h.getLevel(),
			body.position(), body.position().add(0, 0, 90), weapon("battle_tank_gun"), body), body, gunner));
	}

	@GameTest(maxTicks = 100)
	public void bodyOnTheDeckIsNotHitByTheGunsOfTheShip(GameTestHelper h) {
		withACrew(h, "destroyer", (ship, helmsman) -> {
			fillTheSeats(h, ship);
			ServerPlayer sailor = MockPlayers.make(h);
			TestCleanup.onFinish(h, sailor::discard);
			sailor.setPos(ship.position());
			CraftDriving.board(sailor, ship);
			h.assertTrue(sailor.getVehicle() instanceof DeckAnchor, "the sailor stands on the deck");
			isNotHit(h, BallProjectile.launch(h.getLevel(), ship.position(), ship.position().add(90, 0, 0),
				weapon("ship_gun"), ship), ship, sailor);
		});
	}
}
