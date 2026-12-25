package io.github.suhass3106.civilizations.military;

import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.citizen.CivEntities;
import io.github.suhass3106.civilizations.citizen.TestVillages;
import io.github.suhass3106.civilizations.military.FightCounters.Sample;
import io.github.suhass3106.civilizations.military.SoldierDriver.FailedSearch;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.military.mind.EnemyClaims;
import io.github.suhass3106.civilizations.sim.military.mind.SoldierAction;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.TestCleanup;
import io.github.suhass3106.civilizations.world.TestClock;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

final class Scenes {
	private static final int SWING_INTERVAL = 20;
	private static final int NARROW_DISTANCE = 6;

	final GameTestHelper context;
	final Village village;
	final List<CitizenEntity> guards = new ArrayList<>();
	final List<Mob> enemies = new ArrayList<>();
	final FightCounters counters = new FightCounters();
	private final Map<CitizenEntity, FailedSearch> failures = new IdentityHashMap<>();
	private final Map<LivingEntity, Float> health = new IdentityHashMap<>();
	private final Set<CitizenEntity> swinging = new HashSet<>();
	private long changesSeen;
	private BlockPos narrow;
	private boolean closed;

	private Scenes(GameTestHelper context, int villageId) {
		this.context = context;
		BlockPos centre = context.absolutePos(new BlockPos(8, 1, 8));
		village = TestVillages.contented(server(), villageId, new Pos(centre.getX(), centre.getY(), centre.getZ()));
		village.buildRadius = 24;
		TestCleanup.onFinish(context, () -> TestKingdoms.remove(civ().state(), village));
	}

	static GameTestSequence ready(GameTestHelper context) {
		TestVillages.floor(context);
		MinecraftServer server = context.getLevel().getServer();
		CivServer civ = CivServer.get(server);
		boolean wasPaused = civ.clock().paused();
		civ.clock().pause();
		TestClock.dayShift(server);
		TestCleanup.onFinish(context, () -> {
			civ.clock().simTime(civ.worldTime(server));
			if (!wasPaused) {
				civ.clock().resume();
			}
		});
		return context.startSequence().thenWaitUntil(() -> TestVillages.assertEntityTicking(context));
	}

	static Scenes open(GameTestHelper context, int villageId) {
		return new Scenes(context, villageId);
	}

	static Scenes door(GameTestHelper context, int villageId) {
		Scenes scene = open(context, villageId);
		scene.walls(4, 11, 12, 18, 3, Blocks.STONE);
		scene.fill(4, 4, 11, 12, 4, 18, Blocks.STONE.defaultBlockState());
		scene.putDoor(8, 11);
		return scene;
	}

	static Scenes bridge(GameTestHelper context, int villageId) {
		Scenes scene = open(context, villageId);
		scene.fill(-2, 1, 8, 7, 3, 12, Blocks.STONE.defaultBlockState());
		scene.fill(9, 1, 8, 20, 3, 12, Blocks.STONE.defaultBlockState());
		scene.narrow = context.absolutePos(new BlockPos(8, 1, 10));
		return scene;
	}

	static Scenes pillar(GameTestHelper context, int villageId) {
		Scenes scene = open(context, villageId);
		scene.fill(8, 1, 14, 8, 4, 14, Blocks.STONE.defaultBlockState());
		scene.closed = true;
		return scene;
	}

	static Scenes pit(GameTestHelper context, int villageId) {
		Scenes scene = open(context, villageId);
		scene.walls(3, 3, 5, 5, 3, Blocks.STONE);
		scene.closed = true;
		return scene;
	}

	static Scenes closedWall(GameTestHelper context, int villageId) {
		Scenes scene = open(context, villageId);
		scene.walls(4, 11, 12, 18, 3, Blocks.STONE);
		scene.fill(8, 1, 11, 8, 2, 11, Blocks.AIR.defaultBlockState());
		return scene;
	}

	void closeTheWall() {
		fill(8, 1, 11, 8, 2, 11, Blocks.STONE.defaultBlockState());
		closed = true;
	}

	void openThePit() {
		fill(5, 1, 4, 5, 2, 4, Blocks.AIR.defaultBlockState());
		closed = false;
	}

	private MinecraftServer server() {
		return context.getLevel().getServer();
	}

	private CivServer civ() {
		return CivServer.get(server());
	}

	void fill(int fromX, int fromY, int fromZ, int toX, int toY, int toZ, BlockState state) {
		BlockPos from = context.absolutePos(new BlockPos(fromX, fromY, fromZ));
		BlockPos to = context.absolutePos(new BlockPos(toX, toY, toZ));
		BlockPos.betweenClosed(from, to).forEach(pos -> context.getLevel().setBlock(pos, state, Block.UPDATE_ALL));
	}

	private void walls(int fromX, int fromZ, int toX, int toZ, int height, Block block) {
		fill(fromX, 1, fromZ, toX, height, toZ, block.defaultBlockState());
		fill(fromX + 1, 1, fromZ + 1, toX - 1, height, toZ - 1, Blocks.AIR.defaultBlockState());
	}

