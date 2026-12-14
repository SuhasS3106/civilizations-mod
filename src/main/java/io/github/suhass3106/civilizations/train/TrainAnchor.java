package io.github.suhass3106.civilizations.train;

import io.github.suhass3106.civilizations.sim.rail.train.RiderMode;
import io.github.suhass3106.civilizations.sim.rail.train.RiderSpot;
import java.util.function.Consumer;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public class TrainAnchor extends Entity {
	private static final EntityDataAccessor<Integer> TRAIN_ID =
		SynchedEntityData.defineId(TrainAnchor.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> CAR_INDEX =
		SynchedEntityData.defineId(TrainAnchor.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Float> LOCAL_X =
		SynchedEntityData.defineId(TrainAnchor.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> LOCAL_Z =
		SynchedEntityData.defineId(TrainAnchor.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Integer> MODE =
		SynchedEntityData.defineId(TrainAnchor.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> SEAT =
		SynchedEntityData.defineId(TrainAnchor.class, EntityDataSerializers.INT);

	public static Consumer<TrainAnchor> clientTick = anchor -> {
	};

	private final InterpolationHandler interpolation = new InterpolationHandler(this);
	private Vec3 dismountAt;

	public TrainAnchor(EntityType<? extends TrainAnchor> type, Level level) {
		super(type, level);
		noPhysics = true;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(TRAIN_ID, -1);
		builder.define(CAR_INDEX, 0);
		builder.define(LOCAL_X, 0F);
		builder.define(LOCAL_Z, 0F);
		builder.define(MODE, RiderMode.WALKING.ordinal());
		builder.define(SEAT, RiderSpot.NO_SEAT);
	}

	public void show(RiderSpot spot) {
		entityData.set(TRAIN_ID, spot.trainId());
		entityData.set(CAR_INDEX, spot.carIndex());
		entityData.set(LOCAL_X, (float) spot.localX());
		entityData.set(LOCAL_Z, (float) spot.localZ());
		entityData.set(MODE, spot.mode().ordinal());
		entityData.set(SEAT, spot.seat());
	}

	public RiderSpot spot() {
		return new RiderSpot(entityData.get(TRAIN_ID), entityData.get(CAR_INDEX), entityData.get(LOCAL_X),
			entityData.get(LOCAL_Z), RiderMode.values()[entityData.get(MODE)], entityData.get(SEAT));
	}

	public void dismountAt(Vec3 location) {
		this.dismountAt = location;
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide()) {
			interpolation.interpolate();
			clientTick.accept(this);
		} else if (!isVehicle()) {
			discard();
		}
	}

	@Override
	protected void positionRider(Entity passenger, MoveFunction move) {
		move.accept(passenger, getX(), getY(), getZ());
		float turn = getYRot() - yRotO;
		passenger.setYRot(passenger.getYRot() + turn);
		passenger.setYHeadRot(passenger.getYHeadRot() + turn);
	}

	@Override
	public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
		return dismountAt != null ? dismountAt : super.getDismountLocationForPassenger(passenger);
	}

	@Override
	public InterpolationHandler getInterpolation() {
		return interpolation;
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	@Override
	public boolean isPickable() {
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
