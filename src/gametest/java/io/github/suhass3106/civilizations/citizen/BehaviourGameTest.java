package io.github.suhass3106.civilizations.citizen;

import io.github.suhass3106.civilizations.construction.BlockStrings;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.TestCleanup;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;

public final class BehaviourGameTest {
	private static final double GOLEM_REMOVAL_RANGE = 64;
	private static final double TNT_CENTRE = 0.0625;
	private static final float TNT_POWER = 4;
	private static final int FIRST_ID = 9401;
	private static final long DAY = 24000;

	private static Holder<WorldClock> clock(MinecraftServer server) {
		return server.registryAccess().get(WorldClocks.OVERWORLD).orElseThrow();
	}

	private static void setTimeOfDay(MinecraftServer server, long target) {
		long now = Math.floorMod(server.overworld().getOverworldClockTime(), DAY);
		server.clockManager().addTicks(clock(server), (int) Math.floorMod(target - now, DAY));
	}

	private static void pauseSimulationClock(GameTestHelper context) {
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
	}

	private static GameTestSequence readySequence(GameTestHelper context) {
		TestVillages.floor(context);
		pauseSimulationClock(context);
		return context.startSequence().thenWaitUntil(() -> TestVillages.assertEntityTicking(context));
	}

	private static Village village(GameTestHelper context, int id, int radius) {
		BlockPos centre = context.absolutePos(new BlockPos(8, 1, 8));
		Village village = TestVillages.contented(context.getLevel().getServer(), id,
			new Pos(centre.getX(), centre.getY(), centre.getZ()));
		village.buildRadius = radius;
		TestCleanup.onFinish(context, () -> forget(context, village));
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
		TestCleanup.onFinish(context, body::discard);
		return body;
	}

	private static void forget(GameTestHelper context, Village village) {
		TestKingdoms.remove(CivServer.get(context.getLevel().getServer()).state(), village);
	}

	private static double horizontal(CitizenEntity body, Village village) {
		return Math.hypot(body.getX() - village.centre.x() - 0.5, body.getZ() - village.centre.z() - 0.5);
	}

	private static BlockState bed(String part) {
		return BlockStrings.parse("minecraft:red_bed[facing=north,occupied=false,part=" + part + "]").orElseThrow();
	}

	private static void addHouseWithBed(ServerLevel level, GameTestHelper context, Village village, Citizen citizen) {
		BlockPos head = context.absolutePos(new BlockPos(12, 1, 12));
		level.setBlock(head.relative(Direction.SOUTH), bed("foot"), 3);
		level.setBlock(head, bed("head"), 3);
		Set<Pos> footprint = new HashSet<>();
		footprint.add(new Pos(head.getX(), head.getY(), head.getZ()));
		village.buildings.add(new Building(village.newId(), Building.HOUSE, 1,
			new Pos(head.getX() - 1, head.getY(), head.getZ() - 1), 0, footprint, 1, 0));
		citizen.homeBuildingId = village.buildings.get(village.buildings.size() - 1).id();
	}

	@GameTest(environment = "civilizations:flees", setupTicks = 0, maxTicks = 100000, manualOnly = true)
	public void fleesFromZombie(GameTestHelper context) {
		AtomicReference<CitizenEntity> bodyRef = new AtomicReference<>();
		AtomicReference<Zombie> zombieRef = new AtomicReference<>();
		readySequence(context)
			.thenExecute(() -> {
				Village village = village(context, FIRST_ID, 12);
				setTimeOfDay(context.getLevel().getServer(), 6000);
				Citizen citizen = citizen(village, Job.BUILDER);
				bodyRef.set(body(context, village, citizen, 8, 8));
				Zombie zombie = EntityTypes.ZOMBIE.spawn(context.getLevel(),
					context.absolutePos(new BlockPos(11, 1, 8)), EntitySpawnReason.COMMAND);
				zombie.setNoAi(true);
				zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
				TestCleanup.onFinish(context, zombie::discard);
				zombieRef.set(zombie);
			})
			.thenExecuteAfter(100, () -> {
				CitizenEntity body = bodyRef.get();
				Zombie zombie = zombieRef.get();
				context.assertTrue(body.distanceTo(zombie) > 6,
					"distance " + body.distanceTo(zombie) + " pos " + body.position());
			})
			.thenSucceed();
	}

