package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.citizen.CivEntities;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.craft.CraftParts;
import io.github.suhass3106.civilizations.sim.military.craft.PartHealth;
import io.github.suhass3106.civilizations.sim.military.craft.PlaceHistory;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.military.Roles;
import io.github.suhass3106.civilizations.sim.military.craft.Crew;
import io.github.suhass3106.civilizations.sim.military.craft.DiveMovement;
import io.github.suhass3106.civilizations.sim.military.craft.SeaSight;
import io.github.suhass3106.civilizations.sim.military.craft.Suspension;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.sim.military.craft.CraftControl;
import io.github.suhass3106.civilizations.sim.military.craft.CraftKind;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMoves;
import io.github.suhass3106.civilizations.sim.military.craft.CraftShape;
import io.github.suhass3106.civilizations.sim.military.craft.DeckGround;
import io.github.suhass3106.civilizations.sim.military.craft.DeckSpot;
import io.github.suhass3106.civilizations.sim.military.craft.EmptyFlight;
import io.github.suhass3106.civilizations.sim.military.craft.ExhaustFlame;
import io.github.suhass3106.civilizations.sim.military.craft.HullBoxes;
import io.github.suhass3106.civilizations.sim.military.craft.MotionCheck;
import io.github.suhass3106.civilizations.sim.military.craft.MotionGround;
import io.github.suhass3106.civilizations.sim.military.craft.MoveAllowance;
import io.github.suhass3106.civilizations.sim.military.craft.Movement;
import io.github.suhass3106.civilizations.sim.military.craft.MovementProfile;
import io.github.suhass3106.civilizations.sim.military.craft.PilotCheck;
import io.github.suhass3106.civilizations.sim.military.craft.PilotCrash;
import io.github.suhass3106.civilizations.sim.military.craft.PilotLimits;
import io.github.suhass3106.civilizations.sim.military.craft.PilotMovement;
import io.github.suhass3106.civilizations.sim.military.craft.RailMovement;
import io.github.suhass3106.civilizations.sim.military.craft.Ramming.Mover;
import io.github.suhass3106.civilizations.sim.military.craft.RotorCheck;
import io.github.suhass3106.civilizations.sim.military.craft.SampleCraft;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.train.CraftSections.Red;
import io.github.suhass3106.civilizations.world.Vectors;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;

