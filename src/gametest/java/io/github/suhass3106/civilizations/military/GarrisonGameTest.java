package io.github.suhass3106.civilizations.military;

import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.citizen.CitizenSchedule.Activity;
import io.github.suhass3106.civilizations.citizen.CivEntities;
import io.github.suhass3106.civilizations.citizen.DoorwayTraffic;
import io.github.suhass3106.civilizations.military.body.SoldierBody;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.Alarm;
import io.github.suhass3106.civilizations.sim.military.Garrison;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.TestCleanup;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.phys.Vec3;

public final class GarrisonGameTest {
	private static final int FIRST_ID = 9621;

	private static GameTestSequence scene(GameTestHelper context, int id, AtomicReference<Scenes> scene,
			Consumer<Scenes> people) {
		return Scenes.ready(context).thenExecute(() -> {
			scene.set(Scenes.open(context, FIRST_ID + id));
			people.accept(scene.get());
		});
	}

	private static CivWorldState state(GameTestHelper context) {
		return CivServer.get(context.getLevel().getServer()).state();
	}

	private static int enemyKingdom(GameTestHelper context, Scenes scene, int villageId) {
		CivWorldState state = state(context);
		BlockPos far = context.absolutePos(new BlockPos(8, 1, 8)).offset(400, 0, 0);
		Village other = new Village(villageId, "Enemy " + villageId, new Pos(far.getX(), far.getY(), far.getZ()), 1L);
		Kingdom enemy = TestKingdoms.npc(state, other);
		Kingdom own = Kingdoms.of(state, scene.village.id).orElseThrow();
		int war = Wars.declare(state, own, enemy, "test", context.getLevel().getGameTime()).id;
		TestCleanup.onFinish(context, () -> {
			Wars.end(state, war);
			TestKingdoms.remove(state, other);
		});
		return enemy.id;
	}

	private static SoldierBody enemySoldier(GameTestHelper context, int kingdom, int x, int z) {
		SoldierBody soldier = CivEntities.SOLDIER.create(context.getLevel(), EntitySpawnReason.EVENT);
		BlockPos pos = context.absolutePos(new BlockPos(x, 1, z));
		soldier.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
		soldier.serve(kingdom);
		context.getLevel().addFreshEntity(soldier);
		TestCleanup.onFinish(context, soldier::discard);
		return soldier;
	}