	@GameTest(environment = "civilizations:sleeps", setupTicks = 0, maxTicks = 100000)
	public void sleepsInBedAtNight(GameTestHelper context) {
		ServerLevel level = context.getLevel();
		AtomicReference<CitizenEntity> bodyRef = new AtomicReference<>();
		readySequence(context)
			.thenExecute(() -> {
				Village village = village(context, FIRST_ID + 1, 12);
				Citizen citizen = citizen(village, Job.BUILDER);
				addHouseWithBed(level, context, village, citizen);
				bodyRef.set(body(context, village, citizen, 8, 8));
				setTimeOfDay(level.getServer(), 13000);
			})
			.thenWaitUntil(() -> context.assertTrue(bodyRef.get().isSleeping(), "waiting to sleep"))
			.thenExecute(() -> setTimeOfDay(level.getServer(), 1000))
			.thenWaitUntil(() -> context.assertTrue(!bodyRef.get().isSleeping(), "waiting to wake"))
			.thenSucceed();
	}

	private static void stopMonsterSpawns(GameTestHelper context) {
		MinecraftServer server = context.getLevel().getServer();
		GameRules rules = context.getLevel().getGameRules();
		boolean before = rules.get(GameRules.SPAWN_MONSTERS);
		rules.set(GameRules.SPAWN_MONSTERS, false, server);
		TestCleanup.onFinish(context, () -> rules.set(GameRules.SPAWN_MONSTERS, before, server));
	}

	private static void follow(ServerPlayer player, CitizenEntity body) {
		player.teleportTo(body.getX() + 1.5, body.getY(), body.getZ());
	}

	private static void removeGolems(CitizenEntity body) {
		body.level().getEntitiesOfClass(IronGolem.class, body.getBoundingBox().inflate(GOLEM_REMOVAL_RANGE))
			.forEach(IronGolem::discard);
	}

	private static GameTestSequence sleeper(GameTestHelper context, int id, AtomicReference<CitizenEntity> bodyRef) {
		ServerLevel level = context.getLevel();
		stopMonsterSpawns(context);
		return readySequence(context)
			.thenExecute(() -> {
				Village village = village(context, id, 12);
				Citizen citizen = citizen(village, Job.BUILDER);
				addHouseWithBed(level, context, village, citizen);
				bodyRef.set(body(context, village, citizen, 11, 11));
				setTimeOfDay(level.getServer(), 13000);
			})
			.thenWaitUntil(() -> context.assertTrue(bodyRef.get().isSleeping(), "waiting to sleep"));
	}

	private static void breakBed(GameTestHelper context) {
		for (int z = 12; z <= 13; z++) {
			context.getLevel().setBlock(context.absolutePos(new BlockPos(12, 1, z)), Blocks.AIR.defaultBlockState(), 3);
		}
	}

	@GameTest(environment = "civilizations:hurt_sleepers", setupTicks = 0, maxTicks = 100000)
	public void sleeperWithABrokenBedStaysUp(GameTestHelper context) {
		AtomicReference<CitizenEntity> bodyRef = new AtomicReference<>();
		sleeper(context, FIRST_ID + 30, bodyRef)
			.thenExecute(() -> breakBed(context))
			.thenIdle(5)
			.thenExecuteFor(60, () -> context.assertTrue(!bodyRef.get().isSleeping(), "asleep without a bed"))
			.thenSucceed();
	}

