package io.github.suhass3106.civilizations.military;

import io.github.suhass3106.civilizations.citizen.CivEntities;
import io.github.suhass3106.civilizations.military.body.SoldierArrow;
import io.github.suhass3106.civilizations.military.body.SoldierBody;
import io.github.suhass3106.civilizations.world.TestCleanup;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class SoldierBodyGameTest {
	private static final int SETTLE_TICKS = 5;
	private static final double WALK_SPEED = 0.2;

	private static void floor(GameTestHelper context) {
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				context.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
			}
		}
	}

	private static Vec3 place(GameTestHelper context, double x, double y, double z) {
		return context.absoluteVec(new Vec3(x, y, z));
	}

	private static <T extends Mob> T add(GameTestHelper context, T mob, Vec3 at) {
		mob.setPos(at);
		context.getLevel().addFreshEntity(mob);
		TestCleanup.onFinish(context, mob::discard);
		return mob;
	}

	private static SoldierBody soldier(GameTestHelper context, double x, double y, double z) {
		return add(context, CivEntities.SOLDIER.create(context.getLevel(), EntitySpawnReason.COMMAND),
			place(context, x, y, z));
	}

	private static SoldierBody soldier(GameTestHelper context, double x, double z) {
		return soldier(context, x, 1, z);
	}

	private static SoldierBody armoured(GameTestHelper context, double x, double z) {
		SoldierBody body = soldier(context, x, z);
		wear(body, EquipmentSlot.CHEST, Items.IRON_CHESTPLATE);
		wear(body, EquipmentSlot.LEGS, Items.IRON_LEGGINGS);
		return body;
	}

	private static void wear(Mob mob, EquipmentSlot slot, Item item) {
		mob.setItemSlot(slot, new ItemStack(item));
	}

	private static float lost(LivingEntity body) {
		return body.getMaxHealth() - body.getHealth();
	}

	private static List<SoldierArrow> arrows(GameTestHelper context, SoldierBody archer) {
		return context.getLevel().getEntitiesOfClass(SoldierArrow.class, archer.getBoundingBox().inflate(12),
			arrow -> arrow.getOwner() == archer);
	}

	@GameTest(maxTicks = 100)
	public void hasNoGoals(GameTestHelper context) {
		floor(context);
		SoldierBody body = soldier(context, 4, 4);
		context.runAfterDelay(20, () -> {
			context.assertTrue(body.isAlive(), "the body lives");
			context.assertTrue(body.getGoalSelector().getAvailableGoals().isEmpty(), "no goals");
			context.assertTrue(body.getTarget() == null, "no target");
			context.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void walksToAPlace(GameTestHelper context) {
		floor(context);
		SoldierBody body = soldier(context, 1.5, 4);
		Vec3 goal = place(context, 6.5, 1, 4);
		context.onEachTick(() -> body.walkTo(goal, WALK_SPEED));
		context.runAfterDelay(50, () -> {
			context.assertTrue(body.position().distanceTo(goal) < 0.1,
				"distance to the place is " + body.position().distanceTo(goal));
			context.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void swordHitEqualsAZombieWithTheSameSword(GameTestHelper context) {
		floor(context);
		ServerLevel level = context.getLevel();
		SoldierBody first = armoured(context, 2, 2);
		SoldierBody second = armoured(context, 2, 6);
		SoldierBody attacker = soldier(context, 3, 2);
		Zombie zombie = add(context, EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND),
			place(context, 3, 1, 6));
		zombie.setNoAi(true);
		wear(attacker, EquipmentSlot.MAINHAND, Items.IRON_SWORD);
		wear(zombie, EquipmentSlot.MAINHAND, Items.IRON_SWORD);
		context.runAfterDelay(SETTLE_TICKS, () -> {
			attacker.hit(level, first);
			zombie.doHurtTarget(level, second);
			context.assertTrue(lost(second) > 1, "the zombie does damage");
			context.assertTrue(Math.abs(lost(first) - lost(second)) <= 0.01,
				"soldier " + lost(first) + ", zombie " + lost(second));
			context.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void secondEqualHitInTenTicksDoesNothing(GameTestHelper context) {
		floor(context);
		ServerLevel level = context.getLevel();
		SoldierBody target = soldier(context, 4, 4);
		SoldierBody attacker = soldier(context, 3, 4);
		float[] afterFirst = new float[1];
		context.runAfterDelay(SETTLE_TICKS, () -> {
			attacker.hit(level, target);
			afterFirst[0] = lost(target);
			context.assertTrue(afterFirst[0] > 0, "the first hit does damage");
		});
		context.runAfterDelay(SETTLE_TICKS + 9, () -> {
			attacker.hit(level, target);
			context.assertTrue(lost(target) == afterFirst[0], "the second hit does nothing");
		});
		context.runAfterDelay(SETTLE_TICKS + 20, () -> {
			attacker.hit(level, target);
			context.assertTrue(lost(target) > afterFirst[0], "the third hit does damage");
			context.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void knockbackMovesTheBody(GameTestHelper context) {
		floor(context);
		ServerLevel level = context.getLevel();
		SoldierBody target = soldier(context, 4, 4);
		SoldierBody attacker = soldier(context, 3, 4);
		Vec3 start = target.position();
		context.onEachTick(() -> target.walkTo(start, WALK_SPEED));
		context.runAfterDelay(SETTLE_TICKS, () -> {
			attacker.hit(level, target);
			context.assertTrue(target.inKnockback(), "the target is in knockback");
		});
		context.runAfterDelay(SETTLE_TICKS + 6, () -> context.assertTrue(
			target.position().distanceTo(start) > 0.5, "moved " + target.position().distanceTo(start)));
		context.runAfterDelay(SETTLE_TICKS + 40, () -> {
			context.assertTrue(!target.inKnockback(), "the knockback ends");
			context.assertTrue(target.position().distanceTo(start) < 0.1, "the target walks back");
			context.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void knockbackOffACliffIsANormalFall(GameTestHelper context) {
		floor(context);
		ServerLevel level = context.getLevel();
		for (int x = 1; x <= 3; x++) {
			context.setBlock(new BlockPos(x, 5, 4), Blocks.STONE);
		}
		SoldierBody target = soldier(context, 3.7, 6, 4.5);
		SoldierBody attacker = soldier(context, 2.7, 6, 4.5);
		float[] afterHit = new float[1];
		context.runAfterDelay(SETTLE_TICKS, () -> {
			attacker.hit(level, target);
			afterHit[0] = lost(target);
		});
		context.runAfterDelay(SETTLE_TICKS + 40, () -> {
			context.assertTrue(target.getY() < place(context, 0, 2, 0).y, "the target is on the ground");
			context.assertTrue(lost(target) > afterHit[0], "the fall does damage");
			context.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void bodiesDoNotPushEachOther(GameTestHelper context) {
		floor(context);
		SoldierBody first = soldier(context, 4, 4);
		SoldierBody second = soldier(context, 4.3, 4);
		SoldierBody pushed = soldier(context, 2, 2);
		Mob cow = add(context, EntityTypes.COW.create(context.getLevel(), EntitySpawnReason.COMMAND),
			place(context, 2.3, 1, 2));
		Vec3 pushedStart = pushed.position();
		context.runAfterDelay(20, () -> {
			double distance = first.position().distanceTo(second.position());
			context.assertTrue(Math.abs(distance - 0.3) < 0.01, "distance is " + distance);
			context.assertTrue(cow.isAlive() && pushed.position().distanceTo(pushedStart) > 0.05,
				"a different creature pushes a soldier");
			context.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void arrowHitsAFriend(GameTestHelper context) {
		floor(context);
		SoldierBody archer = soldier(context, 1, 4);
		SoldierBody friend = soldier(context, 4, 4);
		SoldierBody target = soldier(context, 7, 4);
		wear(archer, EquipmentSlot.MAINHAND, Items.BOW);
		context.runAfterDelay(SETTLE_TICKS, () -> archer.shoot(context.getLevel(), target, 0));
		context.runAfterDelay(SETTLE_TICKS + 20, () -> {
			context.assertTrue(lost(friend) > 0, "the arrow hits the friend");
			context.assertTrue(lost(target) == 0, "the arrow does not go through the friend");
			context.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void raisedShieldStopsAnArrowFromTheFront(GameTestHelper context) {
		floor(context);
		SoldierBody archer = soldier(context, 1, 4);
		SoldierBody target = soldier(context, 6, 4);
		wear(archer, EquipmentSlot.MAINHAND, Items.BOW);
		wear(target, EquipmentSlot.OFFHAND, Items.SHIELD);
		context.runAfterDelay(SETTLE_TICKS, () -> {
			target.face(archer.position());
			target.raiseShield(true);
		});
		context.runAfterDelay(SETTLE_TICKS + 10, () -> {
			context.assertTrue(target.isBlocking(), "the shield is up");
			archer.shoot(context.getLevel(), target, 0);
			context.assertTrue(!arrows(context, archer).isEmpty(), "an arrow flies");
		});
		context.runAfterDelay(SETTLE_TICKS + 30, () -> {
			context.assertTrue(lost(target) == 0, "lost " + lost(target));
			target.raiseShield(false);
			context.assertTrue(!target.isBlocking(), "the shield is down");
			archer.shoot(context.getLevel(), target, 0);
		});
		context.runAfterDelay(SETTLE_TICKS + 50, () -> {
			context.assertTrue(lost(target) > 0, "an arrow hurts without the shield");
			context.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void landedArrowDisappears(GameTestHelper context) {
		floor(context);
		SoldierBody archer = soldier(context, 1, 4);
		SoldierBody target = soldier(context, 7, 4);
		wear(archer, EquipmentSlot.MAINHAND, Items.BOW);
		int[] landedFor = new int[1];
		context.runAfterDelay(SETTLE_TICKS, () -> {
			archer.shoot(context.getLevel(), target, 0);
			target.discard();
			arrows(context, archer).forEach(arrow -> {
				arrow.setPos(place(context, 4, 3, 4));
				arrow.setDeltaMovement(0, -0.5, 0);
			});
			context.assertTrue(arrows(context, archer).size() == 1, "one arrow flies");
		});
		context.onEachTick(() -> {
			if (arrows(context, archer).stream().anyMatch(arrow -> arrow.getDeltaMovement().lengthSqr() < 1.0E-6)) {
				landedFor[0]++;
			}
		});
		context.runAfterDelay(SETTLE_TICKS + 45, () -> {
			context.assertTrue(arrows(context, archer).isEmpty(), "the arrow is gone");
			context.assertTrue(Math.abs(landedFor[0] - SoldierArrow.LANDED_TICKS) <= 2,
				"on the ground for " + landedFor[0] + " ticks");
			context.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void isNotSaved(GameTestHelper context) {
		floor(context);
		SoldierBody archer = soldier(context, 1, 4);
		SoldierBody target = soldier(context, 7, 4);
		wear(archer, EquipmentSlot.MAINHAND, Items.BOW);
		archer.shoot(context.getLevel(), target, 0);
		context.assertTrue(!archer.shouldBeSaved(), "the body is not saved");
		context.assertTrue(arrows(context, archer).stream().noneMatch(Entity::shouldBeSaved)
			&& !arrows(context, archer).isEmpty(), "the arrow is not saved");
		context.succeed();
	}

	@GameTest(maxTicks = 100)
	public void bodyDoesNotGoThroughAPortal(GameTestHelper context) {
		floor(context);
		SoldierBody body = soldier(context, 4, 4);
		context.assertTrue(!body.canUsePortal(false) && !body.canUsePortal(true), "no portal for a soldier");
		context.succeed();
	}
}
