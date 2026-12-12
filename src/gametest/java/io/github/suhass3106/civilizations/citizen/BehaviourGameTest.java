package io.github.suhass3106.civilizations.citizen;

import io.github.suhass3106.civilizations.construction.BlockStrings;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;

public final class BehaviourGameTest {
	private static final int FIRST_ID = 9401;
	private static final long DAY = 24000;

	private static Holder<WorldClock> clock(MinecraftServer server) {
		return server.registryAccess().get(WorldClocks.OVERWORLD).orElseThrow();
	}

	private static void setTimeOfDay(MinecraftServer server, long target) {
		long now = Math.floorMod(server.overworld().getOverworldClockTime(), DAY);
		server.clockManager().addTicks(clock(server), (int) Math.floorMod(target - now, DAY));
	}

	private static Village village(GameTestHelper context, int id, int radius) {
		TestVillages.floor(context);
		BlockPos centre = context.absolutePos(new BlockPos(8, 1, 8));
		Village village = TestVillages.contented(context.getLevel().getServer(), id,
			new Pos(centre.getX(), centre.getY(), centre.getZ()));
		village.buildRadius = radius;
		return village;
	}

	private static Citizen citizen(Village village, Job job) {
		Citizen citizen = new Citizen(village.newId(), "Ann", false, false);
		citizen.job = job;
		citizen.jobOverride = job;
		village.citizens.add(citizen);
		return citizen;
	}

	private static CitizenEntity body(GameTestHelper context, Village village, Citizen citizen, int dx, int dz) {
		ServerLevel level = context.getLevel();
		CitizenEntity body = CivEntities.CITIZEN.create(level, EntitySpawnReason.EVENT);
		body.bind(village.id, citizen.id);
		BlockPos pos = context.absolutePos(new BlockPos(dx, 1, dz));
		body.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
		body.setPersistenceRequired();
		level.addFreshEntity(body);
		return body;
	}

	private static void forget(GameTestHelper context, Village village) {
		CivServer.get(context.getLevel().getServer()).state().villages.remove(village);
		TestVillages.release(context);
	}

	private static double horizontal(CitizenEntity body, Village village) {
		return Math.hypot(body.getX() - village.centre.x() - 0.5, body.getZ() - village.centre.z() - 0.5);
	}

	private static BlockState bed(String part) {
		return BlockStrings.parse("minecraft:red_bed[facing=north,occupied=false,part=" + part + "]").orElseThrow();
	}

	@GameTest(environment = "civilizations:flees", setupTicks = 0, maxTicks = 200)
	public void fleesFromZombie(GameTestHelper context) {
		Village village = village(context, FIRST_ID, 12);
		setTimeOfDay(context.getLevel().getServer(), 6000);
		Citizen citizen = citizen(village, Job.BUILDER);
		CitizenEntity body = body(context, village, citizen, 8, 8);
		Zombie zombie = EntityTypes.ZOMBIE.spawn(context.getLevel(), context.absolutePos(new BlockPos(11, 1, 8)),
			EntitySpawnReason.COMMAND);
		zombie.setNoAi(true);
		zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
		context.runAfterDelay(100, () -> {
			context.assertTrue(body.distanceTo(zombie) > 6, "distance " + body.distanceTo(zombie) + " pos " + body.position());
			zombie.discard();
			body.discard();
			forget(context, village);
			context.succeed();
		});
	}

	@GameTest(environment = "civilizations:sleeps", setupTicks = 0, maxTicks = 500)
	public void sleepsInBedAtNight(GameTestHelper context) {
		ServerLevel level = context.getLevel();
		Village village = village(context, FIRST_ID + 1, 12);
		Citizen citizen = citizen(village, Job.BUILDER);
		BlockPos head = context.absolutePos(new BlockPos(12, 1, 12));
		level.setBlock(head.relative(Direction.SOUTH), bed("foot"), 3);
		level.setBlock(head, bed("head"), 3);
		Set<Pos> footprint = new HashSet<>();
		footprint.add(new Pos(head.getX(), head.getY(), head.getZ()));
		village.buildings.add(new Building(village.newId(), Building.HOUSE, 1,
			new Pos(head.getX() - 1, head.getY(), head.getZ() - 1), 0, footprint, false, 1, 0));
		citizen.homeBuildingId = village.buildings.get(village.buildings.size() - 1).id();
		CitizenEntity body = body(context, village, citizen, 8, 8);
		setTimeOfDay(level.getServer(), 13000);
		AtomicInteger phase = new AtomicInteger();
		context.succeedWhen(() -> {
			if (phase.get() == 0) {
				if (body.isSleeping()) {
					phase.set(1);
					setTimeOfDay(level.getServer(), 1000);
				}
				context.assertTrue(false, "waiting to sleep");
			}
			context.assertTrue(!body.isSleeping(), "waiting to wake");
			body.discard();
			forget(context, village);
		});
	}

