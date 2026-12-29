package io.github.suhass3106.civilizations.military.gun;

import io.github.suhass3106.civilizations.military.BodySides;
import io.github.suhass3106.civilizations.military.body.SoldierBody;
import io.github.suhass3106.civilizations.military.craft.CraftBody;
import io.github.suhass3106.civilizations.military.craft.CraftPart;
import io.github.suhass3106.civilizations.sim.military.mind.Suppression;
import io.github.suhass3106.civilizations.sim.military.gun.Ballistics;
import io.github.suhass3106.civilizations.sim.military.gun.Bullet;
import io.github.suhass3106.civilizations.sim.military.gun.BulletTotals;
import io.github.suhass3106.civilizations.network.GunPayloads.BulletFired;
import io.github.suhass3106.civilizations.sim.military.gun.GunPower;
import io.github.suhass3106.civilizations.sim.military.gun.GunPowers;
import io.github.suhass3106.civilizations.sim.military.gun.GunStats;
import io.github.suhass3106.civilizations.sim.military.type.WeaponClass;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.function.BooleanSupplier;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import io.github.suhass3106.civilizations.construction.BrokenBlocks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
	private static final int TICKS_PER_SECOND = 20;
	private static final int SLOW_STRENGTH = 1;
	private static final double OFF_THE_WALL = 0.01;
	private static final int NOBODY = -1;
	private static final Map<ServerLevel, Bullets> BY_LEVEL = new HashMap<>();

	private final ServerLevel level;
	private final Deque<Flight> flights = new ArrayDeque<>();
	private final Map<Integer, Double> recorded = new HashMap<>();
	private final BulletTotals totals = new BulletTotals();
	private final SplittableRandom random;
	private int nextId;

	private record Flight(Bullet bullet, GunStats gun, GunPowers powers, int bouncesLeft, boolean carries,
			Set<Integer> bodies, Set<Integer> pressed) {
		Flight at(Bullet next) {
			return new Flight(next, gun, powers, bouncesLeft, carries, bodies, pressed);
		}

		Flight bounced(Bullet next) {
			return new Flight(next, gun, powers, bouncesLeft - 1, carries, bodies, pressed);
		}

		Flight through(Entity body) {
			Set<Integer> all = new HashSet<>(bodies);
			all.add(body.getId());
			return new Flight(bullet, gun, powers, bouncesLeft, carries, all, pressed);
		}

		boolean isStopped() {
			return bodies.size() > powers.whole(GunPower.MORE_BODIES);
		}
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
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			BY_LEVEL.clear();
			EnderRound.forgetAll();
		});
	}

	public static Bullets of(ServerLevel level) {
		return BY_LEVEL.computeIfAbsent(level, Bullets::new);
	}

	public List<Bullet> fire(LivingEntity shooter, GunStats gun, boolean aimed) {
		return fire(shooter, gun, aimed, GunPowers.NONE);
	}

	public List<Bullet> fire(LivingEntity shooter, GunStats gun, boolean aimed, GunPowers powers) {
		return fire(shooter, gun, shooter.getLookAngle(), aimed, powers);
	}

	public List<Bullet> fireForTheRecord(LivingEntity shooter, GunStats gun, Vec3 way, double distanceToTarget) {
		List<Bullet> fired = fire(shooter, gun, way, true, GunPowers.NONE);
		fired.forEach(bullet -> recorded.put(bullet.id(), distanceToTarget));
		return fired;
	}

	public List<Bullet> fireFrom(LivingEntity shooter, GunStats gun, Vec3 muzzle, Vec3 way) {
		return fire(shooter, gun, muzzle, way, true, GunPowers.NONE);
	}

	private List<Bullet> fire(LivingEntity shooter, GunStats gun, Vec3 way, boolean aimed, GunPowers powers) {
		return fire(shooter, gun, shooter.getEyePosition(), way, aimed, powers);
	}

	private List<Bullet> fire(LivingEntity shooter, GunStats gun, Vec3 from, Vec3 way, boolean aimed,
			GunPowers powers) {
		List<Bullet> fired = Ballistics.fire(gun, toSim(from), toSim(way), aimed, random).stream()
			.map(bullet -> bullet.firedBy(nextId++, shooter.getId()))
			.toList();
		boolean carries = powers.of(GunPower.TELEPORT_COOLDOWN) > 0 && EnderRound.isReady(shooter);
		for (Bullet bullet : fired) {
			flights.add(new Flight(bullet, gun, powers, powers.whole(GunPower.BOUNCES), carries, Set.of(),
				new HashSet<>()));
			carries = false;
		}
		return fired;
	}

	public int inFlight() {
		return flights.size();
	}

	void tick() {
		for (int rays = Math.min(RAYS_PER_TICK, flights.size()); rays > 0; rays--) {
			Flight flight = flights.poll();
			fly(flight).filter(next -> !Ballistics.spent(next.bullet(), next.gun()))
				.ifPresentOrElse(flights::add, () -> recordAMiss(flight.bullet().id()));
		}
	}

	private void recordAMiss(int bulletId) {
		Double distance = recorded.remove(bulletId);
		if (distance != null) {
			CivServer.get(level.getServer()).hitRecorder().miss(level.getGameTime(), WeaponClass.FIREARM, distance);
		}
	}

	private boolean recordAHit(int bulletId, Entity target, BooleanSupplier attack) {
		Double distance = recorded.remove(bulletId);
		if (distance == null || !(target instanceof LivingEntity living)) {
			return attack.getAsBoolean();
		}
		boolean[] hurt = new boolean[1];
		CivServer.get(level.getServer()).hitRecorder().attack(WeaponClass.FIREARM, distance, living,
			() -> hurt[0] = attack.getAsBoolean());
		return hurt[0];
	}

	private Optional<Flight> fly(Flight start) {
		Flight flight = start;
		Bullet next = Ballistics.step(flight.bullet(), flight.gun());
		Vec3 from = toWorld(flight.bullet().position());
		Vec3 to = toWorld(next.position());
		if (!loaded(from, to)) {
			return Optional.empty();
		}
		Entity shooter = level.getEntity(next.shooterEntity());
		while (true) {
			BlockHitResult wall = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
				ClipContext.Fluid.NONE, CollisionContext.empty()));
			suppress(flight, shooter, from, wall.getLocation());
			EntityHitResult body = bodyBetween(shooter, from, wall.getLocation(), flight.bodies());
			if (body != null) {
				strike(flight, body, shooter);
				flight = flight.through(body.getEntity());
				from = body.getLocation();
				if (flight.isStopped()) {
					carry(flight, shooter, from);
					return Optional.empty();
				}
			} else if (wall.getType() == HitResult.Type.MISS) {
				return Optional.of(flight.at(next));
			} else if (breaksGlass(wall.getBlockPos(), shooter)) {
				from = wall.getLocation();
			} else {
				showImpact(wall);
				if (flight.bouncesLeft() > 0) {
					return Optional.of(bounce(flight, wall));
				}
				carry(flight, shooter, wall.getLocation());
				return Optional.empty();
			}
		}
	}

	private void suppress(Flight flight, Entity shooter, Vec3 from, Vec3 to) {
		if (shooter == null) {
			return;
		}
		for (SoldierBody soldier : level.getEntitiesOfClass(SoldierBody.class,
				new AABB(from, to).inflate(Suppression.NEAR))) {
			if (soldier != shooter && soldier.getBoundingBox().inflate(Suppression.NEAR).clip(from, to).isPresent()
					&& BodySides.enemies(CivServer.get(level.getServer()).state(), shooter, soldier)) {
				soldier.driver().squad().filter(squad -> flight.pressed().add(squad.id))
					.ifPresent(squad -> Suppression.near(squad, 1, level.getGameTime()));
			}
		}
	}

	private void strike(Flight flight, EntityHitResult body, Entity shooter) {
		Entity target = body.getEntity();
		double travelled = flight.bullet().travelled()
			+ body.getLocation().distanceTo(toWorld(flight.bullet().position()));
		boolean hurt = recordAHit(flight.bullet().id(), target,
			() -> hurt(target, shooter, flight.bullet(), Ballistics.damageAt(flight.gun(), travelled)));
		push(target, flight.bullet(), flight.gun());
		if (!hurt) {
			return;
		}
		double fire = flight.powers().of(GunPower.FIRE_SECONDS);
		if (fire > 0) {
			target.igniteForSeconds((float) fire);
		}
		double slow = flight.powers().of(GunPower.SLOW_SECONDS);
		if (slow > 0 && target instanceof LivingEntity living) {
			living.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, (int) (slow * TICKS_PER_SECOND), SLOW_STRENGTH),
				shooter);
		}
	}

	private static void carry(Flight flight, Entity shooter, Vec3 hit) {
		if (flight.carries() && shooter != null && shooter.level() instanceof ServerLevel level) {
			EnderRound.carry(level, shooter, hit, toWorld(flight.bullet().velocity()),
				flight.powers().whole(GunPower.TELEPORT_COOLDOWN));
		}
	}

	private Flight bounce(Flight flight, BlockHitResult wall) {
		Bullet bullet = flight.bullet();
		Vec3 normal = wall.getDirection().getUnitVec3();
		Vec3 velocity = toWorld(bullet.velocity());
		Vec3 away = velocity.subtract(normal.scale(2 * velocity.dot(normal)));
		Vec3 at = wall.getLocation().add(normal.scale(OFF_THE_WALL));
		Bullet next = new Bullet(bullet.id(), bullet.shooterEntity(), bullet.weaponId(), toSim(at), toSim(away),
			bullet.travelled() + at.distanceTo(toWorld(bullet.position())), bullet.age() + 1);
		BulletFired message = new BulletFired(at, away, (float) flight.gun().gravity(),
			Ballistics.lifeTicks(next, flight.gun()), NOBODY, 0);
		PlayerLookup.tracking(level, wall.getBlockPos()).stream()
			.filter(player -> ServerPlayNetworking.canSend(player, BulletFired.TYPE))
			.forEach(player -> ServerPlayNetworking.send(player, message));
		return flight.bounced(next);
	}

	private boolean loaded(Vec3 from, Vec3 to) {
		return level.hasChunksAt(Mth.floor(Math.min(from.x, to.x)), Mth.floor(Math.min(from.z, to.z)),
			Mth.floor(Math.max(from.x, to.x)), Mth.floor(Math.max(from.z, to.z)));
	}

	private EntityHitResult bodyBetween(Entity shooter, Vec3 from, Vec3 to, Set<Integer> alreadyHit) {
		boolean isAPlayer = shooter instanceof ServerPlayer;
		EntityHitResult usual = ProjectileUtil.getEntityHitResult(level, shooter, from, to, new AABB(from, to).inflate(1),
			entity -> entity.canBeHitByProjectile() && !alreadyHit.contains(entity.getId())
				&& !ridesWith(shooter, entity) && !(isAPlayer && craftOf(entity).isPresent()), 0);
		if (!(shooter instanceof ServerPlayer player)) {
			return usual;
		}
		return Stream.concat(Stream.ofNullable(usual), craftsBetween(player, from, to, alreadyHit))
			.min(Comparator.comparingDouble(hit -> from.distanceToSqr(hit.getLocation()))).orElse(null);
	}

	private Stream<EntityHitResult> craftsBetween(ServerPlayer shooter, Vec3 from, Vec3 to, Set<Integer> alreadyHit) {
		return CivServer.get(level.getServer()).craftBodies().in(level).stream()
			.filter(body -> !alreadyHit.contains(body.getId()))
			.flatMap(body -> body.hitSeenBy(shooter, from, to).map(place -> new EntityHitResult(body, place)).stream());
	}

	private static Optional<CraftBody> craftOf(Entity entity) {
		Optional<CraftBody> body = switch (entity) {
			case CraftBody craft -> Optional.of(craft);
			case CraftPart part -> part.craft();
			default -> Optional.empty();
		};
		return body.filter(craft -> craft.craftId().isPresent());
	}

	private static boolean ridesWith(Entity shooter, Entity entity) {
		return shooter != null && (shooter == entity || shooter.isPassengerOfSameVehicle(entity));
	}

	private boolean hurt(Entity target, Entity shooter, Bullet bullet, double damage) {
		if (target instanceof CraftBody craft && shooter instanceof ServerPlayer player) {
			return craft.hurtByBullet(level, player, toWorld(bullet.velocity()), damage);
		}
		double total = totals.add(target.getId(), damage, level.getGameTime());
		return target.hurtServer(level, CivDamage.bullet(level, shooter), (float) total);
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
		BlockState before = level.getBlockState(pos);
		boolean destroyed = level.destroyBlock(pos, false, shooter);
		if (destroyed && shooter instanceof ServerPlayer player) {
			BrokenBlocks.broken(level, player, pos, before);
		}
		return destroyed;
	}

	private void showImpact(BlockHitResult wall) {
		Vec3 at = wall.getLocation();
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(wall.getBlockPos())),
			true, false, at.x, at.y, at.z, DUST, 0.05, 0.05, 0.05, 0.05);
	}

	private static Vec3d toSim(Vec3 v) {
		return new Vec3d(v.x, v.y, v.z);
	}

	public static Vec3 toWorld(Vec3d v) {
		return new Vec3(v.x(), v.y(), v.z());
	}
}
