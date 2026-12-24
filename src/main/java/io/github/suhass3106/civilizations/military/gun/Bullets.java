package io.github.suhass3106.civilizations.military.gun;

import io.github.suhass3106.civilizations.sim.military.gun.Ballistics;
import io.github.suhass3106.civilizations.sim.military.gun.Bullet;
import io.github.suhass3106.civilizations.sim.military.gun.BulletTotals;
import io.github.suhass3106.civilizations.sim.military.gun.GunStats;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

public final class Bullets {
	static final int RAYS_PER_TICK = 20;
	private static final int DUST = 16;
	private static final Map<ServerLevel, Bullets> BY_LEVEL = new HashMap<>();

	private final ServerLevel level;
	private final Deque<Flight> flights = new ArrayDeque<>();
	private final BulletTotals totals = new BulletTotals();
	private final SplittableRandom random;
	private int nextId;

	private record Flight(Bullet bullet, GunStats gun) {
	}

	Bullets(ServerLevel level) {
		this.level = level;
		this.random = new SplittableRandom(level.getRandom().nextLong());
	}

	public static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			Bullets bullets = BY_LEVEL.get(level);
			if (bullets != null) {
				bullets.tick();
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> BY_LEVEL.clear());
	}

	public static Bullets of(ServerLevel level) {
		return BY_LEVEL.computeIfAbsent(level, Bullets::new);
	}

	public List<Bullet> fire(LivingEntity shooter, GunStats gun, boolean aimed) {
		List<Bullet> fired = Ballistics
			.fire(gun, toSim(shooter.getEyePosition()), toSim(shooter.getLookAngle()), aimed, random).stream()
			.map(bullet -> bullet.firedBy(nextId++, shooter.getId()))
			.toList();
		fired.forEach(bullet -> flights.add(new Flight(bullet, gun)));
		return fired;
	}

	public int inFlight() {
		return flights.size();
	}

	void tick() {
		for (int rays = Math.min(RAYS_PER_TICK, flights.size()); rays > 0; rays--) {
			Flight flight = flights.poll();
			Bullet next = Ballistics.step(flight.bullet(), flight.gun());
			if (flies(flight, next) && !Ballistics.spent(next, flight.gun())) {
				flights.add(new Flight(next, flight.gun()));
			}
		}
	}

	private boolean flies(Flight flight, Bullet next) {
		Vec3 from = toWorld(flight.bullet().position());
		Vec3 to = toWorld(next.position());
		if (!loaded(from, to)) {
			return false;
		}
		Entity shooter = level.getEntity(next.shooterEntity());
		while (true) {
			BlockHitResult wall = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
				ClipContext.Fluid.NONE, CollisionContext.empty()));
			EntityHitResult body = bodyBetween(shooter, from, wall.getLocation());
			if (body != null) {
				double travelled = flight.bullet().travelled()
					+ body.getLocation().distanceTo(toWorld(flight.bullet().position()));
				hurt(body.getEntity(), shooter, Ballistics.damageAt(flight.gun(), travelled));
				push(body.getEntity(), next, flight.gun());
				return false;
			}
			if (wall.getType() == HitResult.Type.MISS) {
				return true;
			}
			if (!breaksGlass(wall.getBlockPos(), shooter)) {
				showImpact(wall);
				return false;
			}
			from = wall.getLocation();
		}
	}

	private boolean loaded(Vec3 from, Vec3 to) {
		return level.hasChunksAt(Mth.floor(Math.min(from.x, to.x)), Mth.floor(Math.min(from.z, to.z)),
			Mth.floor(Math.max(from.x, to.x)), Mth.floor(Math.max(from.z, to.z)));
	}

	private EntityHitResult bodyBetween(Entity shooter, Vec3 from, Vec3 to) {
		return ProjectileUtil.getEntityHitResult(level, shooter, from, to, new AABB(from, to).inflate(1),
			entity -> entity.canBeHitByProjectile() && !ridesWith(shooter, entity), 0);
	}

	private static boolean ridesWith(Entity shooter, Entity entity) {
		return shooter != null && (shooter == entity || shooter.isPassengerOfSameVehicle(entity));
	}

	private void hurt(Entity target, Entity shooter, double damage) {
		double total = totals.add(target.getId(), damage, level.getGameTime());
		target.hurtServer(level, CivDamage.bullet(level, shooter), (float) total);
	}

	private static void push(Entity target, Bullet bullet, GunStats gun) {
		if (gun.push() <= 0 || !(target instanceof LivingEntity living) || living.isBlocking()) {
			return;
		}
		double resistance = living.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
		Vec3 way = toWorld(bullet.velocity()).multiply(1, 0, 1).normalize();
		living.push(way.scale(gun.push() / gun.pellets() * (1 - resistance)));
		living.hurtMarked = true;
	}

	private boolean breaksGlass(BlockPos pos, Entity shooter) {
		BlockState state = level.getBlockState(pos);
		if (!state.is(ConventionalBlockTags.GLASS_BLOCKS) && !state.is(ConventionalBlockTags.GLASS_PANES)) {
			return false;
		}
		if (shooter instanceof Player player && !level.mayInteract(player, pos)) {
			return false;
		}
		return level.destroyBlock(pos, false, shooter);
	}

	private void showImpact(BlockHitResult wall) {
		Vec3 at = wall.getLocation();
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(wall.getBlockPos())),
			true, false, at.x, at.y, at.z, DUST, 0.05, 0.05, 0.05, 0.05);
	}

	private static Vec3d toSim(Vec3 v) {
		return new Vec3d(v.x, v.y, v.z);
	}

	static Vec3 toWorld(Vec3d v) {
		return new Vec3(v.x(), v.y(), v.z());
	}
}
