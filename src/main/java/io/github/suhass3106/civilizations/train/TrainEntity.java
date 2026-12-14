package io.github.suhass3106.civilizations.train;

import java.util.Locale;
import java.util.Optional;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class TrainEntity extends PathfinderMob {
	public enum State {
		IDLE,
		WALK,
		RUN,
		BELL;

		public static State fromOrdinal(int ordinal) {
			State[] values = values();
			return ordinal >= 0 && ordinal < values.length ? values[ordinal] : IDLE;
		}

		public static Optional<State> byName(String name) {
			if (name == null) {
				return Optional.empty();
			}
			try {
				return Optional.of(valueOf(name.toUpperCase(Locale.ROOT)));
			} catch (IllegalArgumentException ignored) {
				return Optional.empty();
			}
		}
	}

	private static final double WALK_SPEED_THRESHOLD_SQR = 0.0001;
	private static final double RUN_SPEED_THRESHOLD_SQR = 0.0144;
	private static final EntityDataAccessor<Integer> ANIMATION_STATE =
		SynchedEntityData.defineId(TrainEntity.class, EntityDataSerializers.INT);

	public final AnimationState idleAnimationState = new AnimationState();
	public final AnimationState walkAnimationState = new AnimationState();
	public final AnimationState runAnimationState = new AnimationState();
	public final AnimationState bellAnimationState = new AnimationState();

	private boolean manualState;

	public TrainEntity(EntityType<? extends PathfinderMob> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes()
			.add(Attributes.MAX_HEALTH, 100.0)
			.add(Attributes.MOVEMENT_SPEED, 0.25)
			.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(ANIMATION_STATE, State.IDLE.ordinal());
	}

	public State animationState() {
		return State.fromOrdinal(entityData.get(ANIMATION_STATE));
	}

	public boolean hasManualAnimationOverride() {
		return manualState;
	}

	public void forceAnimationState(State state) {
		if (!level().isClientSide()) {
			manualState = true;
			entityData.set(ANIMATION_STATE, state.ordinal());
		}
	}

	public void clearAnimationOverride() {
		if (!level().isClientSide()) {
			manualState = false;
			updateServerAnimationState();
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide()) {
			updateClientAnimationStates();
			return;
		}
		if (!manualState) {
			updateServerAnimationState();
		}
	}

	private void updateServerAnimationState() {
		double speedSqr = Math.max(getKnownMovement().horizontalDistanceSqr(), getDeltaMovement().horizontalDistanceSqr());
		State next = State.IDLE;
		if (speedSqr >= RUN_SPEED_THRESHOLD_SQR) {
			next = State.RUN;
		} else if (speedSqr >= WALK_SPEED_THRESHOLD_SQR) {
			next = State.WALK;
		}
		if (animationState() != next) {
			entityData.set(ANIMATION_STATE, next.ordinal());
		}
	}

	private void updateClientAnimationStates() {
		State current = animationState();
		idleAnimationState.animateWhen(current == State.IDLE, tickCount);
		walkAnimationState.animateWhen(current == State.WALK, tickCount);
		runAnimationState.animateWhen(current == State.RUN, tickCount);
		bellAnimationState.animateWhen(current == State.BELL, tickCount);
	}

	@Override
	public boolean removeWhenFarAway(double distanceToClosestPlayer) {
		return false;
	}

	@Override
	public boolean canBeLeashed() {
		return false;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putBoolean("civ_train_manual", manualState);
		output.putInt("civ_train_state", animationState().ordinal());
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		manualState = input.getBooleanOr("civ_train_manual", false);
		State loaded = State.fromOrdinal(input.getIntOr("civ_train_state", State.IDLE.ordinal()));
		entityData.set(ANIMATION_STATE, loaded.ordinal());
	}
}
