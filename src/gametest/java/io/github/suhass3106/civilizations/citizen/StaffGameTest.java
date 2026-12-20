package io.github.suhass3106.civilizations.citizen;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.TestCleanup;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.entity.EntitySpawnReason;

public final class StaffGameTest {
	private static final int VILLAGE_ID = 9601;
	private static final long DAY = 24000;

	private static Holder<WorldClock> clock(MinecraftServer server) {
		return server.registryAccess().get(WorldClocks.OVERWORLD).orElseThrow();
	}

	private static void setTimeOfDay(MinecraftServer server, long target) {
		long now = Math.floorMod(server.overworld().getOverworldClockTime(), DAY);
		server.clockManager().addTicks(clock(server), (int) Math.floorMod(target - now, DAY));
	}

	@GameTest(environment = "civilizations:staff", setupTicks = 0, maxTicks = 100000)
	public void staffWalkToTheirBuilding(GameTestHelper context) {
		TestVillages.floor(context);
		MinecraftServer server = context.getLevel().getServer();
		CivServer civ = CivServer.get(server);
		boolean wasPaused = civ.clock().paused();
		civ.clock().pause();
		TestCleanup.onFinish(context, () -> {
			civ.clock().simTime(civ.worldTime(server));
			if (!wasPaused) {
				civ.clock().resume();
			}
		});

		AtomicReference<CitizenEntity> bodyRef = new AtomicReference<>();
		AtomicReference<BlockPos> cornerRef = new AtomicReference<>();

		context.startSequence()
			.thenWaitUntil(() -> TestVillages.assertEntityTicking(context))
			.thenExecute(() -> {
				ServerLevel level = context.getLevel();
				setTimeOfDay(server, 3000);
				BlockPos centre = context.absolutePos(new BlockPos(4, 1, 4));
				Village village = TestVillages.contented(server, VILLAGE_ID,
					new Pos(centre.getX(), centre.getY(), centre.getZ()));
				village.buildRadius = 20;
				TestCleanup.onFinish(context, () -> TestKingdoms.remove(civ.state(), village));

				BlockPos corner = context.absolutePos(new BlockPos(14, 1, 14));
				cornerRef.set(corner);
				Set<Pos> footprint = new HashSet<>();
				for (int x = 0; x < 3; x++) {
					for (int z = 0; z < 3; z++) {
						footprint.add(new Pos(corner.getX() + x, corner.getY(), corner.getZ() + z));
					}
				}
				Building hall = new Building(village.newId(), Building.TOWN_HALL, 1,
					new Pos(corner.getX(), corner.getY(), corner.getZ()), 0, footprint, 0, 0);
				village.buildings.add(hall);
				village.buildingEffects.put(hall.id(), new Effects(0, 0, 0, 80, true, 0, 2));

				Citizen citizen = new Citizen(village.newId(), "Sam", false, false);
				citizen.job = Job.STAFF;
				citizen.jobOverride = Job.STAFF;
				citizen.workplaceId = hall.id();
				citizen.workplaceOverride = hall.id();
				village.citizens.add(citizen);

				CitizenEntity body = CivEntities.CITIZEN.create(level, EntitySpawnReason.EVENT);
				body.bind(village.id, citizen.id);
				body.setPos(centre.getX() + 0.5, centre.getY(), centre.getZ() + 0.5);
				body.setPersistenceRequired();
				level.addFreshEntity(body);
				TestCleanup.onFinish(context, body::discard);
				bodyRef.set(body);
			})
			.thenWaitUntil(() -> {
				CitizenEntity body = bodyRef.get();
				BlockPos corner = cornerRef.get();
				double distance = Math.hypot(body.getX() - (corner.getX() + 1.5), body.getZ() - (corner.getZ() + 1.5));
				context.assertTrue(distance <= 3.0, "waiting for staff at building: " + distance);
			})
			.thenSucceed();
	}
}