	@GameTest(environment = "civilizations:guards", setupTicks = 0, maxTicks = 300)
	public void guardAttacksAZombieAtFourBlocks(GameTestHelper context) {
		AtomicReference<Scenes> scene = new AtomicReference<>();
		scene(context, 0, scene, s -> {
			s.guard(8, 8);
			s.enemies.add(context.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new BlockPos(12, 1, 8)));
		})
			.thenWaitUntil(() -> {
				Mob zombie = scene.get().enemies.getFirst();
				context.assertTrue(scene.get().guards.getFirst().getTarget() == zombie, "the guard attacks");
				context.assertTrue(zombie.getHealth() < zombie.getMaxHealth(), "the zombie is hurt");
			})
			.thenSucceed();
	}

	@GameTest(environment = "civilizations:guards", setupTicks = 0, maxTicks = 300)
	public void hitIntervalIsTwentyTicks(GameTestHelper context) {
		AtomicReference<Scenes> scene = new AtomicReference<>();
		List<Long> hits = new ArrayList<>();
		float[] health = {0};
		scene(context, 1, scene, s -> {
			s.guard(8, 8);
			health[0] = s.enemy(10, 1, 8, false).getHealth();
		})
			.thenWaitUntil(() -> {
				float now = scene.get().enemies.getFirst().getHealth();
				DamageSource source = scene.get().enemies.getFirst().getLastDamageSource();
				if (now < health[0] && source != null && source.getEntity() == scene.get().guards.getFirst()) {
					hits.add(context.getLevel().getGameTime());
				}
				health[0] = now;
				context.assertTrue(hits.size() >= 3, "waiting for three hits: " + hits.size() + ", health " + now
					+ ", last damage " + source + ", guard at " + scene.get().guards.getFirst().position()
					+ ", enemy at " + scene.get().enemies.getFirst().position());
			})
			.thenExecute(() -> {
				context.assertValueEqual(hits.get(1) - hits.get(0), 20L, "ticks between hits 1 and 2");
				context.assertValueEqual(hits.get(2) - hits.get(1), 20L, "ticks between hits 2 and 3");
			})
			.thenSucceed();
	}

	@GameTest(environment = "civilizations:guards", setupTicks = 0, maxTicks = 300)
	public void weaponStaysWhenAGuardDies(GameTestHelper context) {
		AtomicReference<Scenes> scene = new AtomicReference<>();
		scene(context, 2, scene, s -> {
			for (int i = 0; i < 4; i++) {
				s.guard(6 + i, 8);
			}
		})
			.thenIdle(25)
			.thenExecute(() -> {
				context.assertTrue(scene.get().guards.get(2).getMainHandItem().is(Items.BOW), "the third guard has a bow");
				scene.get().guards.getFirst().hurtServer(context.getLevel(),
					context.getLevel().damageSources().genericKill(), 1000);
			})
			.thenIdle(45)
			.thenExecute(() -> {
				List<CitizenEntity> guards = scene.get().guards;
				context.assertTrue(guards.get(1).getMainHandItem().is(Items.IRON_SWORD), "the second keeps the sword");
				context.assertTrue(guards.get(2).getMainHandItem().is(Items.BOW), "the third keeps the bow");
				context.assertTrue(guards.get(3).getMainHandItem().is(Items.IRON_SWORD), "the fourth keeps the sword");
			})
			.thenSucceed();
	}

	@GameTest(environment = "civilizations:guards", setupTicks = 0, maxTicks = 700)
	public void guardInAPitReportsTrapped(GameTestHelper context) {
		AtomicReference<Scenes> scene = new AtomicReference<>();
		AtomicReference<Vec3> start = new AtomicReference<>();
		Scenes.ready(context)
			.thenExecute(() -> {
				scene.set(Scenes.pit(context, FIRST_ID + 3));
				start.set(scene.get().guard(4, 4).position());
			})
			.thenWaitUntil(() -> context.assertTrue(guardState(context, scene.get()) == SoldierState.TRAPPED,
				"the guard reports that it is trapped"))
			.thenExecute(() -> {
				context.assertTrue(scene.get().guards.getFirst().position().distanceTo(start.get()) < 1, "no teleport");
				scene.get().openThePit();
			})
			.thenWaitUntil(() -> {
				context.assertTrue(guardState(context, scene.get()) == SoldierState.READY, "the guard is ready");
				context.assertTrue(scene.get().guards.getFirst().position().distanceTo(start.get()) > 4,
					"the guard goes out");
			})
			.thenSucceed();
	}

	private static SoldierState guardState(GameTestHelper context, Scenes scene) {
		return Garrison.find(state(context), scene.village.id).orElseThrow().squads.getFirst().members.getFirst().state;
	}

	@GameTest(environment = "civilizations:guards", setupTicks = 0, maxTicks = 300)
	public void sixGuardsDivideThreeEnemies(GameTestHelper context) {
		AtomicReference<Scenes> scene = new AtomicReference<>();
		scene(context, 4, scene, s -> {
			for (int i = 0; i < 6; i++) {
				s.guard(4 + i, 4);
			}
			for (int i = 0; i < 3; i++) {
				s.enemy(4 + 3 * i, 1, 10, false);
			}
		})
			.thenWaitUntil(() -> {
				Map<Mob, Integer> targets = new HashMap<>();
				scene.get().guards.stream().filter(guard -> guard.getTarget() != null)
					.forEach(guard -> targets.merge((Mob) guard.getTarget(), 1, Integer::sum));
				context.assertValueEqual(targets.size(), 3, "enemies with an attacker");
			})
			.thenSucceed();
	}

	@GameTest(environment = "civilizations:guards", setupTicks = 0, maxTicks = 400)
	public void enemySoldierRaisesTheAlarmAndTheSearchEndsIt(GameTestHelper context) {
		AtomicReference<Scenes> scene = new AtomicReference<>();
		AtomicReference<SoldierBody> enemy = new AtomicReference<>();
		AtomicReference<CitizenEntity> sleeper = new AtomicReference<>();
		scene(context, 5, scene, s -> {
			s.guard(5, 5);
			sleeper.set(s.citizen(Job.GUARD, 14, 14, 3));
			context.assertTrue(sleeper.get().activity() == Activity.SLEEP, "the second shift sleeps");
			enemy.set(enemySoldier(context, enemyKingdom(context, s, FIRST_ID + 105), 8, 5));
		})
			.thenWaitUntil(() -> {
				context.assertTrue(Alarm.active(state(context), scene.get().village.id), "the alarm is active");
				context.assertTrue(sleeper.get().activity() == Activity.WORK, "the second shift is awake");
				context.assertTrue(scene.get().guards.getFirst().getTarget() == enemy.get(), "the guard attacks");
			})
			.thenExecute(() -> enemy.get().discard())
			.thenWaitUntil(() -> {
				context.assertTrue(!Alarm.active(state(context), scene.get().village.id), "the alarm ends");
				context.assertTrue(sleeper.get().activity() == Activity.SLEEP, "the second shift sleeps again");
			})
			.thenSucceed();
	}

	@GameTest(environment = "civilizations:guards", setupTicks = 0, maxTicks = 300)
	public void civiliansRunFromEnemySoldiers(GameTestHelper context) {
		AtomicReference<Scenes> scene = new AtomicReference<>();
		AtomicReference<CitizenEntity> civilian = new AtomicReference<>();
		AtomicReference<SoldierBody> enemy = new AtomicReference<>();
		scene(context, 6, scene, s -> {
			civilian.set(s.citizen(Job.FARMER, 8, 8, 2));
			enemy.set(enemySoldier(context, enemyKingdom(context, s, FIRST_ID + 106), 12, 8));
		})
			.thenWaitUntil(() -> {
				context.assertTrue(civilian.get().distanceTo(enemy.get()) > 8, "the farmer runs away");
				context.assertTrue(civilian.get().getTarget() == null, "the farmer does not attack");
			})
			.thenSucceed();
	}

	@GameTest(environment = "civilizations:guards", setupTicks = 0, maxTicks = 300)
	public void golemFightsEnemySoldiersInItsSettlement(GameTestHelper context) {
		AtomicReference<Scenes> scene = new AtomicReference<>();
		AtomicReference<IronGolem> golem = new AtomicReference<>();
		AtomicReference<SoldierBody> enemy = new AtomicReference<>();
		scene(context, 7, scene, s -> {
			golem.set(context.spawn(EntityTypes.IRON_GOLEM, new BlockPos(5, 1, 8)));
			enemy.set(enemySoldier(context, enemyKingdom(context, s, FIRST_ID + 107), 10, 8));
		})
			.thenWaitUntil(() -> context.assertTrue(golem.get().getTarget() == enemy.get(), "the golem attacks"))
			.thenSucceed();
	}

	@GameTest(environment = "civilizations:guards", setupTicks = 0, maxTicks = 500)
	public void guardsOpenFenceGates(GameTestHelper context) {
		AtomicReference<Scenes> scene = new AtomicReference<>();
		scene(context, 8, scene, s -> {
			s.fill(2, 1, 2, 6, 1, 6, Blocks.OAK_FENCE.defaultBlockState());
			s.fill(3, 1, 3, 5, 1, 5, Blocks.AIR.defaultBlockState());
			s.fill(6, 1, 4, 6, 1, 4, Blocks.OAK_FENCE_GATE.defaultBlockState().setValue(FenceGateBlock.FACING, Direction.EAST));
			s.guard(4, 4);
		})
			.thenWaitUntil(() -> {
				Vec3 at = context.relativeVec(scene.get().guards.getFirst().position());
				context.assertTrue(at.x > 7 || at.x < 2 || at.z > 7 || at.z < 2, "the guard is out: " + at + " "
					+ scene.get().guards.getFirst().driver().action() + " "
					+ scene.get().guards.getFirst().driver().lastFailure());
				context.assertTrue(!context.getBlockState(new BlockPos(6, 1, 4)).getValue(FenceGateBlock.OPEN),
					"the gate is closed again");
			})
			.thenSucceed();
	}

	@GameTest(environment = "civilizations:guards", setupTicks = 0, maxTicks = 200)
	public void enemyNeverGetsTheRightOfWay(GameTestHelper context) {
		AtomicReference<Scenes> scene = new AtomicReference<>();
		AtomicReference<CitizenEntity> enemy = new AtomicReference<>();
		AtomicReference<CitizenEntity> own = new AtomicReference<>();
		Scenes.ready(context)
			.thenExecute(() -> {
				scene.set(Scenes.bridge(context, FIRST_ID + 9));
				own.set(scene.get().citizen(Job.FARMER, 8, 6, 2));
				enemy.set(scene.get().citizen(Job.SOLDIER, 8, 14, 3));
				enemyKingdom(context, scene.get(), FIRST_ID + 109);
				enemy.get().bind(FIRST_ID + 109, 3);
				for (CitizenEntity body : List.of(own.get(), enemy.get())) {
					body.setNoAi(true);
				}
				walk(context, enemy.get(), 6);
				DoorwayTraffic.update(enemy.get());
				walk(context, own.get(), 14);
				DoorwayTraffic.update(own.get());
				context.assertTrue(DoorwayTraffic.upcoming(own.get()).isPresent(), "the bridge is a narrow place");
				context.assertTrue(DoorwayTraffic.mustYield(own.get()).isEmpty(), "nobody makes way for an enemy");
			})
			.thenSucceed();
	}

	private static void walk(GameTestHelper context, CitizenEntity body, int z) {
		body.setOnGround(true);
		BlockPos to = context.absolutePos(new BlockPos(8, 1, z));
		body.getNavigation().moveTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5, 0.6);
	}
}