	@GameTest(environment = "civilizations:hurt_sleepers", setupTicks = 0, maxTicks = 100000, manualOnly = true)
	public void hurtSleeperStaysUpAndSleepsLater(GameTestHelper context) {
		ServerLevel level = context.getLevel();
		AtomicReference<CitizenEntity> bodyRef = new AtomicReference<>();
		sleeper(context, FIRST_ID + 31, bodyRef)
			.thenExecute(() -> bodyRef.get().hurtServer(level, level.damageSources().generic(), 1))
			.thenExecuteFor(60, () -> context.assertTrue(!bodyRef.get().isSleeping(), "asleep after damage"))
			.thenWaitUntil(() -> context.assertTrue(bodyRef.get().isSleeping(), "waiting to sleep again"))
			.thenSucceed();
	}

	@GameTest(environment = "civilizations:hurt_sleepers", setupTicks = 0, maxTicks = 100000)
	public void sleeperWithABrokenBedFightsAndDiesAtNight(GameTestHelper context) {
		ServerLevel level = context.getLevel();
		AtomicReference<CitizenEntity> bodyRef = new AtomicReference<>();
		AtomicReference<ServerPlayer> playerRef = new AtomicReference<>();
		sleeper(context, FIRST_ID + 32, bodyRef)
			.thenExecute(() -> {
				breakBed(context);
				playerRef.set(GuardGameTest.playerAt(context, 9, 11));
			})
			.thenIdle(5)
			.thenWaitUntil(() -> {
				removeGolems(bodyRef.get());
				follow(playerRef.get(), bodyRef.get());
				bodyRef.get().hurtServer(level, level.damageSources().playerAttack(playerRef.get()), 1);
				context.assertTrue(bodyRef.get().getTarget() == playerRef.get(), "waiting for the citizen to attack");
			})
			.thenExecuteFor(20, () -> {
				removeGolems(bodyRef.get());
				context.assertTrue(bodyRef.get().getTarget() == playerRef.get(), "the citizen attacks the player");
				context.assertTrue(!bodyRef.get().isSleeping(), "the citizen stands");
			})
			.thenExecute(() -> bodyRef.get().hurtServer(level, level.damageSources().playerAttack(playerRef.get()), 100))
			.thenWaitUntil(() -> context.assertTrue(bodyRef.get().isRemoved(), "waiting for the dead body to go"))
			.thenSucceed();
	}

	private static void blast(GameTestHelper context, BlockPos tnt) {
		Vec3 centre = Vec3.atBottomCenterOf(context.absolutePos(tnt)).add(0, TNT_CENTRE, 0);
		context.getLevel().explode(null, centre.x(), centre.y(), centre.z(), TNT_POWER, Level.ExplosionInteraction.NONE);
	}

	private static void placeStone(GameTestHelper context, BlockPos from, BlockPos to) {
		BlockPos.betweenClosed(context.absolutePos(from), context.absolutePos(to))
			.forEach(pos -> context.getLevel().setBlock(pos, Blocks.STONE.defaultBlockState(), 3));
	}

	@GameTest(environment = "civilizations:hurt_sleepers", setupTicks = 0, maxTicks = 100000)
	public void tntOnTheFloorBesideTheBedKillsASleeper(GameTestHelper context) {
		AtomicReference<CitizenEntity> bodyRef = new AtomicReference<>();
		sleeper(context, FIRST_ID + 33, bodyRef)
			.thenIdle(20)
			.thenExecute(() -> {
				blast(context, new BlockPos(11, 1, 12));
				context.assertTrue(bodyRef.get().isDeadOrDying(), "health after the blast " + bodyRef.get().getHealth());
			})
			.thenSucceed();
	}

