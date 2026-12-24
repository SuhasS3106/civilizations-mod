package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.citizen.CivEntities;
import io.github.suhass3106.civilizations.sim.military.craft.CraftControl;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.MotionCheck;
import io.github.suhass3106.civilizations.sim.military.craft.MotionGround;
import io.github.suhass3106.civilizations.sim.military.craft.MoveAllowance;
import io.github.suhass3106.civilizations.sim.military.craft.Movement;
import io.github.suhass3106.civilizations.sim.military.craft.MovementProfile;
import io.github.suhass3106.civilizations.sim.military.craft.SampleCraft;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Predicate;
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

public class CraftBody extends Entity {
	public static final int SNEAK_TICKS_TO_LEAVE = 20;
	private static final EntityDataAccessor<Integer> SAMPLE =
		SynchedEntityData.defineId(CraftBody.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> LENGTH =
		SynchedEntityData.defineId(CraftBody.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Float> SPEED =
		SynchedEntityData.defineId(CraftBody.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> ROLL =
		SynchedEntityData.defineId(CraftBody.class, EntityDataSerializers.FLOAT);
	private static final double STANDS_STILL = 0.05;
	private static final double ON_GROUND = 0.1;
	private static final double DEEPEST_IN_GROUND = 2;
	private static final double STEP_ASIDE = 0.8;

	public static Consumer<CraftBody> clientTick = body -> {
	};
	public static Predicate<CraftBody> drivenHere = body -> false;

	private final InterpolationHandler interpolation = new InterpolationHandler(this);
	private final List<CraftPart> parts = new ArrayList<>();
	private final MoveAllowance allowance = new MoveAllowance(Util.getMillis());
	private CraftMotion motion = CraftMotion.at(Vec3d.ZERO, 0);
	private int sneakTicks;
	private float roll;
	private float rollBefore;

	public CraftBody(EntityType<? extends CraftBody> type, Level level) {
		super(type, level);
		noPhysics = true;
	}

	public static Optional<CraftBody> spawn(ServerLevel level, SampleCraft sample, int length, CraftMotion start) {
		CraftBody body = CivEntities.CRAFT.create(level, EntitySpawnReason.COMMAND);
		if (body == null) {
			return Optional.empty();
		}
		body.entityData.set(SAMPLE, sample.ordinal());
		body.entityData.set(LENGTH, length);
		body.refreshDimensions();
		body.moveTo(start);
		level.addFreshEntity(body);
		for (int i = 0; i < sample.partCount(length); i++) {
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
		builder.define(SAMPLE, SampleCraft.TANK.ordinal());
		builder.define(LENGTH, SampleCraft.TANK.length());
		builder.define(SPEED, 0F);
		builder.define(ROLL, 0F);
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
		super.onSyncedDataUpdated(accessor);
		if (SAMPLE.equals(accessor)) {
			refreshDimensions();
		}
	}

	public SampleCraft sample() {
		return SampleCraft.values()[entityData.get(SAMPLE)];
	}

	public int length() {
		return entityData.get(LENGTH);
	}

	public MovementProfile profile() {
		return sample().profile(length());
	}

	public Movement movement() {
		return sample().movement(length());
	}

	public MotionGround ground() {
		return new LevelGround(level(), sample() == SampleCraft.AIRCRAFT ? level().getMinY() : getY());
	}

	public List<CraftPart> parts() {
		return List.copyOf(parts);
	}

	public Optional<ServerPlayer> driver() {
		return getFirstPassenger() instanceof ServerPlayer player ? Optional.of(player) : Optional.empty();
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
		motion = next;
		setPos(next.position().x(), next.position().y(), next.position().z());
		setYRot((float) next.yaw());
		setXRot((float) next.pitch());
		if (level().isClientSide()) {
			roll = (float) next.roll();
			return;
		}
		entityData.set(SPEED, (float) next.speed());
		entityData.set(ROLL, (float) next.roll());
		parts.forEach(part -> part.follow(this));
	}

	public boolean accept(CraftMotion next) {
		boolean possible = allowance.take(Util.getMillis())
			&& MotionCheck.accepts(motion, next, profile(), 1)
			&& !goesIntoTheGround(next);
		if (possible) {
			moveTo(next);
		}
		return possible;
	}

	private boolean goesIntoTheGround(CraftMotion next) {
		double depth = depth(next.position());
		return depth > DEEPEST_IN_GROUND && depth > depth(motion.position());
	}

	private double depth(Vec3d at) {
		return ground().height(at.x(), at.z()) - at.y();
	}

	public boolean isInTheAir() {
		return sample() == SampleCraft.AIRCRAFT && -depth(new Vec3d(getX(), getY(), getZ())) > ON_GROUND;
	}

	public boolean mayLeave() {
		boolean moves = isInTheAir() || Math.abs(motion.speed()) > STANDS_STILL;
		return sample() != SampleCraft.AIRCRAFT || !moves || sneakTicks >= SNEAK_TICKS_TO_LEAVE;
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide()) {
			rollBefore = roll;
			if (!drivenHere.test(this)) {
				interpolation.interpolate();
				roll = entityData.get(ROLL);
			}
			clientTick.accept(this);
			return;
		}
		Optional<ServerPlayer> driver = driver();
		sneakTicks = driver.filter(player -> player.getLastClientInput().shift()).isPresent() ? sneakTicks + 1 : 0;
		if (driver.isEmpty()) {
			rollOut();
		}
	}

	private void rollOut() {
		if (isInTheAir()) {
			discard();
			return;
		}
		boolean brake = sample() != SampleCraft.SHIP;
		CraftControl nobody = new CraftControl(0, 0, motion.yaw(), 0, brake);
		moveTo(movement().step(motion, nobody, profile(), ground()));
	}

	@Override
	public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
		if (!(player instanceof ServerPlayer serverPlayer) || hand != InteractionHand.MAIN_HAND) {
			return level().isClientSide() ? InteractionResult.SUCCESS : InteractionResult.PASS;
		}
		return CraftDriving.board(serverPlayer, this);
	}

	@Override
	protected void positionRider(Entity passenger, MoveFunction move) {
		move.accept(passenger, getX(), getY() + sample().seatHeight(), getZ());
		if (sample() != SampleCraft.AIRCRAFT) {
			float turn = Mth.wrapDegrees(getYRot() - yRotO);
			passenger.setYRot(passenger.getYRot() + turn);
			passenger.setYHeadRot(passenger.getYHeadRot() + turn);
		}
	}

	@Override
	public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
		double side = sample().width() / 2 + STEP_ASIDE;
		double radians = Math.toRadians(getYRot());
		double x = getX() - Math.cos(radians) * side;
		double z = getZ() - Math.sin(radians) * side;
		double height = ground().height(x, z);
		boolean canStepDown = sample() != SampleCraft.SHIP && Math.abs(height - getY()) <= DEEPEST_IN_GROUND;
		return canStepDown ? new Vec3(x, height, z) : new Vec3(getX(), getY() + sample().height(), getZ());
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
		return EntityDimensions.scalable((float) sample().width(), (float) sample().height());
	}

	@Override
	public void remove(RemovalReason reason) {
		super.remove(reason);
		parts.forEach(part -> part.discard());
	}

	@Override
	protected boolean canAddPassenger(Entity passenger) {
		return getPassengers().isEmpty();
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
		return false;
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
	}
}