	@GameTest(environment = "civilizations:homeless", setupTicks = 0, maxTicks = 500)
	public void homelessStaysNearCentreAtNight(GameTestHelper context) {
		Village village = village(context, FIRST_ID + 2, 12);
		Citizen citizen = citizen(village, Job.BUILDER);
		CitizenEntity body = body(context, village, citizen, 14, 8);
		setTimeOfDay(context.getLevel().getServer(), 13000);
		context.runAfterDelay(300, () -> {
			context.assertTrue(horizontal(body, village) <= 8.5, "distance " + horizontal(body, village));
			body.discard();
			forget(context, village);
			context.succeed();
		});
	}

	@GameTest(environment = "civilizations:returns", setupTicks = 0, maxTicks = 500)
	public void returnsIntoVillage(GameTestHelper context) {
		Village village = village(context, FIRST_ID + 3, 4);
		setTimeOfDay(context.getLevel().getServer(), 6000);
		Citizen citizen = citizen(village, Job.IDLE);
		CitizenEntity body = body(context, village, citizen, 18, 8);
		context.runAfterDelay(400, () -> {
			context.assertTrue(horizontal(body, village) <= 6, "distance " + horizontal(body, village));
			body.discard();
			forget(context, village);
			context.succeed();
		});
	}

	@GameTest(environment = "civilizations:farming", setupTicks = 0, maxTicks = 500)
	public void farmingChangesNoBlocks(GameTestHelper context) {
		ServerLevel level = context.getLevel();
		Village village = village(context, FIRST_ID + 4, 12);
		setTimeOfDay(level.getServer(), 3000);
		Citizen citizen = citizen(village, Job.FARMER);
		BlockState[] before = new BlockState[9];
		BlockPos corner = context.absolutePos(new BlockPos(14, 1, 14));
		Set<Pos> footprint = new HashSet<>();
		for (int x = 0; x < 3; x++) {
			for (int z = 0; z < 3; z++) {
				footprint.add(new Pos(corner.getX() + x, corner.getY(), corner.getZ() + z));
				before[x * 3 + z] = level.getBlockState(corner.offset(x, 0, z));
			}
		}
		village.buildings.add(new Building(village.newId(), Building.WHEAT_FIELD, 1,
			new Pos(corner.getX(), corner.getY(), corner.getZ()), 0, footprint, false, 0, 1));
		CitizenEntity body = body(context, village, citizen, 8, 8);
		context.runAfterDelay(400, () -> {
			for (int x = 0; x < 3; x++) {
				for (int z = 0; z < 3; z++) {
					context.assertTrue(level.getBlockState(corner.offset(x, 0, z)) == before[x * 3 + z], "block unchanged");
				}
			}
			double distance = Math.hypot(body.getX() - (corner.getX() + 1.5), body.getZ() - (corner.getZ() + 1.5));
			context.assertTrue(distance <= 4.5, "near the field: " + distance + " " + body.activity() + " time " + level.getOverworldClockTime()
				+ " nav " + body.getNavigation().isDone() + " pos " + body.position() + " field " + corner);
			body.discard();
			forget(context, village);
			context.succeed();
		});
	}

	@GameTest(environment = "civilizations:wall", setupTicks = 0, maxTicks = 500)
	public void zombieBehindWallDoesNotWakeSleeper(GameTestHelper context) {
		ServerLevel level = context.getLevel();
		Village village = village(context, FIRST_ID + 5, 12);
		Citizen citizen = citizen(village, Job.BUILDER);
		BlockPos head = context.absolutePos(new BlockPos(12, 1, 12));
		level.setBlock(head.relative(Direction.SOUTH), bed("foot"), 3);
		level.setBlock(head, bed("head"), 3);
		Set<Pos> footprint = new HashSet<>();
		footprint.add(new Pos(head.getX(), head.getY(), head.getZ()));
		village.buildings.add(new Building(village.newId(), Building.HOUSE, 1,
			new Pos(head.getX() - 1, head.getY(), head.getZ() - 1), 0, footprint, false, 1, 0));
		citizen.homeBuildingId = village.buildings.get(village.buildings.size() - 1).id();
		for (int y = 1; y <= 3; y++) {
			for (int z = 9; z <= 15; z++) {
				level.setBlock(context.absolutePos(new BlockPos(14, y, z)), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 2);
			}
		}
		CitizenEntity body = body(context, village, citizen, 11, 11);
		Zombie zombie = EntityTypes.ZOMBIE.spawn(level, context.absolutePos(new BlockPos(16, 1, 12)),
			EntitySpawnReason.COMMAND);
		zombie.setNoAi(true);
		zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
		setTimeOfDay(level.getServer(), 13000);
		AtomicInteger asleepSince = new AtomicInteger(-1);
		AtomicInteger ticks = new AtomicInteger();
		context.succeedWhen(() -> {
			int now = ticks.incrementAndGet();
			if (asleepSince.get() < 0 && body.isSleeping()) {
				asleepSince.set(now);
			}
			context.assertTrue(asleepSince.get() >= 0 && now - asleepSince.get() >= 60, "waiting asleepSince "
				+ asleepSince.get() + " pos " + body.position() + " bed " + head + " activity " + body.activity()
				+ " time " + level.getOverworldClockTime() + " sleeping " + body.isSleeping()
				+ " nav " + body.getNavigation().isDone());
			context.assertTrue(body.isSleeping(), "still asleep");
			zombie.discard();
			body.discard();
			forget(context, village);
		});
	}
}
