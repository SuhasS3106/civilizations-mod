package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.CraftParts;
import io.github.suhass3106.civilizations.sim.military.craft.DebugCraft;
import io.github.suhass3106.civilizations.sim.military.craft.PilotMovement.Flight;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.ForcedChunks;
import io.github.suhass3106.civilizations.world.MockPlayers;
import io.github.suhass3106.civilizations.world.TestCleanup;
import java.util.Optional;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;

public final class RammingGameTest {
	private static final double HIGH = 60;
	private static final double GAP = 9;
	private static final int STEPS = 40;

	private static final class Scene {
		final GameTestHelper h;
		final CivServer civ;
		final Vec3 middle;
		final Craft rammer;
		final Craft target;

		Scene(GameTestHelper h, String rammer, String target) {
			this.h = h;
			civ = CivServer.get(h.getLevel().getServer());
			middle = h.absoluteVec(new Vec3(4.5, 1 + HIGH, 4.5));
			this.rammer = give(rammer, -GAP);
			this.target = give(target, 0);
			BlockPos centre = BlockPos.containing(middle);
			for (int x = -1; x <= 1; x++) {
				for (int z = -1; z <= 1; z++) {
					ForcedChunks.force(h.getLevel(), (centre.getX() >> 4) + x, (centre.getZ() >> 4) + z);
				}
			}
		}

		private Craft give(String unit, double ahead) {
			UnitType type = CivilizationsMod.MILITARY.catalog().unit("civilizations:" + unit).orElseThrow();
			Craft craft = DebugCraft.give(civ.state(), type, Optional.empty(), at(ahead));
			TestCleanup.onFinish(h, () -> {
				civ.state().military.crafts.remove(craft);
				civ.state().military.records.wrecks.removeIf(wreck -> wreck.id() == craft.id);
				civ.craftBodies().update(civ, h.getLevel());
			});
			return craft;
		}

		private CraftMotion at(double ahead) {
			return CraftMotion.at(new Vec3d(middle.x, middle.y, middle.z + ahead), 0);
		}

		CraftBody body(Craft craft, double ahead) {
			civ.craftBodies().update(civ, h.getLevel());
			CraftBody body = civ.craftBodies().body(craft.id).orElseThrow();
			body.moveTo(at(ahead));
			CraftCollision.know(body);
			return body;
		}

		void drive(double speed, boolean hasDriver) {
			CraftBody other = body(target, 0);
			CraftBody body = body(rammer, -GAP);
			if (hasDriver) {
				ServerPlayer driver = MockPlayers.make(h);
				TestCleanup.onFinish(h, () -> MockPlayers.leave(h.getLevel().getServer(), driver));
				body.interact(driver, InteractionHand.MAIN_HAND, Vec3.ZERO);
				h.assertTrue(body.driver().isPresent(), "there is no driver");
			}
			for (int step = 0; step < STEPS && !body.isRemoved() && !other.isRemoved(); step++) {
				CraftMotion now = body.motion();
				CraftMotion next = new CraftMotion(now.position().add(new Vec3d(0, 0, speed)), 0, 0, 0, speed);
				body.moveTo(CraftCollision.apart(body, now, next));
				Rams.check(h.getLevel(), body);
				body.tick();
			}
		}

		double health(Craft craft) {
			return CraftParts.health(craft, CraftParts.BODY);
		}

		void whenReady(Runnable check) {
			h.startSequence().thenWaitUntil(() -> h.assertTrue(Stream.of(middle, middle.add(0, 0, -GAP))
				.map(BlockPos::containing).allMatch(h.getLevel()::isPositionEntityTicking), "the chunks are not active"))
				.thenExecute(check).thenSucceed();
		}
	}

	@GameTest(maxTicks = 300)
	public void tankDamagesATruckMuchMoreThanItself(GameTestHelper h) {
		Scene scene = new Scene(h, "battle_tank", "truck");
		scene.whenReady(() -> {
			scene.drive(0.5, true);
			double truck = scene.health(scene.target);
			double tank = scene.health(scene.rammer);
			h.assertTrue(truck > 0 && truck < 0.5, "the truck has " + truck);
			h.assertTrue(tank < 1 && tank > 0.9, "the tank has " + tank);
		});
	}

	@GameTest(maxTicks = 300)
	public void slowBumpDoesNoDamage(GameTestHelper h) {
		Scene scene = new Scene(h, "battle_tank", "truck");
		scene.whenReady(() -> {
			scene.drive(0.15, true);
			h.assertValueEqual(scene.health(scene.target), 1.0, "health of the truck");
			h.assertValueEqual(scene.health(scene.rammer), 1.0, "health of the tank");
		});
	}

	@GameTest(maxTicks = 300)
	public void vehiclesOfTheComputerDoNotDamageEachOther(GameTestHelper h) {
		Scene scene = new Scene(h, "battle_tank", "truck");
		scene.whenReady(() -> {
			scene.drive(0.5, false);
			h.assertValueEqual(scene.health(scene.target), 1.0, "health of the truck");
		});
	}

	@GameTest(maxTicks = 300)
	public void aircraftWithAPilotCrashesIntoAWall(GameTestHelper h) {
		Scene scene = new Scene(h, "fighter", "truck");
		scene.whenReady(() -> {
			CraftBody fighter = scene.body(scene.rammer, -GAP);
			ServerPlayer pilot = MockPlayers.make(h);
			TestCleanup.onFinish(h, () -> MockPlayers.leave(h.getLevel().getServer(), pilot));
			fighter.interact(pilot, InteractionHand.MAIN_HAND, Vec3.ZERO);
			CraftMotion flying = new CraftMotion(fighter.motion().position().add(new Vec3d(20, 0, 0)), 0, 0, 0, 1.2);
			fighter.moveTo(flying);
			h.assertTrue(CraftDriving.move(pilot, fighter.getId(), flying), "the server refuses the flight");
			h.assertFalse(fighter.isRemoved(), "the fighter crashes in the air");
			CraftMotion stopped = new CraftMotion(flying.position(), 0, 0, 0, 0);
			h.assertTrue(CraftDriving.move(pilot, fighter.getId(), stopped), "the server refuses the stop");
			h.assertTrue(fighter.isRemoved(), "the fighter still flies");
			h.assertFalse(pilot.isPassenger(), "the pilot is still in the fighter");
		});
	}

	@GameTest(maxTicks = 300)
	public void aircraftStopsAtAParkedVehicle(GameTestHelper h) {
		Scene scene = new Scene(h, "fighter", "truck");
		scene.whenReady(() -> {
			scene.body(scene.target, 0);
			CraftBody fighter = scene.body(scene.rammer, -GAP);
			Flight flight = Flight.of(new CraftMotion(fighter.motion().position(), 0, 0, 0, 0.2));
			for (int step = 0; step < 60; step++) {
				Flight next = new Flight(flight.position().add(new Vec3d(0, 0, 0.2)), flight.attitude(), flight.path(), 0.2);
				flight = CraftCollision.stopped(fighter, flight, next);
			}
			double way = flight.position().z() - scene.middle.z;
			h.assertTrue(way < -5.5 && way > -6.5, "the fighter stops at " + way);
			h.assertValueEqual(flight.speed(), 0.0, "speed");
		});
	}
}
