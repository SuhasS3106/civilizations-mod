package io.github.suhass3106.civilizations.military.gun;

import io.github.suhass3106.civilizations.network.GunPayloads.BulletFired;
import io.github.suhass3106.civilizations.network.GunPayloads.GunFire;
import io.github.suhass3106.civilizations.network.GunPayloads.GunReload;
import io.github.suhass3106.civilizations.network.PayloadGuard;
import io.github.suhass3106.civilizations.sim.military.gun.Ballistics;
import io.github.suhass3106.civilizations.sim.military.gun.Bullet;
import io.github.suhass3106.civilizations.sim.military.gun.GunPower;
import io.github.suhass3106.civilizations.sim.military.gun.GunPowers;
import io.github.suhass3106.civilizations.sim.military.gun.GunStats;
import io.github.suhass3106.civilizations.world.Vectors;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import io.github.suhass3106.civilizations.sim.military.gun.GunStats.Handling;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

public final class GunActions {
	private static final double STAB_REACH = 3;
	private static final int STAB_TICKS = 20;
	private static final double MUZZLE = 1.4;
	private static final int SMOKE = 14;
	private static final int SPARKS = 5;
	private static final int OWN_SMOKE = 4;
	private static final double OWN_SMOKE_SIDE = 0.45;
	private static final double OWN_SMOKE_DROP = 0.3;
	private static final float SHOT_VOLUME = 6;
	private static final float SHOT_PITCH = 0.7F;
	private static final Map<UUID, Long> RELOADS = new HashMap<>();
	private static final PayloadGuard GUARD = new PayloadGuard();

	private GunActions() {
	}

	public static void register() {
		Bullets.register();
		ServerPlayNetworking.registerGlobalReceiver(GunFire.TYPE, (payload, context) -> {
			if (GUARD.allowRate(context.player().getUUID(), System.currentTimeMillis())) {
				fire(context.player(), payload.aimed() && GunItem.isReadyToAim(context.player()));
			}
		});
		ServerPlayNetworking.registerGlobalReceiver(GunReload.TYPE, (payload, context) -> {
			if (GUARD.allowRate(context.player().getUUID(), System.currentTimeMillis())) {
				startReload(context.player());
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(GunActions::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> RELOADS.clear());
		AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> refuseWithGun(player));
		AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) -> refuseWithGun(player));
	}

	private static InteractionResult refuseWithGun(Player player) {
		return !player.isSpectator() && GunItem.isHeldBy(player) ? InteractionResult.FAIL : InteractionResult.PASS;
	}

	public static boolean fire(ServerPlayer player, boolean aimed) {
		ItemStack stack = player.getMainHandItem();
		return canUse(player) && GunItem.stats(stack).map(gun -> fire(player, stack, gun, aimed)).orElse(false);
	}

	private static boolean fire(ServerPlayer player, ItemStack stack, GunStats gun, boolean aimed) {
		if (player.getCooldowns().isOnCooldown(stack)) {
			return false;
		}
		if (stack.nextDamageWillBreak()) {
			player.sendOverlayMessage(Component.translatable("civilizations.gun.worn_out"));
			play(player, SoundEvents.DISPENSER_FAIL, 0.5F, 1.4F);
			return false;
		}
		if (gun.handling().needsAStand() && !(player.onGround() && player.isCrouching())) {
			player.sendOverlayMessage(Component.translatable("civilizations.gun.needs_a_stand"));
			return false;
		}
		GunState state = GunState.of(stack);
		if (state.loaded() <= 0) {
			if (gun.handling().closeDamage() > Handling.USUAL.closeDamage() && stab(player, stack, gun)) {
				return true;
			}
			play(player, SoundEvents.DISPENSER_FAIL, 0.5F, 1.4F);
			return false;
		}
		GunPowers powers = GunEnchantments.of(stack);
		if (player.getRandom().nextDouble() < powers.of(GunPower.FREE_SHOT)) {
			play(player, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.4F);
		} else {
			state.withLoaded(state.loaded() - 1).writeTo(stack);
		}
		player.getCooldowns().addCooldown(stack, gun.fireIntervalTicks());
		List<Bullet> bullets = Bullets.of(player.level()).fire(player, gun, aimed, powers);
		announce(player, gun, bullets);
		showShot(player);
		pushBack(player, powers.of(GunPower.PUSH_BACK));
		stack.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
		return true;
	}

	private static void pushBack(ServerPlayer player, double push) {
		if (push > 0) {
			player.push(player.getLookAngle().scale(-push));
			player.hurtMarked = true;
		}
	}

