package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.citizen.CivEntities;
import io.github.suhass3106.civilizations.military.Attackers;
import io.github.suhass3106.civilizations.military.siege.Blasts;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.air.AirFire;
import io.github.suhass3106.civilizations.sim.military.battle.MissileFlight;
import io.github.suhass3106.civilizations.sim.military.battle.SteeredFlight;
import io.github.suhass3106.civilizations.sim.military.craft.Crew;
import io.github.suhass3106.civilizations.sim.military.type.Blast;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import io.github.suhass3106.civilizations.world.Vectors;
import java.util.Optional;
import java.util.SplittableRandom;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class MissileProjectile extends StoneProjectile {
	private static final int SMOKE = 20;
	private static final double BURST_POWER = 1;
	private static final int TICKET_RADIUS = 3;
	private static final int MAX_WAIT_TICKS = 40;
	private static final String STEERED_WEAPON = CivilizationsMod.MOD_ID + ":steered_missile";
	private static final Blast DEFAULT_STEERED_BLAST = new Blast(6.0, 4.0, 80, 120);

	private static final int FOLLOW_STEPS = 2;
	private static final float FOLLOW_TURN = 0.5F;
	private static final EntityDataAccessor<Boolean> STEERED =
		SynchedEntityData.defineId(MissileProjectile.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Float> NOSE_YAW =
		SynchedEntityData.defineId(MissileProjectile.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> NOSE_PITCH =
		SynchedEntityData.defineId(MissileProjectile.class, EntityDataSerializers.FLOAT);

	private final InterpolationHandler follower = new InterpolationHandler(this, FOLLOW_STEPS);
	private float shownYaw;
	private float shownPitch;
	private boolean isShown;
	private MissileFlight flight;
	private SteeredFlight steered;
	private Vec3 launchOrigin;
	private Vec3d wantedWay;
	private int lever;
	private int waitTicks;
	private ChunkPos ticketChunk;
	private WeaponType weapon;
	private Integer targetId;
	private Vec3d aim;
	private int kingdomId;
	private boolean isFiredByAPlayer;

	public MissileProjectile(EntityType<? extends MissileProjectile> type, Level level) {
		super(type, level);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(STEERED, false);
		builder.define(NOSE_YAW, 0F);
		builder.define(NOSE_PITCH, 0F);
	}

	@Override
	public InterpolationHandler getInterpolation() {
		return follower;
	}

	static MissileProjectile launch(ServerLevel level, Vec3 from, Vec3 to, WeaponType weapon, CraftBody shooter,
			Optional<Craft> target) {
		return launch(level, new GunCrew.Shell(from, Vectors.of(to.subtract(from)).normalize(), to), weapon, shooter, target);
	}

	static MissileProjectile launch(ServerLevel level, GunCrew.Shell shell, WeaponType weapon, CraftBody shooter,
			Optional<Craft> target) {
		Vec3 from = shell.from();
		Vec3 to = shell.target();
		CivWorldState state = CivServer.get(level.getServer()).state();
		MissileProjectile missile = new MissileProjectile(CivEntities.MISSILE, level);
		boolean decoyed = target.filter(craft -> AirFire.isDecoyed(state, CivilizationsMod.MILITARY.catalog(), craft,
			level.getRandom().nextDouble())).isPresent();
		missile.load(weapon.id());
		missile.weapon = weapon;
		missile.aim = Vectors.of(to);
		missile.targetId = target.map(craft -> craft.id).orElse(null);
		missile.kingdomId = Attackers.kingdom(state, shooter).orElse(0);
		missile.isFiredByAPlayer = shooter.driver().isPresent();
		missile.flight = missile.isFiredByAPlayer
			? MissileFlight.launchByAPlayer(Vectors.of(from), missile.aim, weapon.reach(), decoyed, shooter.motion().velocity())
				.pointed(shell.velocity())
			: MissileFlight.launch(Vectors.of(from), missile.aim, weapon.reach(), decoyed);
		missile.fly(level, from, missile.flight.speed(), weapon.blast().orElseThrow(), shooter);
		return missile;
	}

	static MissileProjectile launchSteered(ServerLevel level, GunCrew.Shell shell, WeaponType fallbackWeapon,
			CraftBody shooter, ServerPlayer operator) {
		WeaponType used = CivilizationsMod.MILITARY.catalog().weapon(STEERED_WEAPON).orElse(fallbackWeapon);
		Blast blast = used.blast().orElse(DEFAULT_STEERED_BLAST);
		Vec3 from = shell.from();
		Vec3d dir = shell.velocity().length() > 1.0E-6 ? shell.velocity().normalize() : new Vec3d(0, 0, 1);
		CivWorldState state = CivServer.get(level.getServer()).state();
		MissileProjectile missile = new MissileProjectile(CivEntities.MISSILE, level);
		missile.load(used.id());
		missile.weapon = used;
		missile.kingdomId = Attackers.kingdom(state, shooter).orElse(0);
		missile.isFiredByAPlayer = true;
		missile.launchOrigin = from;
		missile.steered = SteeredFlight.launch(Vectors.of(from), dir);
		missile.wantedWay = missile.steered.nose();
		missile.lever = 0;
		missile.entityData.set(STEERED, true);
		missile.applyOrientation(missile.steered.nose());
		missile.fly(level, from, missile.steered.speed(), blast, shooter);
		missile.updateTicket(level, new ChunkPos(Mth.floor(from.x) >> 4, Mth.floor(from.z) >> 4));
		MissileControl.start(operator, missile);
		return missile;
	}

	void steer(float yaw, float pitch, byte newLever) {
		Vec3 dir = Vec3.directionFromRotation(pitch, yaw);
		wantedWay = new Vec3d(dir.x, dir.y, dir.z);
		lever = Math.clamp(newLever, -1, 1);
	}

	public boolean isSteered() {
		return steered != null;
	}

	public SteeredFlight steeredFlight() {
		return steered;
	}

	void drainFuelForTest() {
		if (steered != null) {
			steered = new SteeredFlight(steered.place(), steered.nose(), steered.speed(), steered.pace(), 0.0);
		}
	}

	@Override
	protected Item getDefaultItem() {
		return Items.FIREWORK_ROCKET;
	}

	@Override
	protected double getDefaultGravity() {
		return 0;
	}

	@Override
	public void tick() {
		if (!(level() instanceof ServerLevel level)) {
			followTheServer();
			return;
		}
		if (steered != null) {
			tickSteered(level);
			return;
		}
		if (flight == null) {
			super.tick();
			return;
		}
		CivServer civ = CivServer.get(level.getServer());
		Optional<Craft> target = target(civ);
		if (target.filter(craft -> !craft.bodied).isPresent() || leavesTheArea(level)) {
			calculate(civ);
			discard();
			return;
		}
		Optional<Vec3d> place = targetId == null ? Optional.of(aim) : target.map(craft -> middle(civ, craft));
		flight = flight.from(Vectors.of(position())).next(place);
		setDeltaMovement(flight.speed().x(), flight.speed().y(), flight.speed().z());
		super.tick();
		if (isRemoved()) {
			return;
		}
		if (place.filter(flight::hits).isPresent()) {
			target.ifPresentOrElse(craft -> strike(level, civ, craft),
				() -> explodeOrBurst(level, new EntityHitResult(this, new Vec3(aim.x(), aim.y(), aim.z()))));
		} else if (flight.isOver()) {
			burst(level);
		}
	}

	void followTheServer() {
		baseTick();
		follower.interpolate();
		if (!entityData.get(STEERED)) {
			return;
		}
		float noseYaw = entityData.get(NOSE_YAW);
		float nosePitch = entityData.get(NOSE_PITCH);
		float turn = isShown ? FOLLOW_TURN : 1;
		shownYaw = Mth.rotLerp(turn, shownYaw, noseYaw);
		shownPitch = Mth.lerp(turn, shownPitch, nosePitch);
		setYRot(shownYaw);
		setXRot(shownPitch);
		if (!isShown) {
			yRotO = shownYaw;
			xRotO = shownPitch;
			isShown = true;
		}
	}

	public float noseYaw() {
		return entityData.get(NOSE_YAW);
	}

	public float nosePitch() {
		return entityData.get(NOSE_PITCH);
	}

	private void tickSteered(ServerLevel level) {
		if (!MissileControl.onMissileTick(level, this, steered, launchOrigin)) {
			burst(level);
			return;
		}
		Vec3 from = position();
		SteeredFlight synced = new SteeredFlight(Vectors.of(from), steered.nose(), steered.speed(), steered.pace(),
			steered.fuel());
		Vec3 ahead = from.add(synced.speed().x() * 2.0, synced.speed().y() * 2.0, synced.speed().z() * 2.0);
		updateTicket(level, new ChunkPos(Mth.floor(ahead.x) >> 4, Mth.floor(ahead.z) >> 4));
		Vec3 nextEstimate = from.add(synced.speed().x(), synced.speed().y(), synced.speed().z());
		if (!level.isLoaded(BlockPos.containing(nextEstimate))) {
			waitTicks++;
			if (waitTicks > MAX_WAIT_TICKS) {
				burst(level);
			}
			return;
		}
		waitTicks = 0;
		steered = synced.next(wantedWay, lever);
		Vec3 to = new Vec3(steered.place().x(), steered.place().y(), steered.place().z());
		BlockHitResult blockHit = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
			ClipContext.Fluid.NONE, this));
		Vec3 segmentEnd = blockHit.getType() != HitResult.Type.MISS ? blockHit.getLocation() : to;
		AABB box = getBoundingBox().expandTowards(segmentEnd.subtract(from)).inflate(1.0);
		EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(level, this, from, segmentEnd, box,
			this::canHitEntity);
		if (entityHit != null) {
			detonateSteered(level, entityHit.getLocation());
			return;
		}
		if (blockHit.getType() != HitResult.Type.MISS) {
			detonateSteered(level, blockHit.getLocation());
			return;
		}
		setPos(to);
		setDeltaMovement(steered.speed().x(), steered.speed().y(), steered.speed().z());
		applyOrientation(steered.nose());
		level.sendParticles(ParticleTypes.SMOKE, getX(), getY(), getZ(), 2, 0.05, 0.05, 0.05, 0.01);
	}

	private void detonateSteered(ServerLevel level, Vec3 at) {
		setPos(at);
		Blast blast = weapon != null ? weapon.blast().orElse(DEFAULT_STEERED_BLAST) : DEFAULT_STEERED_BLAST;
		if (mayHit(CivServer.get(level.getServer()).state(), at)) {
			Blasts.explode(level, at, blast, shooter());
		} else {
			level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, SMOKE, 0.6, 0.6, 0.6, 0.05);
			CraftSounds.explosion(level, at, BURST_POWER);
		}
		discard();
	}

	private void applyOrientation(Vec3d nose) {
		double horizontal = Math.hypot(nose.x(), nose.z());
		float yaw = (float) (Mth.atan2(-nose.x(), nose.z()) * Mth.RAD_TO_DEG);
		float pitch = (float) (-Mth.atan2(nose.y(), horizontal) * Mth.RAD_TO_DEG);
		setYRot(yaw);
		setXRot(pitch);
		entityData.set(NOSE_YAW, yaw);
		entityData.set(NOSE_PITCH, pitch);
	}

	private void updateTicket(ServerLevel level, ChunkPos target) {
		if (target.equals(ticketChunk)) {
			return;
		}
		if (ticketChunk != null) {
			level.getChunkSource().removeTicketWithRadius(TicketType.PORTAL, ticketChunk, TICKET_RADIUS);
		}
		level.getChunkSource().addTicketWithRadius(TicketType.PORTAL, target, TICKET_RADIUS);
		ticketChunk = target;
	}

	@Override
	public void remove(RemovalReason reason) {
		if (level() instanceof ServerLevel level) {
			if (ticketChunk != null) {
				level.getChunkSource().removeTicketWithRadius(TicketType.PORTAL, ticketChunk, TICKET_RADIUS);
				ticketChunk = null;
			}
			if (steered != null) {
				MissileControl.onMissileEnd(level, this);
			}
		}
		super.remove(reason);
	}

	private boolean leavesTheArea(ServerLevel level) {
		Vec3 next = position().add(getDeltaMovement());
		return !level.isPositionEntityTicking(BlockPos.containing(next));
	}

	private Optional<Craft> target(CivServer civ) {
		return Optional.ofNullable(targetId).flatMap(id -> Crew.craft(civ.state(), id));
	}

	private static Vec3d middle(CivServer civ, Craft craft) {
		return civ.craftBodies().body(craft.id)
			.map(body -> new Vec3d(body.getX(), body.getY() + body.shape().height() / 2, body.getZ()))
			.orElse(craft.motion.position());
	}

	boolean calculate(CivServer civ) {
		Optional<Craft> target = target(civ)
			.filter(craft -> flight.from(Vectors.of(position())).reaches(MissileFlight.straightOn(craft)));
		target.ifPresent(craft -> hurt(civ, craft));
		return target.isPresent();
	}

	private void hurt(CivServer civ, Craft craft) {
		AirFire.strike(civ.state(), CivilizationsMod.MILITARY.catalog(), craft, weapon,
			new SplittableRandom(level().getGameTime() * 31 + craft.id));
		civ.markDirty();
	}

	private void strike(ServerLevel level, CivServer civ, Craft craft) {
		boolean isInTheAir = craft.mission != null && craft.mission.manoeuvre().flies();
		if (isInTheAir) {
			hurt(civ, craft);
			burst(level);
			return;
		}
		civ.craftBodies().body(craft.id).ifPresent(body -> body.hurtServer(level,
			level.damageSources().thrown(this, shooter()), (float) weapon.damage()));
		explodeOrBurst(level, new EntityHitResult(this, position()));
	}

	private void explodeOrBurst(ServerLevel level, HitResult result) {
		if (flight.lost() || !mayHit(CivServer.get(level.getServer()).state(), result.getLocation())) {
			burst(level);
		} else {
			super.onHit(result);
		}
	}

	private boolean mayHit(CivWorldState state, Vec3 place) {
		return isFiredByAPlayer && Blasts.mayBreakInPeace(shooter()) || isAtWarHere(state, place);
	}

	private boolean isAtWarHere(CivWorldState state, Vec3 place) {
		return Villages.containing(state, Positions.toPos(BlockPos.containing(place)))
			.flatMap(village -> Kingdoms.of(state, village.id))
			.filter(owner -> !Wars.atWar(state, owner.id, kingdomId)).isEmpty();
	}

	private void burst(ServerLevel level) {
		level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY(), getZ(), SMOKE, 0.6, 0.6, 0.6, 0.05);
		CraftSounds.explosion(level, position(), BURST_POWER);
		discard();
	}

	private boolean isOfTheTarget(Entity entity) {
		CraftBody body = entity instanceof CraftBody craft ? craft : null;
		if (body == null && level() instanceof ServerLevel level) {
			return target(CivServer.get(level.getServer())).flatMap(craft ->
				CivServer.get(level.getServer()).craftBodies().body(craft.id))
				.filter(craft -> entity instanceof CraftPart part && part.isPartOf(craft)).isPresent();
		}
		return body != null && body.craftId().filter(id -> id.equals(targetId)).isPresent();
	}

	@Override
	protected boolean canHitEntity(Entity entity) {
		if (steered != null) {
			return entity != shooter() && super.canHitEntity(entity);
		}
		return (targetId == null || isOfTheTarget(entity)) && super.canHitEntity(entity);
	}

	@Override
	protected void onHit(HitResult result) {
		if (!(level() instanceof ServerLevel level) || flight == null) {
			return;
		}
		CivServer civ = CivServer.get(level.getServer());
		Optional<Craft> target = target(civ);
		if (result instanceof EntityHitResult && target.isPresent()) {
			if (flight.lost()) {
				return;
			}
			setPos(result.getLocation());
			strike(level, civ, target.get());
			return;
		}
		explodeOrBurst(level, result);
	}
}
