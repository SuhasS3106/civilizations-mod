package io.github.suhass3106.civilizations.military;

import io.github.suhass3106.civilizations.citizen.CivEntities;
import io.github.suhass3106.civilizations.military.battle.Handover;
import io.github.suhass3106.civilizations.military.body.Equipment;
import io.github.suhass3106.civilizations.military.body.SoldierArrow;
import io.github.suhass3106.civilizations.military.body.SoldierBodies;
import io.github.suhass3106.civilizations.military.body.SoldierBody;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.kingdom.Relations;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.CombatValues;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.TestCleanup;
import io.github.suhass3106.civilizations.world.Vectors;
import java.util.Optional;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;

public final class SoldierBodiesGameTest {
	private static final String ENVIRONMENT = "civilizations:battles";
	private static final int FIRST_ID = 8801;

	private static void scene(GameTestHelper context, int number, Consumer<BattleField> test) {
		Scenes.ready(context)
			.thenExecute(() -> test.accept(new BattleField(context, FIRST_ID + 2 * number)))
			.thenSucceed();
	}

	private static DamageSource generic(BattleField field) {
		return field.level().damageSources().generic();
	}

	private static DamageSource arrow(BattleField field, SoldierBody attacker) {
		SoldierArrow arrow = new SoldierArrow(field.level(), attacker, new ItemStack(Items.ARROW), ItemStack.EMPTY);
		return field.level().damageSources().arrow(arrow, attacker);
	}

	@GameTest(environment = ENVIRONMENT)
	public void bodyStartsWithTheRecordedHealth(GameTestHelper context) {
		scene(context, 0, field -> {
			Soldier soldier = BattleField.soldier(field.own(BattleField.SWORDSMAN, 1, 4, 4), 0);
			soldier.healthPart = 0.35;
			Soldier before = soldier.copy();
			field.updateBodies();
			context.assertValueEqual(field.body(soldier).getHealth(), 7.0F, "health");
			context.assertValueEqual(soldier, before, "record");
		});
	}

	@GameTest(environment = ENVIRONMENT)
	public void soldierOfATestHasALabelAndDoesNotStartOnATree(GameTestHelper context) {
		scene(context, 40, field -> {
			Army army = field.own(BattleField.SWORDSMAN, 1, 4, 4);
			Soldier soldier = BattleField.soldier(army, 0);
			BlockPos trunk = LevelGround.block(soldier.position);
			field.level().setBlockAndUpdate(trunk, Blocks.OAK_LOG.defaultBlockState());
			soldier.position = soldier.position.add(new Vec3d(0, 1, 0));
			field.state().military.armiesOfTheLastTest.add(army.id);
			field.updateBodies();
			field.state().military.armiesOfTheLastTest.clear();
			SoldierBody body = field.body(soldier);
			context.assertFalse(body.blockPosition().below().equals(trunk), "the soldier stands on the trunk");
			context.assertTrue(body.isCustomNameVisible(), "the label is visible");
		});
	}

	@GameTest(environment = ENVIRONMENT)
	public void hitIsInTheRecordInTheSameTick(GameTestHelper context) {
		scene(context, 1, field -> {
			Soldier soldier = BattleField.soldier(field.own(BattleField.ARCHER, 1, 4, 4), 0);
			field.updateBodies();
			SoldierBody body = field.body(soldier);
			body.hurtServer(field.level(), generic(field), 4);
			context.assertTrue(soldier.healthPart < 1, "the record lost health");
			context.assertValueEqual(soldier.healthPart, (double) (body.getHealth() / body.getMaxHealth()), "health part");
			context.assertTrue(soldier.protectionTicks > 0, "the record has the protection time");
		});
	}

	@GameTest(environment = ENVIRONMENT)
	public void deathIsInTheRecordInTheSameTick(GameTestHelper context) {
		scene(context, 2, field -> {
			Army own = field.own(BattleField.SWORDSMAN, 2, 2, 4);
			Battle battle = field.battle(own, field.foe(BattleField.SWORDSMAN, 2, 2, 14));
			Handover.toNear(field.level().getServer(), battle);
			Soldier soldier = BattleField.soldier(own, 0);
			field.body(soldier).hurtServer(field.level(), generic(field), 1000);
			context.assertValueEqual(soldier.state, SoldierState.DEAD, "state");
			context.assertTrue(battle.dead.contains(soldier.id), "the battle knows the dead soldier");
			context.assertTrue(Armies.citizen(field.state(), soldier.id).orElseThrow().dead, "the citizen is dead");
		});
	}

	@GameTest(environment = ENVIRONMENT)
	public void discardIsNotADeath(GameTestHelper context) {
		scene(context, 3, field -> {
			Soldier soldier = BattleField.soldier(field.own(BattleField.SWORDSMAN, 1, 4, 4), 0);
			field.updateBodies();
			field.body(soldier).discard();
			field.updateBodies();
			context.assertValueEqual(soldier.state, SoldierState.READY, "state");
			context.assertFalse(field.body(soldier).isRemoved(), "the soldier has a new body");
		});
	}

