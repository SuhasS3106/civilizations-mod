package io.github.suhass3106.civilizations.military;

import io.github.suhass3106.civilizations.citizen.CivEntities;
import io.github.suhass3106.civilizations.military.body.SoldierBody;
import io.github.suhass3106.civilizations.sim.military.PlaytestSwitch;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.TestCleanup;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public final class PlayerCombatGameTest {
	private static final int SHIELD_READY_TICKS = 10;
	private static final double STRONG = 20;

	private static SoldierBody body(GameTestHelper context, double x, float yaw) {
		SoldierBody body = CivEntities.SOLDIER.create(context.getLevel(), EntitySpawnReason.COMMAND);
		body.setNoGravity(true);
		body.setPos(context.absoluteVec(new Vec3(x, 2, 4)));
		body.setYRot(yaw);
		body.setYHeadRot(yaw);
		context.getLevel().addFreshEntity(body);
		TestCleanup.onFinish(context, body::discard);
		return body;
	}

	@GameTest(maxTicks = 100)
	public void counterUsesAxesAgainstAShield(GameTestHelper context) {
		SoldierBody target = body(context, 2, -90);
		SoldierBody attacker = body(context, 4, 90);
		ItemStack sword = new ItemStack(Items.IRON_SWORD);
		attacker.setItemSlot(EquipmentSlot.MAINHAND, sword);
		target.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
		target.startUsingItem(InteractionHand.OFF_HAND);
		context.runAfterDelay(SHIELD_READY_TICKS, () -> {
			context.assertTrue(target.isBlocking(), "the shield is up");
			attacker.doHurtTarget(context.getLevel(), target);
			context.assertTrue(target.isUsingItem(), "a sword does not stop the shield");
			target.invulnerableTime = 0;
			HeroCounters.hit(context.getLevel(), attacker, target);
			context.assertFalse(target.isUsingItem(), "the axe stops the shield");
			context.assertTrue(attacker.getMainHandItem() == sword, "the soldier holds the sword again");
			context.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void counterSlowsOnlyAStrongPlayer(GameTestHelper context) {
		SoldierBody weak = body(context, 2, -90);
		SoldierBody strong = body(context, 6, 90);
		strong.getAttribute(Attributes.ARMOR).setBaseValue(STRONG);
		SoldierBody attacker = body(context, 4, 90);
		HeroCounters.hit(context.getLevel(), attacker, weak);
		HeroCounters.hit(context.getLevel(), attacker, strong);
		context.assertFalse(weak.hasEffect(MobEffects.SLOWNESS), "the weak target is not slow");
		context.assertTrue(strong.hasEffect(MobEffects.SLOWNESS), "the strong target is slow");
		context.succeed();
	}

	@GameTest(maxTicks = 100)
	public void onlyTheCounterModeChangesTheHits(GameTestHelper context) {
		var state = CivServer.get(context.getLevel().getServer()).state();
		String before = PlaytestSwitch.PLAYER_COMBAT.value(state);
		var player = context.makeMockServerPlayerInLevel();
		SoldierBody soldier = body(context, 4, 90);
		PlaytestSwitch.PLAYER_COMBAT.set(state, "hero");
		boolean hero = HeroCounters.against(player);
		PlaytestSwitch.PLAYER_COMBAT.set(state, HeroCounters.COUNTER);
		boolean counter = HeroCounters.against(player);
		boolean againstASoldier = HeroCounters.against(soldier);
		PlaytestSwitch.PLAYER_COMBAT.set(state, before);
		context.assertFalse(hero, "the hero mode has only normal hits");
		context.assertTrue(counter, "a running fight changes at once");
		context.assertFalse(againstASoldier, "soldiers fight soldiers as before");
		context.succeed();
	}
}