	private void putDoor(int x, int z) {
		BlockState door = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.SOUTH);
		narrow = context.absolutePos(new BlockPos(x, 1, z));
		context.getLevel().setBlock(narrow, door, Block.UPDATE_CLIENTS);
		context.getLevel().setBlock(narrow.above(), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER),
			Block.UPDATE_CLIENTS);
	}

	CitizenEntity guard(int x, int z) {
		return citizen(Job.GUARD, x, z, 2 * (guards.size() + 1));
	}

	CitizenEntity citizen(Job job, int x, int z, int id) {
		Citizen record = new Citizen(id, "C" + id, false, false);
		record.job = job;
		record.jobOverride = job;
		village.citizens.add(record);
		village.nextId = Math.max(village.nextId, id + 1);
		ServerLevel level = context.getLevel();
		CitizenEntity body = CivEntities.CITIZEN.create(level, EntitySpawnReason.EVENT);
		body.bind(village.id, id);
		BlockPos pos = context.absolutePos(new BlockPos(x, 1, z));
		body.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
		body.setPersistenceRequired();
		level.addFreshEntity(body);
		body.show(record);
		TestCleanup.onFinish(context, body::discard);
		if (job == Job.GUARD) {
			guards.add(body);
		}
		return body;
	}

	Mob enemy(int x, int y, int z, boolean moves) {
		Mob enemy = EntityTypes.HUSK.create(context.getLevel(), EntitySpawnReason.EVENT);
		BlockPos pos = context.absolutePos(new BlockPos(x, y, z));
		enemy.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
		enemy.setPersistenceRequired();
		enemy.setNoAi(!moves);
		context.getLevel().addFreshEntity(enemy);
		TestCleanup.onFinish(context, enemy::discard);
		enemies.add(enemy);
		return enemy;
	}

	boolean enemiesAreDead() {
		return enemies.stream().noneMatch(LivingEntity::isAlive);
	}

	void sample() {
		learnChanges();
		countHits();
		Map<Integer, Sample> samples = new HashMap<>();
		Set<Integer> atNarrow = new HashSet<>();
		for (CitizenEntity guard : guards) {
			if (!guard.isAlive()) {
				continue;
			}
			countSearch(guard);
			LivingEntity target = guard.getTarget();
			boolean inReach = enemies.stream().anyMatch(e -> e.isAlive() && guard.distanceTo(e) < 2.5);
			samples.put(guard.getId(), new Sample(at(guard), !closed && !enemiesAreDead(),
				target == null ? OptionalInt.empty() : OptionalInt.of(target.getId()), share(guard),
				hasPlace(guard),
				!guard.getNavigation().isDone(), inReach, guard.hurtTime > 0));
			if (narrow != null && guard.blockPosition().closerThan(narrow, NARROW_DISTANCE)) {
				atNarrow.add(guard.getId());
			}
		}
		counters.tick(samples, atNarrow);
	}

	private double share(CitizenEntity guard) {
		return EnemyClaims.share(civ().garrisons().post(guard)
			.map(post -> post.soldier().combat.attackInterval()).orElse(SWING_INTERVAL));
	}

	private boolean hasPlace(CitizenEntity guard) {
		return civ().garrisons().post(guard)
			.flatMap(post -> post.group().plan(post.squad()).map(plan -> plan.places().containsKey(post.soldier().id)))
			.orElse(false);
	}

	private void learnChanges() {
		long now = context.getLevel().getGameTime();
		civ().garrisons().group(village.id).ifPresent(group ->
			group.changesSince(changesSeen).forEach(counters::blockChanged));
		changesSeen = now;
	}

	private void countSearch(CitizenEntity guard) {
		guard.driver().lastFailure().filter(failure -> failures.put(guard, failure) != failure).ifPresent(failure ->
			counters.failedSearch(guard.getId(), vector(failure.from()), vector(failure.to())));
	}

	private static Vec3d vector(BlockPos pos) {
		return new Vec3d(pos.getX(), pos.getY(), pos.getZ());
	}

	private void countHits() {
		Map<LivingEntity, Integer> swings = new IdentityHashMap<>();
		for (CitizenEntity guard : guards) {
			boolean starts = guard.swinging && swinging.add(guard);
			if (!guard.swinging) {
				swinging.remove(guard);
			}
			LivingEntity target = guard.driver().action() instanceof SoldierAction.Hit hit
				&& context.getLevel().getEntity(hit.target()) instanceof LivingEntity struck ? struck : guard.getTarget();
			if (starts && !guard.getMainHandItem().is(Items.BOW) && target != null && guard.distanceTo(target) < 3) {
				swings.merge(target, 1, Integer::sum);
			}
		}
		swings.forEach((target, count) -> {
			boolean hurt = target.getHealth() < health.getOrDefault(target, target.getMaxHealth());
			for (int i = 0; i < count; i++) {
				counters.hit(i > 0 || !hurt);
			}
		});
		enemies.forEach(enemy -> health.put(enemy, enemy.getHealth()));
	}

	private static Vec3d at(LivingEntity body) {
		return new Vec3d(body.getX(), body.getY(), body.getZ());
	}
}