	@GameTest(environment = ENVIRONMENT)
	public void killCommandAndVoidAreDeaths(GameTestHelper context) {
		scene(context, 4, field -> {
			Army army = field.own(BattleField.SWORDSMAN, 2, 4, 4);
			field.updateBodies();
			Soldier killed = BattleField.soldier(army, 0);
			Soldier fallen = BattleField.soldier(army, 1);
			field.body(killed).kill(field.level());
			field.body(fallen).hurtServer(field.level(), field.level().damageSources().fellOutOfWorld(), 1000);
			context.assertValueEqual(killed.state, SoldierState.DEAD, "state after the kill command");
			context.assertValueEqual(fallen.state, SoldierState.DEAD, "state after the void");
		});
	}

	@GameTest(environment = ENVIRONMENT)
	public void arrowOnAFriendCostsTwoMorale(GameTestHelper context) {
		scene(context, 5, field -> {
			Army army = field.own(BattleField.ARCHER, 2, 4, 4);
			field.updateBodies();
			SoldierBody attacker = field.body(BattleField.soldier(army, 0));
			field.body(BattleField.soldier(army, 1)).hurtServer(field.level(), arrow(field, attacker), 3);
			context.assertValueEqual(army.squads.getFirst().morale, 98.0, "morale");
		});
	}

	@GameTest(environment = ENVIRONMENT)
	public void hitOnAnAllyLowersTheRelationByOneAndADeathByFive(GameTestHelper context) {
		scene(context, 6, field -> {
			field.kingdom.relations.put(field.enemy.id, 80);
			field.enemy.relations.put(field.kingdom.id, 80);
			Army own = field.own(BattleField.ARCHER, 1, 4, 4);
			Army ally = field.foe(BattleField.ARCHER, 1, 4, 8);
			field.updateBodies();
			SoldierBody attacker = field.body(BattleField.soldier(own, 0));
			SoldierBody victim = field.body(BattleField.soldier(ally, 0));
			victim.hurtServer(field.level(), arrow(field, attacker), 3);
			context.assertValueEqual(Relations.eventsTotal(field.enemy, field.kingdom.id), -1, "after the hit");
			victim.hurtServer(field.level(), arrow(field, attacker), 1000);
			context.assertValueEqual(Relations.eventsTotal(field.enemy, field.kingdom.id), -6, "after the death");
			context.assertTrue(field.state().military.wars.stream().noneMatch(w -> w.attackers.contains(field.enemy.id)
				|| w.defenders.contains(field.enemy.id)), "no war");
		});
	}

	@GameTest(environment = ENVIRONMENT)
	public void aDeadSoldierGetsNoBody(GameTestHelper context) {
		scene(context, 7, field -> {
			Soldier soldier = BattleField.soldier(field.own(BattleField.SWORDSMAN, 1, 4, 4), 0);
			field.updateBodies();
			field.body(soldier).hurtServer(field.level(), generic(field), 1000);
			field.updateBodies();
			context.assertFalse(field.hasBody(soldier), "no body");
		});
	}

	@GameTest(environment = ENVIRONMENT)
	public void protectionTimeAndAttackTimeComeFromTheRecord(GameTestHelper context) {
		BattleField[] field = new BattleField[1];
		Soldier[] soldier = new Soldier[1];
		Scenes.ready(context)
			.thenExecute(() -> {
				field[0] = new BattleField(context, FIRST_ID + 16);
				soldier[0] = BattleField.soldier(field[0].own(BattleField.SWORDSMAN, 1, 4, 4), 0);
				soldier[0].protectionTicks = 15;
				soldier[0].lastDamage = 4;
				soldier[0].attackCooldown = 17;
				field[0].updateBodies();
				SoldierBody body = field[0].body(soldier[0]);
				context.assertValueEqual(body.invulnerableTime, 15, "protection time");
				body.hurtServer(field[0].level(), generic(field[0]), 4);
				context.assertValueEqual(soldier[0].healthPart, 1.0, "the last hit still protects");
			})
			.thenExecuteAfter(5, () -> context.assertTrue(
				soldier[0].attackCooldown > 0 && soldier[0].attackCooldown < 17, "attack time " + soldier[0].attackCooldown))
			.thenSucceed();
	}

