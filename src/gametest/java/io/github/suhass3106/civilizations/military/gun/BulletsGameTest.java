package io.github.suhass3106.civilizations.military.gun;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.citizen.CivEntities;
import io.github.suhass3106.civilizations.economy.CivItems;
import io.github.suhass3106.civilizations.military.body.SoldierBody;
import io.github.suhass3106.civilizations.sim.military.gun.GunStats;
import io.github.suhass3106.civilizations.world.TestCleanup;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class BulletsGameTest {
	private static final int SETTLE_TICKS = 5;
	private static final double HEIGHT = 2;
	private static final double ROW = 4.5;
	private static final int FAR_AWAY = 1_000_000;

	private static GunStats exact(GunStats gun) {
		return new GunStats(gun.id(), gun.damage(), gun.pellets(), gun.shots(), gun.reloadTicks(),
			gun.fireIntervalTicks(), gun.goodRange(), gun.speed(), 0, 0, 0, gun.recoil(), gun.push(),
			gun.ammunition(), gun.slots(), gun.handling());
	}

	private static GunStats exactMusket() {
		return exact(CivilizationsMod.MILITARY.gun("civilizations:musket").orElseThrow());
	}

	private static SoldierBody body(GameTestHelper context, double x, double y) {
		SoldierBody body = CivEntities.SOLDIER.create(context.getLevel(), EntitySpawnReason.COMMAND);
		body.setNoGravity(true);
		body.setPos(context.absoluteVec(new Vec3(x, y, ROW)));
		context.getLevel().addFreshEntity(body);
		TestCleanup.onFinish(context, body::discard);
		return body;
	}

	private static float lost(LivingEntity body) {
		return body.getMaxHealth() - body.getHealth();
	}

	private static void aimAt(SoldierBody shooter, SoldierBody target) {
		shooter.lookAt(EntityAnchorArgument.Anchor.EYES, target.getEyePosition());
	}

	private static void run(Bullets bullets, int ticks) {
		for (int i = 0; i < ticks; i++) {
			bullets.tick();
		}
	}

	@GameTest(maxTicks = 40, skyAccess = true)
	public void bulletHitsATargetAtThirtyBlocks(GameTestHelper context) {
		SoldierBody shooter = body(context, 4.5, HEIGHT);
		SoldierBody target = body(context, 4.5, HEIGHT + 30);
		context.runAfterDelay(SETTLE_TICKS, () -> {
			Bullets bullets = new Bullets(context.getLevel());
			aimAt(shooter, target);
			bullets.fire(shooter, exactMusket(), true);
			run(bullets, 10);
			context.assertTrue(Math.abs(lost(target) - 14) < 0.01, "lost " + lost(target));
			context.assertTrue(bullets.inFlight() == 0, "the bullet ends in the target");
			context.succeed();
		});
	}

	@GameTest(maxTicks = 40, skyAccess = true)
	public void bulletTakesTime(GameTestHelper context) {
		SoldierBody shooter = body(context, 4.5, HEIGHT);
		SoldierBody target = body(context, 4.5, HEIGHT + 30);
		context.runAfterDelay(SETTLE_TICKS, () -> {
			Bullets bullets = new Bullets(context.getLevel());
			aimAt(shooter, target);
			bullets.fire(shooter, exactMusket(), true);
			run(bullets, 1);
			context.assertTrue(lost(target) == 0, "no damage in the tick of the shot");
			context.assertTrue(bullets.inFlight() == 1, "the bullet flies");
			context.succeed();
		});
	}

	@GameTest(maxTicks = 40)
	public void bulletHitsAFriendInTheWay(GameTestHelper context) {
		SoldierBody shooter = body(context, 1, HEIGHT);
		SoldierBody friend = body(context, 4, HEIGHT);
		SoldierBody target = body(context, 7, HEIGHT);
		context.runAfterDelay(SETTLE_TICKS, () -> {
			Bullets bullets = new Bullets(context.getLevel());
			aimAt(shooter, target);
			bullets.fire(shooter, exactMusket(), true);
			run(bullets, 5);
			context.assertTrue(lost(friend) > 0, "the friend is hit");
			context.assertTrue(lost(target) == 0, "the bullet does not go through the friend");
			context.succeed();
		});
	}

	@GameTest(maxTicks = 40)
	public void armourDecreasesTheDamage(GameTestHelper context) {
		SoldierBody shooter = body(context, 1, HEIGHT);
		SoldierBody target = body(context, 5, HEIGHT);
		target.getAttribute(Attributes.ARMOR).setBaseValue(20);
		context.runAfterDelay(SETTLE_TICKS, () -> {
			Bullets bullets = new Bullets(context.getLevel());
			aimAt(shooter, target);
			bullets.fire(shooter, exactMusket(), true);
			run(bullets, 5);
			context.assertTrue(Math.abs(lost(target) - 6.7) <= 0.1, "lost " + lost(target));
			context.succeed();
		});
	}

	@GameTest(maxTicks = 60)
	public void shieldStopsTheBullet(GameTestHelper context) {
		SoldierBody shooter = body(context, 1, HEIGHT);
		SoldierBody target = body(context, 5, HEIGHT);
		target.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
		context.runAfterDelay(SETTLE_TICKS, () -> {
			target.face(shooter.position());
			target.raiseShield(true);
		});
		context.runAfterDelay(SETTLE_TICKS + 15, () -> {
			Bullets bullets = new Bullets(context.getLevel());
			context.assertTrue(target.isBlocking(), "the shield is up");
			aimAt(shooter, target);
			bullets.fire(shooter, exactMusket(), true);
			run(bullets, 5);
			context.assertTrue(bullets.inFlight() == 0, "the bullet hits");
			context.assertTrue(lost(target) == 0, "lost " + lost(target));
			context.succeed();
		});
	}

	@GameTest(maxTicks = 40)
	public void twoBulletsInOneTickBothCount(GameTestHelper context) {
		SoldierBody shooter = body(context, 1, HEIGHT);
		SoldierBody target = body(context, 5, HEIGHT);
		target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
		target.setHealth(100);
		context.runAfterDelay(SETTLE_TICKS, () -> {
			Bullets bullets = new Bullets(context.getLevel());
			aimAt(shooter, target);
			bullets.fire(shooter, exactMusket(), true);
			bullets.fire(shooter, exactMusket(), true);
			run(bullets, 1);
			context.assertTrue(Math.abs(lost(target) - 28) < 0.01, "lost " + lost(target));
			context.succeed();
		});
	}

	@GameTest(maxTicks = 40)
	public void glassBreaksAndStoneStops(GameTestHelper context) {
		BlockPos pane = new BlockPos(2, 3, 4);
		BlockPos glass = new BlockPos(3, 3, 4);
		BlockPos stone = new BlockPos(5, 3, 4);
		context.setBlock(pane, Blocks.GLASS_PANE);
		context.setBlock(glass, Blocks.GLASS);
		context.setBlock(stone, Blocks.STONE);
		SoldierBody shooter = body(context, 1, HEIGHT);
		SoldierBody target = body(context, 7, HEIGHT);
		context.runAfterDelay(SETTLE_TICKS, () -> {
			Bullets bullets = new Bullets(context.getLevel());
			aimAt(shooter, target);
			bullets.fire(shooter, exactMusket(), true);
			run(bullets, 5);
			context.assertBlockPresent(Blocks.AIR, pane);
			context.assertBlockPresent(Blocks.AIR, glass);
			context.assertBlockPresent(Blocks.STONE, stone);
			context.assertTrue(lost(target) == 0 && bullets.inFlight() == 0, "the stone stops the bullet");
			context.succeed();
		});
	}

	@GameTest(maxTicks = 40)
	public void bulletEndsAtAnUnloadedChunk(GameTestHelper context) {
		SoldierBody shooter = body(context, 4.5, HEIGHT);
		Bullets bullets = new Bullets(context.getLevel());
		Vec3 home = shooter.position();
		shooter.setPos(FAR_AWAY, home.y, FAR_AWAY);
		bullets.fire(shooter, exactMusket(), true);
		shooter.setPos(home);
		bullets.tick();
		context.assertTrue(bullets.inFlight() == 0, "the bullet disappears");
		context.assertTrue(!context.getLevel().hasChunk(FAR_AWAY >> 4, FAR_AWAY >> 4), "no chunk loads");
		context.succeed();
	}

	@GameTest(maxTicks = 40)
	public void onlyTwentyRaysInOneTick(GameTestHelper context) {
		SoldierBody shooter = body(context, 1, HEIGHT);
		SoldierBody target = body(context, 5, HEIGHT);
		target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
		target.setHealth(1000);
		context.runAfterDelay(SETTLE_TICKS, () -> {
			Bullets bullets = new Bullets(context.getLevel());
			aimAt(shooter, target);
			for (int i = 0; i < Bullets.RAYS_PER_TICK + 5; i++) {
				bullets.fire(shooter, exactMusket(), true);
			}
			run(bullets, 1);
			context.assertTrue(bullets.inFlight() == 5, "bullets that wait: " + bullets.inFlight());
			context.succeed();
		});
	}

	@GameTest(maxTicks = 40)
	public void weaponCommandChangesTheGun(GameTestHelper context) {
		SoldierBody shooter = body(context, 1, HEIGHT);
		SoldierBody beforeTarget = body(context, 4, HEIGHT);
		SoldierBody afterTarget = body(context, 4, HEIGHT + 2);
		CommandSourceStack source = context.getLevel().getServer().createCommandSourceStack()
			.withPermission(LevelBasedPermissionSet.GAMEMASTER);
		context.runAfterDelay(SETTLE_TICKS, () -> {
			try {
				Bullets bullets = new Bullets(context.getLevel());
				GunStats before = exact(GunItem.stats(new ItemStack(CivItems.SUBMACHINE_GUN)).orElseThrow());
				aimAt(shooter, beforeTarget);
				bullets.fire(shooter, before, true);
				run(bullets, 5);
				float beforeLoss = lost(beforeTarget);
				context.getLevel().getServer().getCommands().getDispatcher()
					.execute("civ war weapon submachine_gun damage 1", source);
				GunStats after = exact(GunItem.stats(new ItemStack(CivItems.SUBMACHINE_GUN)).orElseThrow());
				aimAt(shooter, afterTarget);
				bullets.fire(shooter, after, true);
				run(bullets, 5);
				float afterLoss = lost(afterTarget);
				context.assertTrue(beforeLoss > 1.5f, "default damage was " + beforeLoss);
				context.assertTrue(Math.abs(afterLoss - 1.0f) < 0.05f, "changed damage was " + afterLoss);
				context.assertTrue(afterLoss < beforeLoss, "damage dropped from " + beforeLoss + " to " + afterLoss);
				context.succeed();
			} catch (CommandSyntaxException e) {
				throw new RuntimeException(e);
			} finally {
				try {
					context.getLevel().getServer().getCommands().getDispatcher()
						.execute("civ war weapon submachine_gun reset", source);
				} catch (CommandSyntaxException ignored) {
				}
			}
		});
	}
}
