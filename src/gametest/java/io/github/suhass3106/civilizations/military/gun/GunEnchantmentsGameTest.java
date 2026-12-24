package io.github.suhass3106.civilizations.military.gun;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.citizen.CivEntities;
import io.github.suhass3106.civilizations.economy.CivItems;
import io.github.suhass3106.civilizations.military.body.SoldierBody;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.military.gun.GunPower;
import io.github.suhass3106.civilizations.sim.military.gun.GunPowers;
import io.github.suhass3106.civilizations.sim.military.gun.GunStats;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.MockPlayers;
import io.github.suhass3106.civilizations.world.TestCleanup;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class GunEnchantmentsGameTest {
	private static final int FIRST_ID = 9851;
	private static final int SETTLE_TICKS = 5;
	private static final double HEIGHT = 2;
	private static final double ROW = 4.5;
	private static final int FLIGHT_TICKS = 5;

	private static GunStats exactMusket() {
		GunStats gun = CivilizationsMod.MILITARY.gun("civilizations:musket").orElseThrow();
		return new GunStats(gun.id(), gun.damage(), gun.pellets(), gun.shots(), gun.reloadTicks(), gun.fireIntervalTicks(),
			gun.goodRange(), gun.speed(), 0, 0, 0, gun.recoil(), gun.push(), gun.ammunition(), gun.slots(), gun.handling());
	}

	private static Holder<Enchantment> enchantment(GameTestHelper context, ResourceKey<Enchantment> key) {
		return context.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
	}

	private static Holder<Enchantment> enchantment(GameTestHelper context, String name) {
		return enchantment(context, ResourceKey.create(Registries.ENCHANTMENT,
			Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, name)));
	}

	private static ItemStack musket(GameTestHelper context, String name, int level) {
		ItemStack musket = new ItemStack(CivItems.MUSKET);
		musket.enchant(enchantment(context, name), level);
		new GunState(1, 0).writeTo(musket);
		return musket;
	}

	private static double power(GameTestHelper context, String name, int level, GunPower power) {
		return GunEnchantments.of(musket(context, name, level)).of(power);
	}

	private static void assertPower(GameTestHelper context, String name, int level, GunPower power, double value) {
		double found = power(context, name, level, power);
		context.assertTrue(Math.abs(found - value) < 1.0E-6, name + " " + level + " gives " + found);
	}

	private static SoldierBody body(GameTestHelper context, double x, double z) {
		SoldierBody body = CivEntities.SOLDIER.create(context.getLevel(), EntitySpawnReason.COMMAND);
		body.setNoGravity(true);
		body.setPos(context.absoluteVec(new Vec3(x, HEIGHT, z)));
		context.getLevel().addFreshEntity(body);
		TestCleanup.onFinish(context, body::discard);
		return body;
	}

	private static ServerPlayer player(GameTestHelper context, double x, double z, ItemStack gun) {
		ServerPlayer player = MockPlayers.make(context);
		player.setGameMode(GameType.SURVIVAL);
		player.setNoGravity(true);
		player.setPos(context.absoluteVec(new Vec3(x, HEIGHT, z)));
		player.setItemInHand(InteractionHand.MAIN_HAND, gun);
		return player;
	}

	private static void shoot(GameTestHelper context, LivingEntity shooter, Vec3 at, GunPowers powers) {
		shooter.lookAt(EntityAnchorArgument.Anchor.EYES, at);
		Bullets bullets = new Bullets(context.getLevel());
		bullets.fire(shooter, exactMusket(), true, powers);
		for (int i = 0; i < FLIGHT_TICKS; i++) {
			bullets.tick();
		}
	}

	private static GunPowers powers(GameTestHelper context, String name, int level) {
		return GunEnchantments.of(musket(context, name, level));
	}

	private static float lost(LivingEntity body) {
		return body.getMaxHealth() - body.getHealth();
	}

	private static void wall(GameTestHelper context, int x) {
		for (int y = 1; y <= 5; y++) {
			for (int z = 2; z <= 7; z++) {
				context.setBlock(new BlockPos(x, y, z), Blocks.STONE);
			}
		}
	}

	@GameTest(maxTicks = 40)
	public void quickHandsReloadFaster(GameTestHelper context) {
		assertPower(context, "quick_hands", 3, GunPower.FASTER_RELOAD, 0.6);
		ItemStack musket = musket(context, "quick_hands", 2);
		new GunState(0, 0).writeTo(musket);
		ServerPlayer player = player(context, 4.5, ROW, musket);
		player.getInventory().add(new ItemStack(CivItems.PAPER_CARTRIDGE, 4));
		context.assertTrue(GunActions.startReload(player), "the reload starts");
		long ticks = GunState.of(player.getMainHandItem()).reloadEnds() - context.getLevel().getGameTime();
		context.assertValueEqual(ticks, Math.round(exactMusket().reloadTicks() * 0.6), "reload ticks");
		context.succeed();
	}

	@GameTest(maxTicks = 40)
	public void ricochetBouncesFromAWall(GameTestHelper context) {
		assertPower(context, "ricochet", 2, GunPower.BOUNCES, 2);
		wall(context, 7);
		SoldierBody shooter = body(context, 1.5, 2.5);
		SoldierBody target = body(context, 1.5, 6.5);
		context.runAfterDelay(SETTLE_TICKS, () -> {
			Vec3 corner = context.absoluteVec(new Vec3(7, 0, 4.5));
			Vec3 middle = new Vec3(corner.x, target.getEyeY(), corner.z);
			shoot(context, shooter, middle, GunPowers.NONE);
			context.assertValueEqual(lost(target), 0F, "damage without the enchantment");
			shoot(context, shooter, middle, powers(context, "ricochet", 1));
			context.assertTrue(lost(target) > 0, "the bullet comes back from the wall");
			context.succeed();
		});
	}

	@GameTest(maxTicks = 40)
	public void throughShotHitsOneMoreBody(GameTestHelper context) {
		assertPower(context, "through_shot", 3, GunPower.MORE_BODIES, 3);
		SoldierBody shooter = body(context, 0.5, ROW);
		SoldierBody first = body(context, 3, ROW);
		SoldierBody second = body(context, 5, ROW);
		SoldierBody third = body(context, 7, ROW);
		context.runAfterDelay(SETTLE_TICKS, () -> {
			shoot(context, shooter, third.getEyePosition(), powers(context, "through_shot", 1));
			context.assertTrue(lost(first) > 0 && lost(second) > 0, "two bodies are hit");
			context.assertValueEqual(lost(third), 0F, "damage of the third body");
			context.succeed();
		});
	}

	@GameTest(maxTicks = 40)
	public void hellfireBurnsForFourSeconds(GameTestHelper context) {
		SoldierBody shooter = body(context, 1.5, ROW);
		SoldierBody target = body(context, 6, ROW);
		context.runAfterDelay(SETTLE_TICKS, () -> {
			shoot(context, shooter, target.getEyePosition(), powers(context, "hellfire", 1));
			context.assertValueEqual(target.getRemainingFireTicks(), 80, "fire ticks");
			context.succeed();
		});
	}

	@GameTest(maxTicks = 40)
	public void frostbiteMakesTheTargetSlow(GameTestHelper context) {
		SoldierBody shooter = body(context, 1.5, ROW);
		SoldierBody target = body(context, 6, ROW);
		context.runAfterDelay(SETTLE_TICKS, () -> {
			shoot(context, shooter, target.getEyePosition(), powers(context, "frostbite", 2));
			context.assertTrue(target.hasEffect(MobEffects.SLOWNESS), "the target is slow");
			context.assertValueEqual(target.getEffect(MobEffects.SLOWNESS).getDuration(), 80, "ticks");
			context.succeed();
		});
	}

	@GameTest(maxTicks = 40)
	public void kickbackAtTheGroundIsAJump(GameTestHelper context) {
		ServerPlayer player = player(context, 4.5, ROW, musket(context, "kickback", 2));
		player.setDeltaMovement(Vec3.ZERO);
		player.setXRot(90);
		context.assertTrue(GunActions.fire(player, false), "the gun fires");
		double up = player.getDeltaMovement().y;
		context.assertTrue(Math.abs(up - 1.2) < 0.01, "upward speed " + up);
		context.succeed();
	}

	@GameTest(maxTicks = 40)
	public void luckyRoundUsesNoAmmunition(GameTestHelper context) {
		assertPower(context, "lucky_round", 3, GunPower.FREE_SHOT, 0.3);
		ServerPlayer player = player(context, 4.5, ROW, musket(context, "lucky_round", 10));
		context.assertTrue(GunActions.fire(player, false), "the gun fires");
		context.assertValueEqual(GunState.of(player.getMainHandItem()).loaded(), 1, "loaded shots");
		context.succeed();
	}

	@GameTest(maxTicks = 60)
	public void enderRoundCarriesThePlayerOneTimeInTwentySeconds(GameTestHelper context) {
		wall(context, 7);
		ServerPlayer player = player(context, 1.5, ROW, musket(context, "ender_round", 1));
		GunPowers powers = powers(context, "ender_round", 1);
		context.assertValueEqual(powers.whole(GunPower.TELEPORT_COOLDOWN), 400, "cooldown");
		Vec3 start = player.position();
		shoot(context, player, player.getEyePosition().add(5, 0, 0), powers);
		double moved = player.position().x - start.x;
		context.assertTrue(moved > 4 && moved < 5.5, "moved " + moved);
		player.setPos(start);
		shoot(context, player, player.getEyePosition().add(5, 0, 0), powers);
		context.assertTrue(player.position().distanceTo(start) < 0.01, "the second shot does not carry the player");
		context.succeed();
	}

	@GameTest(maxTicks = 40)
	public void enderRoundStopsAtAWall(GameTestHelper context) {
		wall(context, 4);
		ServerPlayer player = player(context, 1.5, ROW, musket(context, "ender_round", 1));
		shoot(context, player, player.getEyePosition().add(6, 0, 0), powers(context, "ender_round", 1));
		double wall = context.absoluteVec(new Vec3(4, 0, 0)).x;
		context.assertTrue(player.getBoundingBox().maxX <= wall, "the player stays in front of the wall");
		context.assertTrue(context.getLevel().noCollision(player), "the player has space");
		context.succeed();
	}

	@GameTest(maxTicks = 40)
	public void enderRoundDoesNotEnterAProtectedKingdomInPeace(GameTestHelper context) {
		wall(context, 7);
		CivWorldState state = CivServer.get(context.getLevel().getServer()).state();
		BlockPos centre = context.absolutePos(new BlockPos(7, 1, 4));
		Village village = new Village(FIRST_ID, "Peaceful", new Pos(centre.getX(), centre.getY(), centre.getZ()), 1L);
		village.buildRadius = 3;
		TestKingdoms.npc(state, village);
		ServerPlayer player = player(context, 1.5, ROW, musket(context, "ender_round", 1));
		Vec3 start = player.position();
		shoot(context, player, player.getEyePosition().add(5, 0, 0), powers(context, "ender_round", 1));
		TestKingdoms.remove(state, village);
		context.assertTrue(player.position().distanceTo(start) < 0.01, "the kingdom keeps the player out");
		context.succeed();
	}

	@GameTest(maxTicks = 20)
	public void ricochetAndThroughShotExcludeEachOther(GameTestHelper context) {
		context.assertFalse(Enchantment.areCompatible(enchantment(context, "ricochet"),
			enchantment(context, "through_shot")), "both on one gun");
		context.assertTrue(Enchantment.areCompatible(enchantment(context, "ricochet"),
			enchantment(context, "kickback")), "ricochet and kickback are possible");
		context.succeed();
	}

	@GameTest(maxTicks = 20)
	public void kickbackAndEnderRoundExcludeEachOther(GameTestHelper context) {
		context.assertFalse(Enchantment.areCompatible(enchantment(context, "kickback"),
			enchantment(context, "ender_round")), "both on one gun");
		context.succeed();
	}

	@GameTest(maxTicks = 40)
	public void unbreakingAndMendingWork(GameTestHelper context) {
		ItemStack gun = musket(context, "quick_hands", 1);
		context.assertTrue(enchantment(context, Enchantments.UNBREAKING).value().canEnchant(gun), "unbreaking");
		context.assertTrue(enchantment(context, Enchantments.MENDING).value().canEnchant(gun), "mending");
		context.assertFalse(enchantment(context, "ricochet").value().canEnchant(new ItemStack(Items.BOW)), "a bow");
		ServerPlayer player = player(context, 4.5, ROW, gun);
		GunActions.fire(player, false);
		context.assertValueEqual(player.getMainHandItem().getDamageValue(), 1, "wear of one shot");
		context.succeed();
	}

	@GameTest(maxTicks = 40)
	public void wornGunDoesNotFireAndDoesNotBreak(GameTestHelper context) {
		ItemStack gun = musket(context, "quick_hands", 1);
		gun.setDamageValue(gun.getMaxDamage() - 1);
		ServerPlayer player = player(context, 4.5, ROW, gun);
		context.assertFalse(GunActions.fire(player, false), "the worn gun fires");
		context.assertTrue(player.getMainHandItem().is(CivItems.MUSKET), "the gun is still there");
		context.succeed();
	}

	@GameTest(maxTicks = 40)
	public void soldierIgnoresGunEnchantments(GameTestHelper context) {
		SoldierBody shooter = body(context, 1.5, ROW);
		SoldierBody target = body(context, 6, ROW);
		shooter.setItemInHand(InteractionHand.MAIN_HAND, musket(context, "hellfire", 1));
		context.runAfterDelay(SETTLE_TICKS, () -> {
			shooter.lookAt(EntityAnchorArgument.Anchor.EYES, target.getEyePosition());
			Bullets bullets = new Bullets(context.getLevel());
			bullets.fire(shooter, exactMusket(), true);
			for (int i = 0; i < FLIGHT_TICKS; i++) {
				bullets.tick();
			}
			context.assertTrue(lost(target) > 0, "the bullet hits");
			context.assertFalse(target.isOnFire(), "the target burns");
			context.succeed();
		});
	}
}