public class CraftBody extends Entity {
	private static final int SNEAK_TICKS_TO_LEAVE = 20;
	public static final byte ATTACK_EVENT = 70;
	public static final int ATTACK_TICKS = 60;
	private static final EntityDataAccessor<CraftShape> SHAPE =
		SynchedEntityData.defineId(CraftBody.class, CraftShapes.SERIALIZER);
	private static final EntityDataAccessor<Float> SPEED =
		SynchedEntityData.defineId(CraftBody.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> ROLL =
		SynchedEntityData.defineId(CraftBody.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> SPEED_FACTOR =
		SynchedEntityData.defineId(CraftBody.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> FUEL_PERCENT =
		SynchedEntityData.defineId(CraftBody.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> AIM_YAW =
		SynchedEntityData.defineId(CraftBody.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> AIM_PITCH =
		SynchedEntityData.defineId(CraftBody.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Quaternionfc> ROTATION =
		SynchedEntityData.defineId(CraftBody.class, EntityDataSerializers.QUATERNION);
	private static final EntityDataAccessor<Boolean> BOOSTS =
		SynchedEntityData.defineId(CraftBody.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<String> SEAT_IDS =
		SynchedEntityData.defineId(CraftBody.class, EntityDataSerializers.STRING);
	private static final EntityDataAccessor<Float> BODY_HEALTH =
		SynchedEntityData.defineId(CraftBody.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> ENGINE_HEALTH =
		SynchedEntityData.defineId(CraftBody.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> WEAPON_HEALTH =
		SynchedEntityData.defineId(CraftBody.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Boolean> RED_AHEAD =
		SynchedEntityData.defineId(CraftBody.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> RED_BEHIND =
		SynchedEntityData.defineId(CraftBody.class, EntityDataSerializers.BOOLEAN);
	private static final float NO_SUCH_PART = -1;
	private static final float ROTATION_SHARE = 0.5F;
	private static final double FLAME_CHANGE = 0.25;
	private static final double STANDS_STILL = 0.05;
	private static final double ON_GROUND = 0.1;
	private static final double DEEPEST_IN_GROUND = 2;
	private static final double STEP_ASIDE = 0.8;
	private static final double MOVES = 0.01;
	private static final double RUNS = 0.2;
	private static final double SHORE_REACH = 3;
	private static final double SHORE_DEPTH = 1;
	private static final int SMOKE_TICKS = 4;
	private static final int TICKS_TO_PART = 10;
	private static final double FASTEST_HIT = 1.5;
	private static final double SMOKE_SPREAD = 0.3;
	private static final double SMOKE_HEIGHT = 0.8;
	private static final double SMOKE_RISE = 0.06;

	public static Consumer<CraftBody> clientTick = body -> {
	};
	public static Predicate<CraftBody> drivenHere = body -> false;

	public final AnimationState idleAnimationState = new AnimationState();
	public final AnimationState walkAnimationState = new AnimationState();
	public final AnimationState runAnimationState = new AnimationState();
	public final AnimationState attackAnimationState = new AnimationState();
	private final InterpolationHandler interpolation = new InterpolationHandler(this);
	private final List<CraftPart> parts = new ArrayList<>();
	private final PlaceHistory places = new PlaceHistory();
	private final Map<Integer, Long> touched = new HashMap<>();
	private final CraftMoves moves = new CraftMoves();
	private final Suspension suspension = new Suspension();
	private final MoveAllowance allowance = new MoveAllowance(Util.getMillis());
	private CraftMotion motion = CraftMotion.at(Vec3d.ZERO, 0);
	private Movement movement;
	private EmptyFlight emptyFlight;
	private Vec3d drift = Vec3d.ZERO;
	private int sneakTicks;
	private float roll;
	private float rollBefore;
	private Quaternionf rotation;
	private Quaternionf rotationBefore;
	private double boostedWay;
	private double throttle;
	private ExhaustFlame flame = ExhaustFlame.NONE;
	private ExhaustFlame flameBefore = ExhaustFlame.NONE;
	private int attackTicks;
	private final GunCrew gunCrew = new GunCrew(this);
	private final CraftSeats seats = new CraftSeats(this);
	private Integer craftId;

	public CraftBody(EntityType<? extends CraftBody> type, Level level) {
		super(type, level);
		noPhysics = true;
	}

	public static Optional<CraftBody> spawn(ServerLevel level, CraftShape shape, CraftMotion start) {
		return spawn(level, shape, start, null);
	}

	static Optional<CraftBody> spawn(ServerLevel level, CraftShape shape, CraftMotion start, Integer craftId) {
		CraftBody body = CivEntities.CRAFT.create(level, EntitySpawnReason.COMMAND);
		if (body == null) {
			return Optional.empty();
		}
		body.craftId = craftId;
		body.entityData.set(SHAPE, shape);
		body.refreshDimensions();
		body.moveTo(start);
		level.addFreshEntity(body);
		for (int i = 0; i < shape.partCount(); i++) {
			CraftPart part = CivEntities.CRAFT_PART.create(level, EntitySpawnReason.COMMAND);
			if (part != null) {
				part.bind(body, i);
				body.parts.add(part);
				part.follow(body);
				level.addFreshEntity(part);
			}
		}
		return Optional.of(body);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(SHAPE, SampleCraft.TANK.shape());
		builder.define(SPEED, 0F);
		builder.define(ROLL, 0F);
		builder.define(SPEED_FACTOR, 1F);
		builder.define(FUEL_PERCENT, 1F);
		builder.define(AIM_YAW, 0F);
		builder.define(AIM_PITCH, 0F);
		builder.define(ROTATION, new Quaternionf());
		builder.define(BOOSTS, false);
		builder.define(SEAT_IDS, "");
		builder.define(BODY_HEALTH, NO_SUCH_PART);
		builder.define(ENGINE_HEALTH, NO_SUCH_PART);
		builder.define(WEAPON_HEALTH, NO_SUCH_PART);
		builder.define(RED_AHEAD, false);
		builder.define(RED_BEHIND, false);
	}

	void showSignals(Red red) {
		entityData.set(RED_AHEAD, red.ahead());
		entityData.set(RED_BEHIND, red.behind());
	}

	public Red signals() {
		return new Red(entityData.get(RED_AHEAD), entityData.get(RED_BEHIND));
	}

	void showHealth(UnitType type, Craft craft) {
		entityData.set(BODY_HEALTH, health(type, craft, CraftParts.body(type)));
		entityData.set(ENGINE_HEALTH, health(type, craft, CraftParts.ENGINE));
		entityData.set(WEAPON_HEALTH, health(type, craft, CraftParts.WEAPON));
	}

	private static float health(UnitType type, Craft craft, String part) {
		return type.parts().containsKey(part) ? (float) CraftParts.health(craft, part) : NO_SUCH_PART;
	}

	public PartHealth partHealth() {
		return new PartHealth(entityData.get(BODY_HEALTH), entityData.get(ENGINE_HEALTH), entityData.get(WEAPON_HEALTH));
	}

	public boolean hurtByBullet(ServerLevel level, ServerPlayer shooter, Vec3 way, double damage) {
		return CraftHits.bullet(level, this, shooter, way, damage);
	}

	public Optional<Vec3> hitSeenBy(ServerPlayer shooter, Vec3 from, Vec3 to) {
		if (shooter.getRootVehicle() == this || CraftCollision.standsOn(this, shooter)
				|| shooter.getVehicle() instanceof DeckAnchor deck && deck.craft().filter(ship -> ship == this).isPresent()) {
			return Optional.empty();
		}
		Vec3 shift = places.isEmpty() ? Vec3.ZERO
			: Vectors.of(places.before(PlaceHistory.ticksBehind(shooter.connection.latency()))).subtract(position());
		return Stream.concat(Stream.of(getBoundingBox()), parts.stream().map(Entity::getBoundingBox))
			.map(box -> box.move(shift))
			.flatMap(box -> box.contains(from) ? Stream.of(from) : box.clip(from, to).stream())
			.min(Comparator.comparingDouble(from::distanceToSqr));
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
		super.onSyncedDataUpdated(accessor);
		if (SHAPE.equals(accessor)) {
			movement = null;
			refreshDimensions();
		}
	}

	public Optional<Integer> craftId() {
		return Optional.ofNullable(craftId);
	}

	public CraftShape shape() {
		return entityData.get(SHAPE);
	}

	public CraftKind kind() {
		return shape().kind();
	}

	public int length() {
		return shape().length();
	}

	public MovementProfile profile() {
		float factor = speedFactor();
		return factor < 1F ? shape().profile().scaled(factor) : shape().profile();
	}

	public PilotLimits pilotLimits() {
		return PilotLimits.of(shape(), speedFactor(), fuelPercent() > 0);
	}

	public float speedFactor() {
		return entityData.get(SPEED_FACTOR);
	}

	public float fuelPercent() {
		return entityData.get(FUEL_PERCENT);
	}

	public void setFuel(float speedFactor, float fuelPercent) {
		if (!level().isClientSide()) {
			entityData.set(SPEED_FACTOR, Math.clamp(speedFactor, 0F, 1F));
			entityData.set(FUEL_PERCENT, Math.clamp(fuelPercent, 0F, 1F));
		}
	}

	public Movement movement() {
		if (movement == null) {
			movement = shape().movement();
		}
		return movement;
	}

	public MotionGround ground() {
		LevelGround base = new LevelGround(level(), kind().flies() ? level().getMinY() : getY());
		if (!kind().flies()) {
			return base;
		}
		List<DeckGround.Deck> decks = level().getEntitiesOfClass(CraftBody.class, getBoundingBox().inflate(100),
			other -> other != this && other.isAlive() && other.shape().deck().isPresent()).stream()
			.map(other -> new DeckGround.Deck(other.craftId().orElse(other.getId()), other.shape(), other.motion()))
			.toList();
		return decks.isEmpty() ? base : new DeckGround(base, decks, getY());
	}

	public boolean turnsToTheLook() {
		return kind() == CraftKind.TRACK && GunPlaces.turnsWithTheBody(shape().model());
	}

	GunCrew gunCrew() {
		return gunCrew;
	}

	void showTheAim(double yaw, double pitchAboveRest) {
		entityData.set(AIM_YAW, (float) yaw);
		entityData.set(AIM_PITCH, (float) pitchAboveRest);
	}

	public void showAttack() {
		level().broadcastEntityEvent(this, ATTACK_EVENT);
	}

	@Override
	public void handleEntityEvent(byte event) {
		if (event == ATTACK_EVENT) {
			attackTicks = ATTACK_TICKS;
			attackAnimationState.start(tickCount);
			if (kind().isOnLand()) {
				suspension.fire();
			}
		} else {
			super.handleEntityEvent(event);
		}
	}

	private void animate() {
		attackTicks = Math.max(0, attackTicks - 1);
		if (attackTicks == 0) {
			attackAnimationState.stop();
		}
		double speed = Math.abs(entityData.get(SPEED));
		boolean attacks = attackTicks > 0;
		idleAnimationState.animateWhen(!attacks && speed < MOVES, tickCount);
		walkAnimationState.animateWhen(!attacks && speed >= MOVES && speed < RUNS, tickCount);
		runAnimationState.animateWhen(!attacks && speed >= RUNS, tickCount);
		moves.tick(step(speed));
		if (kind().isOnLand()) {
			suspension.tick(entityData.get(SPEED), profile(), shape().weight().lean());
		}
		if (isDamaged() && tickCount % SMOKE_TICKS == 0) {
			level().addParticle(ParticleTypes.LARGE_SMOKE, getRandomX(SMOKE_SPREAD), getY(SMOKE_HEIGHT),
				getRandomZ(SMOKE_SPREAD), 0, SMOKE_RISE, 0);
		}
		flameBefore = flame;
		double share = speedShare();
		flame = flame.towards(ExhaustFlame.of(engineRuns(), drivenHere.test(this) ? throttle : share, share, boosts()),
			FLAME_CHANGE);
	}

	public ExhaustFlame flame(float partialTick) {
		return flameBefore.towards(flame, partialTick);
	}

	public void showTheThrottle(double newThrottle) {
		throttle = newThrottle;
	}

	public boolean boosts() {
		return entityData.get(BOOSTS);
	}

	public double speedShare() {
		double fastest = boosts() ? pilotLimits().boostSpeed() : shape().speed();
		return Math.abs(entityData.get(SPEED)) / fastest;
	}

	public boolean engineRuns() {
		return fuelPercent() > 0
			&& (getFirstPassenger() != null || Math.abs(entityData.get(SPEED)) >= MOVES || isInTheAir());
	}

	public Quaternionf rotation(float partialTick) {
		if (rotation == null) {
			return new Quaternionf(entityData.get(ROTATION));
		}
		return new Quaternionf(rotationBefore).slerp(rotation, partialTick);
	}

	private void rotate() {
		if (rotation == null) {
			rotation = new Quaternionf(entityData.get(ROTATION));
		}
		rotationBefore = new Quaternionf(rotation);
		if (!drivenHere.test(this)) {
			rotation.slerp(entityData.get(ROTATION), ROTATION_SHARE);
		}
	}

	private CraftMoves.Step step(double speed) {
		Vec3d ahead = new DeckSpot(1, 0).world(Vec3d.ZERO, getYRot(), 0);
		double travelled = (getX() - xo) * ahead.x() + (getZ() - zo) * ahead.z();
		double turn = Mth.wrapDegrees(getYRot() - yRotO) / shape().turnDegrees();
		double altitude = kind().flies() ? -depth(new Vec3d(getX(), getY(), getZ())) : 0;
		return new CraftMoves.Step(travelled, Math.clamp(turn, -1, 1), altitude, power(speed),
			entityData.get(AIM_YAW), entityData.get(AIM_PITCH), speed < MOVES && isAtShore(ahead));
	}

	private double power(double speed) {
		if (!kind().flies()) {
			return Math.min(1, speed / shape().speed());
		}
		return engineRuns() ? 1 : 0;
	}

	private boolean isAtShore(Vec3d ahead) {
		double bow = length() / 2.0 + SHORE_REACH;
		return kind() == CraftKind.HULL
			&& ground().waterDepth(getX() + ahead.x() * bow, getZ() + ahead.z() * bow) <= SHORE_DEPTH;
	}

	private boolean isDamaged() {
		return speedFactor() < 1 && fuelPercent() > 0;
	}

	public CraftMoves.View moves(float partialTick) {
		return moves.view(partialTick);
	}

	public Suspension.View suspension(float partialTick) {
		return suspension.view(partialTick);
	}

	public float attackAge(float partialTick) {
		return attackTicks > 0 ? ATTACK_TICKS - attackTicks + partialTick : ATTACK_TICKS;
	}

	public List<CraftPart> parts() {
		return List.copyOf(parts);
	}

	public CraftSeats seats() {
		return seats;
	}

	String seatIds() {
		return entityData.get(SEAT_IDS);
	}

	void setSeatIds(String ids) {
		entityData.set(SEAT_IDS, ids);
	}

	public boolean isDriver(Entity entity) {
		return entity != null && seats.driver() == entity;
	}

	public static Optional<ServerPlayer> playerBehind(Entity attacker) {
		return switch (attacker) {
			case ServerPlayer player -> Optional.of(player);
			case CraftBody body -> body.driver();
			case null, default -> Optional.empty();
		};
	}

	public Optional<ServerPlayer> driver() {
		return seats.driver() instanceof ServerPlayer player ? Optional.of(player) : Optional.empty();
	}

	public CraftMotion motion() {
		return level().isClientSide()
			? new CraftMotion(new Vec3d(getX(), getY(), getZ()), getYRot(), getXRot(), entityData.get(ROLL),
				entityData.get(SPEED))
			: motion;
	}

	public float roll(float partialTick) {
		return Mth.lerp(partialTick, rollBefore, roll);
	}

	public void moveTo(CraftMotion next) {
		CraftMotion before = CraftCollision.placement(this);
		motion = next;
		setPos(next.position().x(), next.position().y(), next.position().z());
		setYRot((float) next.yaw());
		setXRot((float) next.pitch());
		if (level().isClientSide()) {
			roll = (float) next.roll();
			rotation = CraftRotation.of(next);
			return;
		}
		if (kind().hasAPilot()) {
			entityData.set(ROTATION, CraftRotation.of(next));
		}
		entityData.set(SPEED, (float) next.speed());
		entityData.set(ROLL, (float) next.roll());
		parts.forEach(part -> part.follow(this));
		CraftCollision.carry(this, before);
	}

	public boolean accept(CraftMotion next, boolean boosts) {
		boolean possible = allowance.take(Util.getMillis())
			&& isPossible(next, boosts)
			&& !goesIntoTheGround(next);
		if (possible) {
			CraftMotion before = motion;
			Vec3d lastWay = drift;
			drift = next.position().subtract(motion.position());
			moveTo(next);
			showBoost(boosts);
			if (kind().hasAPilot() && driver().isPresent() && level() instanceof ServerLevel server) {
				crash(server, PilotCrash.impact(kind(), before, lastWay, next, ground()));
			}
		}
		return possible;
	}

	private void crash(ServerLevel server, double impact) {
		Rams.check(server, this);
		if (!isRemoved()) {
			Crash.withAPilot(server, this, impact);
		}
	}

	Mover mover() {
		Vec3d velocity = places.velocityBeforeNow();
		double fastest = Math.max(shape().speed(), shape().handling().boostSpeed()) * FASTEST_HIT;
		return new Mover(shape(), motion,
			velocity.length() > fastest ? velocity.normalize().scale(fastest) : velocity);
	}

	boolean startsToTouch(CraftBody other) {
		other.touched.put(getId(), level().getGameTime());
		return startsToTouch((Entity) other);
	}

	boolean startsToTouch(Entity other) {
		long now = level().getGameTime();
		touched.values().removeIf(tick -> now - tick > TICKS_TO_PART);
		return touched.put(other.getId(), now) == null;
	}

	private boolean isPossible(CraftMotion next, boolean boosts) {
		return switch (kind()) {
			case WING -> PilotCheck.accepts(motion, next, pilotLimits(), boosts, !isInTheAir(), PilotMovement.onCatapult(motion.position(), ground()));
			case HOVER -> RotorCheck.accepts(motion, next, pilotLimits());
			default -> MotionCheck.accepts(motion, next, profile(), 1);
		};
	}

	private void showBoost(boolean boosts) {
		boolean works = boosts && kind() == CraftKind.WING && pilotLimits().canBoost();
		entityData.set(BOOSTS, works);
		boostedWay += works ? motion.speed() : 0;
	}

	double takeBoostedWay() {
		double way = boostedWay;
		boostedWay = 0;
		return way;
	}

	private boolean goesIntoTheGround(CraftMotion next) {
		if (kind() == CraftKind.RAIL) {
			return !next.position().equals(motion.position())
				&& ground().rails().nearest(next.position(), RailMovement.REACH).isEmpty();
		}
		double depth = depth(next.position());
		return depth > DEEPEST_IN_GROUND && depth > depth(motion.position());
	}

	private double depth(Vec3d at) {
		return ground().height(at.x(), at.z()) - at.y();
	}

	public boolean isInTheAir() {
		return kind().flies() && -depth(new Vec3d(getX(), getY(), getZ())) > ON_GROUND;
	}

	public boolean mayLeave() {
		if (kind().hasAPilot()) {
			return false;
		}
		boolean moves = isInTheAir() || Math.abs(motion.speed()) > STANDS_STILL;
		return !kind().flies() || !moves || sneakTicks >= SNEAK_TICKS_TO_LEAVE;
	}

	@Override
	public void tick() {
		super.tick();
		CraftCollision.know(this);
		if (level().isClientSide()) {
			CraftMotion before = CraftCollision.placement(this);
			rollBefore = roll;
			rotate();
			if (!drivenHere.test(this)) {
				interpolation.interpolate();
				roll = entityData.get(ROLL);
			}
			clientTick.accept(this);
			CraftCollision.carry(this, before);
			animate();
			return;
		}
		places.add(new Vec3d(getX(), getY(), getZ()));
		Optional<ServerPlayer> driver = driver();
		sneakTicks = driver.filter(player -> player.getLastClientInput().shift()).isPresent() ? sneakTicks + 1 : 0;
		if (driver.isEmpty()) {
			entityData.set(BOOSTS, false);
		} else {
			emptyFlight = null;
		}
		if (driver.isEmpty() && craftId == null) {
			rollOut();
		}
		Crush.under((ServerLevel) level(), this);
		Rams.check((ServerLevel) level(), this);
	}

	double flyEmpty() {
		if (emptyFlight == null) {
			emptyFlight = new EmptyFlight(kind() == CraftKind.WING ? motion.velocity() : drift);
			drift = Vec3d.ZERO;
		}
		EmptyFlight.Step step = emptyFlight.step(motion, shape(), ground());
		if (step.motion().equals(motion)) {
			emptyFlight = null;
		} else {
			moveTo(step.motion());
		}
		return step.impact();
	}

	boolean fliesEmpty() {
		return emptyFlight != null;
	}

	private void rollOut() {
		if (kind().hasAPilot()) {
			Crash.into((ServerLevel) level(), this, flyEmpty());
			return;
		}
		if (isInTheAir()) {
			discard();
			return;
		}
		boolean brake = kind() != CraftKind.HULL;
		CraftControl nobody = new CraftControl(0, 0, motion.yaw(), 0, brake);
		moveTo(CraftCollision.apart(this, motion, movement().step(motion, nobody, profile(), ground())));
	}

	@Override
	public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
		if (!(player instanceof ServerPlayer serverPlayer) || hand != InteractionHand.MAIN_HAND) {
			return level().isClientSide() ? InteractionResult.SUCCESS : InteractionResult.PASS;
		}
		if (DroneControl.isDrone(this)) {
			return DroneControl.start(serverPlayer, this) ? InteractionResult.SUCCESS : InteractionResult.FAIL;
		}
		return CraftDriving.board(serverPlayer, this);
	}

	@Override
	protected void positionRider(Entity passenger, MoveFunction move) {
		Vec3d origin = new Vec3d(getX(), getY(), getZ());
		Vec3d seat = seats.seatOf(passenger)
			.flatMap(role -> SeatPlaces.of(shape().model(), role))
			.map(place -> new DeckSpot(place.place().z(), place.place().x()).world(origin, getYRot(), place.place().y()))
			.orElseGet(() -> shape().seat(origin, getYRot()));
		move.accept(passenger, seat.x(), seat.y(), seat.z());
		if (!kind().flies() && !turnsToTheLook()) {
			float turn = Mth.wrapDegrees(getYRot() - yRotO);
			passenger.setYRot(passenger.getYRot() + turn);
			passenger.setYHeadRot(passenger.getYHeadRot() + turn);
		}
	}

	@Override
	public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
		if (kind() == CraftKind.HULL) {
			return freeDeckPlace(passenger);
		}
		int index = Math.max(0, getPassengers().indexOf(passenger));
		double side = shape().width() / 2 + STEP_ASIDE;
		double radians = Math.toRadians(getYRot());
		double shift = (index % 2 == 0 ? 1 : -1) * side;
		double along = (index / 2) * STEP_ASIDE;
		double x = getX() - Math.cos(radians) * shift - Math.sin(radians) * along;
		double z = getZ() - Math.sin(radians) * shift + Math.cos(radians) * along;
		double height = ground().height(x, z);
		boolean canStepDown = Math.abs(height - getY()) <= DEEPEST_IN_GROUND;
		return canStepDown ? new Vec3(x, height, z) : new Vec3(getX(), getY() + HullBoxes.top(shape()), getZ());
	}

	private Vec3 freeDeckPlace(LivingEntity passenger) {
		Vec3d hull = new Vec3d(getX(), getY(), getZ());
		DeckSpot seat = DeckSpot.at(new Vec3d(passenger.getX(), passenger.getY(), passenger.getZ()), hull, getYRot());
		Vec3d place = HullBoxes.freeSpot(shape(), seat).world(hull, getYRot(), HullBoxes.top(shape()));
		return new Vec3(place.x(), place.y(), place.z());
	}

	@Override
	protected boolean isLocalClientAuthoritative() {
		return drivenHere.test(this);
	}

	@Override
	public InterpolationHandler getInterpolation() {
		return interpolation;
	}

	@Override
	public EntityDimensions getDimensions(Pose pose) {
		return EntityDimensions.scalable((float) shape().boxWidth(), (float) shape().boxHeight());
	}

	@Override
	public void remove(RemovalReason reason) {
		super.remove(reason);
		CraftCollision.forget(this);
		parts.forEach(part -> part.discard());
	}

	@Override
	protected boolean canAddPassenger(Entity passenger) {
		return getPassengers().size() < seats.capacity();
	}

	@Override
	protected void removePassenger(Entity passenger) {
		super.removePassenger(passenger);
		seats.remove(passenger);
		if (passenger instanceof ServerPlayer player && level() instanceof ServerLevel serverLevel) {
			SeatChanges.drop(player.getUUID());
			SeatChanges.sync(serverLevel, CivServer.get(serverLevel.getServer()), this);
		}
	}

	@Override
	public boolean broadcastToPlayer(ServerPlayer player) {
		if (craftId == null || !(level() instanceof ServerLevel serverLevel)) {
			return true;
		}
		CivServer civ = CivServer.get(serverLevel.getServer());
		var craft = Crew.craft(civ.state(), craftId);
		if (craft.isEmpty() || !DiveMovement.isSubmerged(civ.state(), CivilizationsMod.MILITARY.catalog(), craft.get())) {
			return true;
		}
		PlayerRef ref = new PlayerRef(player.getUUID());
		return Roles.kingdomOf(civ.state(), ref).map(k -> SeaSight.sees(civ.state(), CivilizationsMod.MILITARY.catalog(), k.id, craft.get()))
			.orElse(false);
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	@Override
	public boolean isPickable() {
		return !isRemoved();
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		return craftId != null && CraftHits.hurt(level, this, source, amount);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
	}
}
