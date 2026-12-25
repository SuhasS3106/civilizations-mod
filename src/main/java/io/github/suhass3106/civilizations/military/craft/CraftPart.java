package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.sim.military.craft.DeckSpot;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Optional;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public class CraftPart extends Entity {
	private static final int NO_CRAFT = -1;
	private static final EntityDataAccessor<Integer> CRAFT =
		SynchedEntityData.defineId(CraftPart.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> INDEX =
		SynchedEntityData.defineId(CraftPart.class, EntityDataSerializers.INT);

	private final InterpolationHandler neverInterpolated = new InterpolationHandler(this);

	public CraftPart(EntityType<? extends CraftPart> type, Level level) {
		super(type, level);
		noPhysics = true;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(CRAFT, NO_CRAFT);
		builder.define(INDEX, 0);
	}

	void bind(CraftBody body, int index) {
		entityData.set(CRAFT, body.getId());
		entityData.set(INDEX, index);
	}

	private Optional<CraftBody> craft() {
		return level().getEntity(entityData.get(CRAFT)) instanceof CraftBody body && !body.isRemoved()
			? Optional.of(body)
			: Optional.empty();
	}

	void follow(CraftBody body) {
		double along = body.shape().partOffset(entityData.get(INDEX));
		Vec3d hull = new Vec3d(body.getX(), body.getY(), body.getZ());
		Vec3d at = new DeckSpot(along, 0).world(hull, body.getYRot(), 0);
		setPos(at.x(), at.y(), at.z());
		setYRot(body.getYRot());
	}

	@Override
	public void tick() {
		super.tick();
		Optional<CraftBody> craft = craft();
		if (craft.isPresent()) {
			follow(craft.get());
		} else if (!level().isClientSide()) {
			discard();
		}
	}

	@Override
	public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
		return craft().map(body -> body.interact(player, hand, location)).orElse(InteractionResult.PASS);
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
	public boolean isPickable() {
		return !isRemoved();
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		return craft().filter(body -> body.hurtServer(level, source, amount)).isPresent();
	}

	boolean isPartOf(Entity body) {
		return craft().filter(craft -> craft == body).isPresent();
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
	}
}
