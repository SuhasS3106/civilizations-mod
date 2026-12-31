package io.github.suhass3106.civilizations.military.craft;

import java.util.Optional;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public abstract class CraftAttachment extends Entity {
	private static final int NO_CRAFT = -1;
	private static final EntityDataAccessor<Integer> CRAFT =
		SynchedEntityData.defineId(CraftAttachment.class, EntityDataSerializers.INT);

	private final InterpolationHandler neverInterpolated = new InterpolationHandler(this);

	protected CraftAttachment(EntityType<? extends CraftAttachment> type, Level level) {
		super(type, level);
		noPhysics = true;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(CRAFT, NO_CRAFT);
	}

	protected void attachTo(CraftBody body) {
		entityData.set(CRAFT, body.getId());
	}

	public Optional<CraftBody> craft() {
		return level().getEntity(entityData.get(CRAFT)) instanceof CraftBody body && !body.isRemoved()
			? Optional.of(body)
			: Optional.empty();
	}

	@Override
	public InterpolationHandler getInterpolation() {
		return neverInterpolated;
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
	}
}
