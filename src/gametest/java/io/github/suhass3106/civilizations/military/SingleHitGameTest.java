package io.github.suhass3106.civilizations.military;

import io.github.suhass3106.civilizations.citizen.CivEntities;
import io.github.suhass3106.civilizations.military.body.SoldierBody;
import io.github.suhass3106.civilizations.sim.military.CombatValues;
import io.github.suhass3106.civilizations.sim.military.battle.Hit;
import io.github.suhass3106.civilizations.sim.military.battle.HitResult;
import io.github.suhass3106.civilizations.sim.military.battle.HitRules;
import io.github.suhass3106.civilizations.world.TestCleanup;
import java.util.Random;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;

public final class SingleHitGameTest {
	private static final int COMBINATIONS = 200;
	private static final double PERMITTED = 0.01;
	private static final double HEALTH = 1000;
	private static final int SHIELD_READY_TICKS = 10;
	private static final int[] PROTECTION_LEFT = {0, 10, 11, 20};

	private static SoldierBody body(GameTestHelper context, Vec3 at) {
		SoldierBody body = CivEntities.SOLDIER.create(context.getLevel(), EntitySpawnReason.COMMAND);
		body.setNoGravity(true);
		body.setPos(context.absoluteVec(at));
		body.setYHeadRot(-90);
		body.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH);
		body.setHealth((float) HEALTH);
		context.getLevel().addFreshEntity(body);
		TestCleanup.onFinish(context, body::discard);
		return body;
	}

	private static ItemStack protection(ServerLevel level, int enchantmentLevel) {
		ItemStack helmet = new ItemStack(Items.CARVED_PUMPKIN);
		Holder<Enchantment> enchantment = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
			.getOrThrow(Enchantments.PROTECTION);
		if (enchantmentLevel > 0) {
			helmet.enchant(enchantment, enchantmentLevel);
		}
		return helmet;
	}

	@GameTest(maxTicks = 100)
	public void twoHundredCombinationsAgree(GameTestHelper context) {
		SoldierBody target = body(context, new Vec3(2, 2, 4));
		SoldierBody front = body(context, new Vec3(4, 2, 4));
		SoldierBody back = body(context, new Vec3(0, 2, 4));
		target.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
		target.startUsingItem(InteractionHand.OFF_HAND);
		context.runAfterDelay(SHIELD_READY_TICKS, () -> {
			compare(context, target, front, back);
			context.succeed();
		});
	}

	private static void compare(GameTestHelper context, SoldierBody target, SoldierBody front, SoldierBody back) {
		ServerLevel level = context.getLevel();
		context.assertTrue(target.isBlocking(), "the shield is up");
		Random random = new Random(1);
		int blocked = 0;
		for (int i = 0; i < COMBINATIONS; i++) {
			double armour = random.nextInt(21);
			double toughness = random.nextInt(13);
			int protection = random.nextInt(5);
			boolean fromTheFront = random.nextBoolean();
			target.getAttribute(Attributes.ARMOR).setBaseValue(armour);
			target.getAttribute(Attributes.ARMOR_TOUGHNESS).setBaseValue(toughness);
			target.setItemSlot(EquipmentSlot.HEAD, protection(level, protection));
			CombatValues values = new CombatValues(HEALTH, 1, 20, 2, "", armour, toughness, 0, protection, 0, true);
			double lastDamage = 0;
			target.invulnerableTime = 0;
			for (int hit = 0; hit < 2; hit++) {
				int left = hit == 0 ? 0 : PROTECTION_LEFT[random.nextInt(PROTECTION_LEFT.length)];
				double damage = 1 + random.nextInt(40) / 2.0;
				target.invulnerableTime = left;
				target.setHealth((float) HEALTH);
				target.hurtServer(level, level.damageSources().mobAttack(fromTheFront ? front : back), (float) damage);
				HitResult expected = HitRules.apply(new Hit(damage, fromTheFront, 0), values, lastDamage, left, true);
				double lost = HEALTH - target.getHealth();
				context.assertTrue(Math.abs(lost - expected.healthLost()) <= PERMITTED, "combination " + i + " hit " + hit
					+ ": Minecraft " + lost + ", prediction " + expected + ", damage " + damage + ", " + values);
				context.assertValueEqual(target.invulnerableTime, expected.protectionTicks(), "protection time " + i);
				lastDamage = expected.lastDamage();
				blocked += expected.blocked() ? 1 : 0;
			}
		}
		context.assertTrue(blocked > COMBINATIONS / 2, "the shield blocked " + blocked);
	}
}