	@GameTest(environment = "civilizations:hurt_sleepers", setupTicks = 0, maxTicks = 100000)
	public void tntOnABlockBesideTheBedKillsASleeper(GameTestHelper context) {
		AtomicReference<CitizenEntity> bodyRef = new AtomicReference<>();
		sleeper(context, FIRST_ID + 34, bodyRef)
			.thenIdle(20)
			.thenExecute(() -> {
				placeStone(context, new BlockPos(11, 1, 12), new BlockPos(11, 1, 12));
				blast(context, new BlockPos(11, 2, 12));
				context.assertTrue(bodyRef.get().isDeadOrDying(), "health after the blast " + bodyRef.get().getHealth());
			})
			.thenSucceed();
	}

	@GameTest(environment = "civilizations:hurt_sleepers", setupTicks = 0, maxTicks = 100000)
	public void aWallProtectsASleeperFromTnt(GameTestHelper context) {
		AtomicReference<CitizenEntity> bodyRef = new AtomicReference<>();
		sleeper(context, FIRST_ID + 35, bodyRef)
			.thenIdle(20)
			.thenExecute(() -> {
				placeStone(context, new BlockPos(11, 1, 9), new BlockPos(11, 4, 15));
				blast(context, new BlockPos(9, 1, 12));
				context.assertTrue(bodyRef.get().getHealth() >= 18, "health after the blast " + bodyRef.get().getHealth());
			})
			.thenSucceed();
	}

	@GameTest(environment = "civilizations:homeless", setupTicks = 0, maxTicks = 100000)
	public void homelessStaysNearCentreAtNight(GameTestHelper context) {
		AtomicReference<Village> villageRef = new AtomicReference<>();
		AtomicReference<CitizenEntity> bodyRef = new AtomicReference<>();
		readySequence(context)
			.thenExecute(() -> {
				Village village = village(context, FIRST_ID + 2, 12);
				villageRef.set(village);
				Citizen citizen = citizen(village, Job.BUILDER);
				bodyRef.set(body(context, village, citizen, 14, 8));
				setTimeOfDay(context.getLevel().getServer(), 13000);
			})
			.thenExecuteAfter(300, () -> {
				double dist = horizontal(bodyRef.get(), villageRef.get());
				context.assertTrue(dist <= 8.5, "distance " + dist);
			})
			.thenSucceed();
	}

	@GameTest(environment = "civilizations:returns", setupTicks = 0, maxTicks = 100000)
	public void returnsIntoVillage(GameTestHelper context) {
		AtomicReference<Village> villageRef = new AtomicReference<>();
		AtomicReference<CitizenEntity> bodyRef = new AtomicReference<>();
		readySequence(context)
			.thenExecute(() -> {
				Village village = village(context, FIRST_ID + 3, 4);
				villageRef.set(village);
				setTimeOfDay(context.getLevel().getServer(), 6000);
				Citizen citizen = citizen(village, Job.IDLE);
				bodyRef.set(body(context, village, citizen, 18, 8));
			})
			.thenExecuteAfter(400, () -> {
				double dist = horizontal(bodyRef.get(), villageRef.get());
				context.assertTrue(dist <= 6, "distance " + dist);
			})
			.thenSucceed();
	}

	@GameTest(environment = "civilizations:returns_after_night", setupTicks = 0, maxTicks = 100000)
	public void returnsIntoVillageAfterNight(GameTestHelper context) {
		AtomicReference<Village> villageRef = new AtomicReference<>();
		AtomicReference<CitizenEntity> bodyRef = new AtomicReference<>();
		readySequence(context)
			.thenExecute(() -> {
				setTimeOfDay(context.getLevel().getServer(), 13000);
				Village village = village(context, FIRST_ID + 6, 4);
				villageRef.set(village);
				setTimeOfDay(context.getLevel().getServer(), 6000);
				Citizen citizen = citizen(village, Job.IDLE);
				bodyRef.set(body(context, village, citizen, 18, 8));
			})
			.thenExecuteAfter(400, () -> {
				Village village = villageRef.get();
				context.assertValueEqual(village.buildRadius, 4, "build radius kept");
				double dist = horizontal(bodyRef.get(), village);
				context.assertTrue(dist <= 6, "distance " + dist);
			})
			.thenSucceed();
	}

