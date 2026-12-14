package io.github.suhass3106.civilizations.train;

import io.github.suhass3106.civilizations.sim.rail.train.CarKind;
import io.github.suhass3106.civilizations.sim.rail.train.TrainPhase;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import io.github.suhass3106.civilizations.world.CivServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class TrainEntity extends Entity {
	public enum State {
		IDLE,
		WALK,
		RUN,
		BELL;

		public static State fromOrdinal(int ordinal) {
			State[] values = values();
			return ordinal >= 0 && ordinal < values.length ? values[ordinal] : IDLE;
		}

		public static State of(TrainPhase phase) {
			return switch (phase) {
				case DOCKED -> IDLE;
				case DEPARTING, ARRIVING -> BELL;
				case ACCELERATING, BRAKING -> WALK;
				case CRUISING -> RUN;
			};
		}
	}

	private static final EntityDataAccessor<Integer> ANIMATION_STATE =
		SynchedEntityData.defineId(TrainEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> TRAIN_ID =
		SynchedEntityData.defineId(TrainEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> CAR_INDEX =
		SynchedEntityData.defineId(TrainEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> CAR_KIND =
		SynchedEntityData.defineId(TrainEntity.class, EntityDataSerializers.INT);

	public final AnimationState idleAnimationState = new AnimationState();
	public final AnimationState walkAnimationState = new AnimationState();
	public final AnimationState runAnimationState = new AnimationState();
	public final AnimationState bellAnimationState = new AnimationState();

	private final InterpolationHandler interpolation = new InterpolationHandler(this);

	public TrainEntity(EntityType<? extends TrainEntity> type, Level level) {
		super(type, level);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(ANIMATION_STATE, State.IDLE.ordinal());
		builder.define(TRAIN_ID, -1);
		builder.define(CAR_INDEX, 0);
		builder.define(CAR_KIND, CarKind.LOCOMOTIVE.ordinal());
	}

	public void bind(int trainId, int carIndex, CarKind kind) {
		entityData.set(TRAIN_ID, trainId);
		entityData.set(CAR_INDEX, carIndex);
		entityData.set(CAR_KIND, kind.ordinal());
	}

	public int trainId() {
		return entityData.get(TRAIN_ID);
	}

	public int carIndex() {
		return entityData.get(CAR_INDEX);
	}

	public CarKind kind() {
		return CarKind.values()[entityData.get(CAR_KIND)];
	}

	public State animationState() {
		return State.fromOrdinal(entityData.get(ANIMATION_STATE));
	}

	public void showPhase(TrainPhase phase) {
		entityData.set(ANIMATION_STATE, State.of(phase).ordinal());
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide()) {
			interpolation.interpolate();
			State current = animationState();
			idleAnimationState.animateWhen(current == State.IDLE, tickCount);
			walkAnimationState.animateWhen(current == State.WALK, tickCount);
			runAnimationState.animateWhen(current == State.RUN, tickCount);
			bellAnimationState.animateWhen(current == State.BELL, tickCount);
		}
	}

	@Override
	public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
		if (!(player instanceof ServerPlayer serverPlayer) || hand != InteractionHand.MAIN_HAND) {
			return level().isClientSide() ? InteractionResult.SUCCESS : InteractionResult.PASS;
		}
		return CivServer.find(serverPlayer.level().getServer())
			.map(civ -> civ.trainBodies().riders().interact(serverPlayer, this, civ))
			.orElse(InteractionResult.PASS);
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