	private static boolean stab(ServerPlayer player, ItemStack stack, GunStats gun) {
		Vec3 eye = player.getEyePosition();
		Vec3 end = eye.add(player.getLookAngle().scale(STAB_REACH));
		Vec3 wall = player.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
			CollisionContext.empty())).getLocation();
		EntityHitResult hit = ProjectileUtil.getEntityHitResult(player.level(), player, eye, wall,
			new AABB(eye, wall).inflate(1), entity -> entity.isPickable() && !entity.isPassengerOfSameVehicle(player), 0);
		if (hit == null) {
			return false;
		}
		player.swing(InteractionHand.MAIN_HAND, true);
		player.getCooldowns().addCooldown(stack, STAB_TICKS);
		hit.getEntity().hurtServer(player.level(), player.level().damageSources().playerAttack(player),
			(float) gun.handling().closeDamage());
		stack.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
		play(player, SoundEvents.PLAYER_ATTACK_STRONG, 1, 1);
		return true;
	}

	public static boolean startReload(ServerPlayer player) {
		ItemStack stack = player.getMainHandItem();
		return canUse(player) && GunItem.stats(stack).map(gun -> startReload(player, stack, gun)).orElse(false);
	}

	private static boolean startReload(ServerPlayer player, ItemStack stack, GunStats gun) {
		GunState state = GunState.of(stack);
		if (isReloading(player) || state.loaded() >= gun.shots() || cartridges(player, gun) == 0) {
			return false;
		}
		long ends = player.level().getGameTime() + GunEnchantments.of(stack).reloadTicks(gun);
		state.reloadingUntil(ends).writeTo(stack);
		RELOADS.put(player.getUUID(), ends);
		play(player, SoundEvents.CROSSBOW_LOADING_START.value(), 1, 0.8F);
		return true;
	}

	static boolean isReloading(ServerPlayer player) {
		return RELOADS.containsKey(player.getUUID());
	}

	private static void tick(MinecraftServer server) {
		Set<UUID> ended = new HashSet<>();
		RELOADS.forEach((id, ends) -> {
			ServerPlayer player = server.getPlayerList().getPlayer(id);
			if (player == null || !keepsReloading(player, ends)) {
				ended.add(id);
			}
		});
		ended.forEach(RELOADS::remove);
	}

	private static boolean keepsReloading(ServerPlayer player, long ends) {
		ItemStack stack = player.getMainHandItem();
		if (!canUse(player) || !(stack.getItem() instanceof GunItem) || GunState.of(stack).reloadEnds() != ends) {
			forgetReload(player, ends);
			return false;
		}
		if (player.level().getGameTime() < ends) {
			return true;
		}
		GunItem.stats(stack).ifPresent(gun -> finishReload(player, stack, gun));
		return false;
	}

	private static void finishReload(ServerPlayer player, ItemStack stack, GunStats gun) {
		GunState state = GunState.of(stack);
		int added = Math.min(gun.shots() - state.loaded(), cartridges(player, gun));
		if (!player.hasInfiniteMaterials() && added > 0) {
			Item cartridge = cartridge(gun);
			player.getInventory().clearOrCountMatchingItems(item -> item.is(cartridge), added,
				player.inventoryMenu.getCraftSlots());
		}
		state.withLoaded(state.loaded() + added).writeTo(stack);
		play(player, SoundEvents.CROSSBOW_LOADING_END.value(), 1, 0.8F);
	}

	private static void forgetReload(ServerPlayer player, long ends) {
		for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
			ItemStack stack = player.getInventory().getItem(slot);
			if (stack.getItem() instanceof GunItem && GunState.of(stack).reloadEnds() == ends) {
				GunState.of(stack).withoutReload().writeTo(stack);
			}
		}
	}

	private static boolean canUse(ServerPlayer player) {
		return player.isAlive() && !player.isSpectator();
	}

	private static int cartridges(ServerPlayer player, GunStats gun) {
		if (player.hasInfiniteMaterials()) {
			return gun.shots();
		}
		Item cartridge = cartridge(gun);
		int count = 0;
		for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
			ItemStack stack = player.getInventory().getItem(slot);
			count += stack.is(cartridge) ? stack.getCount() : 0;
		}
		return count;
	}

	private static Item cartridge(GunStats gun) {
		return BuiltInRegistries.ITEM.getValue(Identifier.parse(gun.ammunition()));
	}

	private static void announce(ServerPlayer player, GunStats gun, List<Bullet> bullets) {
		Set<ServerPlayer> watchers = new HashSet<>(PlayerLookup.tracking(player));
		watchers.add(player);
		float recoil = (float) gun.recoil();
		for (Bullet bullet : bullets) {
			BulletFired message = new BulletFired(Vectors.of(bullet.position()), Vectors.of(bullet.velocity()),
				(float) gun.gravity(), Ballistics.lifeTicks(gun), player.getId(), recoil);
			recoil = 0;
			watchers.stream().filter(p -> ServerPlayNetworking.canSend(p, BulletFired.TYPE))
				.forEach(p -> ServerPlayNetworking.send(p, message));
		}
	}

	private static void showShot(ServerPlayer player) {
		ServerLevel level = player.level();
		Vec3 muzzle = player.getEyePosition().add(player.getLookAngle().scale(MUZZLE - GunItem.missingLength(player))).subtract(0, 0.15, 0);
		for (ServerPlayer watcher : PlayerLookup.tracking(player)) {
			if (watcher != player) {
				level.sendParticles(watcher, ParticleTypes.LARGE_SMOKE, true, false, muzzle.x, muzzle.y, muzzle.z,
					SMOKE, 0.2, 0.15, 0.2, 0.02);
				level.sendParticles(watcher, ParticleTypes.SMALL_FLAME, true, false, muzzle.x, muzzle.y, muzzle.z,
					SPARKS, 0.05, 0.05, 0.05, 0.05);
			}
		}
		double side = player.getMainArm() == HumanoidArm.RIGHT ? OWN_SMOKE_SIDE : -OWN_SMOKE_SIDE;
		Vec3 beside = muzzle.add(Vec3.directionFromRotation(0, player.getYRot() + 90).scale(side)).subtract(0, OWN_SMOKE_DROP, 0);
		level.sendParticles(player, ParticleTypes.SMOKE, false, false, beside.x, beside.y, beside.z,
			OWN_SMOKE, 0.04, 0.02, 0.04, 0.005);
		play(player, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SHOT_VOLUME, SHOT_PITCH);
	}

	private static void play(ServerPlayer player, SoundEvent sound, float volume, float pitch) {
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
	}
}