	@GameTest(environment = "civilizations:farming", setupTicks = 0, maxTicks = 100000)
	public void farmingChangesNoBlocks(GameTestHelper context) {
		ServerLevel level = context.getLevel();
		AtomicReference<CitizenEntity> bodyRef = new AtomicReference<>();
		AtomicReference<BlockPos> cornerRef = new AtomicReference<>();
		BlockState[] before = new BlockState[9];
		readySequence(context)
			.thenExecute(() -> {
				Village village = village(context, FIRST_ID + 4, 12);
				setTimeOfDay(level.getServer(), 3000);
				Citizen citizen = citizen(village, Job.FARMER);
				BlockPos corner = context.absolutePos(new BlockPos(14, 1, 14));
				cornerRef.set(corner);
				Set<Pos> footprint = new HashSet<>();
				for (int x = 0; x < 3; x++) {
					for (int z = 0; z < 3; z++) {
						footprint.add(new Pos(corner.getX() + x, corner.getY(), corner.getZ() + z));
						before[x * 3 + z] = level.getBlockState(corner.offset(x, 0, z));
					}
				}
				village.buildings.add(new Building(village.newId(), Building.WHEAT_FIELD, 1,
					new Pos(corner.getX(), corner.getY(), corner.getZ()), 0, footprint, 0, 1));
				bodyRef.set(body(context, village, citizen, 8, 8));
			})
			.thenExecuteAfter(400, () -> {
				BlockPos corner = cornerRef.get();
				CitizenEntity body = bodyRef.get();
				for (int x = 0; x < 3; x++) {
					for (int z = 0; z < 3; z++) {
						context.assertTrue(level.getBlockState(corner.offset(x, 0, z)) == before[x * 3 + z],
							"block unchanged");
					}
				}
				double distance = Math.hypot(body.getX() - (corner.getX() + 1.5), body.getZ() - (corner.getZ() + 1.5));
				context.assertTrue(distance <= 4.5, "near the field: " + distance + " " + body.activity()
					+ " time " + level.getOverworldClockTime() + " nav " + body.getNavigation().isDone()
					+ " pos " + body.position() + " field " + corner);
			})
			.thenSucceed();
	}

	@GameTest(environment = "civilizations:wall", setupTicks = 0, maxTicks = 100000)
	public void zombieBehindWallDoesNotWakeSleeper(GameTestHelper context) {
		ServerLevel level = context.getLevel();
		AtomicReference<CitizenEntity> bodyRef = new AtomicReference<>();
		readySequence(context)
			.thenExecute(() -> {
				Village village = village(context, FIRST_ID + 5, 12);
				Citizen citizen = citizen(village, Job.BUILDER);
				addHouseWithBed(level, context, village, citizen);
				for (int y = 1; y <= 3; y++) {
					for (int z = 9; z <= 15; z++) {
						level.setBlock(context.absolutePos(new BlockPos(14, y, z)),
							Blocks.STONE.defaultBlockState(), 2);
					}
				}
				bodyRef.set(body(context, village, citizen, 11, 11));
				Zombie zombie = EntityTypes.ZOMBIE.spawn(level, context.absolutePos(new BlockPos(16, 1, 12)),
					EntitySpawnReason.COMMAND);
				zombie.setNoAi(true);
				zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
				TestCleanup.onFinish(context, zombie::discard);
				setTimeOfDay(level.getServer(), 13000);
			})
			.thenWaitUntil(() -> context.assertTrue(bodyRef.get().isSleeping(), "waiting to sleep"))
			.thenIdle(60)
			.thenExecute(() -> context.assertTrue(bodyRef.get().isSleeping(), "still asleep"))
			.thenSucceed();
	}
}