	private static ItemStack enchanted(BattleField field, ItemStack item, ResourceKey<Enchantment> key, int level) {
		item.enchant(field.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key), level);
		return item;
	}

	@GameTest(environment = ENVIRONMENT)
	public void combatValuesIncludeEnchantments(GameTestHelper context) {
		scene(context, 9, field -> {
			Soldier soldier = BattleField.soldier(field.own(BattleField.SWORDSMAN, 1, 4, 4), 0);
			field.updateBodies();
			SoldierBody body = field.body(soldier);
			CombatValues plain = Equipment.values(body);
			context.assertValueEqual(plain.attackDamage(), 6.0, "damage from the weapon file");
			context.assertValueEqual(plain.extraDamage(), 0.0, "additional damage without enchantment");
			body.setItemSlot(EquipmentSlot.MAINHAND,
				enchanted(field, new ItemStack(Items.IRON_SWORD), Enchantments.SHARPNESS, 3));
			body.setItemSlot(EquipmentSlot.CHEST,
				enchanted(field, new ItemStack(Items.IRON_CHESTPLATE), Enchantments.PROTECTION, 4));
			CombatValues better = Equipment.values(body);
			context.assertValueEqual(better.extraDamage(), 2.0, "additional damage of sharpness 3");
			context.assertValueEqual(better.protection(), 4.0, "protection 4");
		});
	}

	@GameTest(environment = ENVIRONMENT)
	public void reloadedChunkMakesNoSecondBody(GameTestHelper context) {
		scene(context, 10, field -> {
			Soldier soldier = BattleField.soldier(field.own(BattleField.SWORDSMAN, 1, 4, 4), 0);
			field.updateBodies();
			SoldierBody old = field.body(soldier);
			context.assertFalse(old.shouldBeSaved(), "the chunk does not save the body");
			old.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
			field.updateBodies();
			field.updateBodies();
			long bodies = field.level().getEntitiesOfClass(SoldierBody.class, field.body(soldier).getBoundingBox().inflate(8),
				body -> body.soldierId().equals(Optional.of(soldier.id))).size();
			context.assertValueEqual(bodies, 1L, "bodies of the soldier");
		});
	}

	@GameTest(environment = ENVIRONMENT)
	public void guardGetsALightBodyInABattle(GameTestHelper context) {
		scene(context, 11, field -> {
			Army guards = field.own(BattleField.SWORDSMAN, 2, 2, 4);
			guards.garrison = true;
			Soldier guard = BattleField.soldier(guards, 0);
			field.updateBodies();
			context.assertFalse(field.hasBody(guard), "a guard at home is a citizen");
			Battle battle = field.battle(guards, field.foe(BattleField.SWORDSMAN, 2, 2, 14));
			Handover.toNear(field.level().getServer(), battle);
			context.assertTrue(field.hasBody(guard), "a guard in a battle has a light body");
			context.assertTrue(SoldierBodies.withoutCitizenBody(field.state()).contains(guard.id), "no citizen body");
		});
	}

	@GameTest(environment = ENVIRONMENT, maxTicks = 300)
	public void aRaisedShieldDoesNotStopAnAttack(GameTestHelper context) {
		SoldierBody[] enemy = new SoldierBody[1];
		SoldierBody[] attacker = new SoldierBody[1];
		Scenes.ready(context)
			.thenExecute(() -> {
				BattleField field = new BattleField(context, FIRST_ID + 26);
				field.war();
				Soldier soldier = BattleField.soldier(field.own(BattleField.SWORDSMAN, 1, 4, 4), 0);
				field.updateBodies();
				attacker[0] = field.body(soldier);
				enemy[0] = new SoldierBody(CivEntities.SOLDIER, field.level());
				enemy[0].serve(field.enemy.id);
				enemy[0].setPos(Vectors.of(field.place(4, 12)));
				enemy[0].setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
				enemy[0].setTarget(attacker[0]);
				field.level().addFreshEntity(enemy[0]);
				TestCleanup.onFinish(context, enemy[0]::discard);
				enemy[0].raiseShield(true);
			})
			.thenWaitUntil(() -> {
				context.assertTrue(enemy[0].isUsingItem(), "the enemy keeps its shield up");
				context.assertTrue(attacker[0].distanceTo(enemy[0]) < 3, "the soldier comes to its enemy");
			})
			.thenSucceed();
	}

	@GameTest(environment = ENVIRONMENT)
	public void enemyKillInAWarCostsNoReputation(GameTestHelper context) {
		scene(context, 12, field -> {
			ServerPlayer player = context.makeMockServerPlayerInLevel();
			PlayerRef ref = new PlayerRef(player.getUUID());
			field.kingdom.rulers.add(ref);
			Army army = field.foe(BattleField.SWORDSMAN, 2, 4, 4);
			field.updateBodies();
			DamageSource hit = field.level().damageSources().playerAttack(player);
			field.body(BattleField.soldier(army, 0)).hurtServer(field.level(), hit, 1000);
			int inPeace = field.enemy.reputation.getOrDefault(ref, 0);
			context.assertTrue(inPeace < 0, "a kill in peace costs reputation");
			field.war();
			field.body(BattleField.soldier(army, 1)).hurtServer(field.level(), hit, 1000);
			context.assertValueEqual(field.enemy.reputation.getOrDefault(ref, 0), inPeace, "reputation after a kill in a war");
		});
	}
}
