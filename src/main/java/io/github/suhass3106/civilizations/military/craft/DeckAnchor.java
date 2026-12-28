package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.sim.military.craft.DeckSpot;
import io.github.suhass3106.civilizations.sim.military.craft.HullBoxes;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Optional;
import java.util.function.BiConsumer;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class DeckAnchor extends Entity {
	private static final int NO_CRAFT = -1;
	private static final EntityDataAccessor<Integer> CRAFT =
		SynchedEntityData.defineId(DeckAnchor.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Float> ALONG =
		SynchedEntityData.defineId(DeckAnchor.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> ACROSS =
		SynchedEntityData.defineId(DeckAnchor.class, EntityDataSerializers.FLOAT);

	public static BiConsumer<DeckAnchor, CraftBody> clientTick = (anchor, body) -> anchor.stand(body, anchor.spot());

	private final InterpolationHandler neverInterpolated = new InterpolationHandler(this);

	public DeckAnchor(EntityType<? extends DeckAnchor> type, Level level) {
		super(type, level);
		noPhysics = true;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(CRAFT, NO_CRAFT);
		builder.define(ALONG, 0F);
		builder.define(ACROSS, 0F);
	}

	void bind(CraftBody body, DeckSpot spot) {
		entityData.set(CRAFT, body.getId());
		show(spot);
		stand(body, spot);
	}

	private void show(DeckSpot spot) {
		entityData.set(ALONG, (float) spot.along());
		entityData.set(ACROSS, (float) spot.across());
	}

	public DeckSpot spot() {
		return new DeckSpot(entityData.get(ALONG), entityData.get(ACROSS));
	}

	public Optional<CraftBody> craft() {
		return level().getEntity(entityData.get(CRAFT)) instanceof CraftBody body && !body.isRemoved()
			? Optional.of(body)
			: Optional.empty();
	}

	public void stand(CraftBody body, DeckSpot spot) {
		Vec3d hull = new Vec3d(body.getX(), body.getY(), body.getZ());
		Vec3d at = spot.world(hull, body.getYRot(), body.shape().seatHeight());
		setPos(at.x(), at.y(), at.z());
		setYRot(body.getYRot());
	}

	public static DeckSpot walk(DeckSpot spot, CraftBody body, float playerYaw, Input keys) {
		DeckSpot next = spot.walk(playerYaw, body.getYRot(), keys.forward(), keys.backward(), keys.left(), keys.right(),
			body.length(), body.shape().width());
		return HullBoxes.walked(body.shape(), spot, next);
	}

	@Override
	public void tick() {
		super.tick();
		Optional<CraftBody> craft = craft();
		if (level().isClientSide()) {
			craft.ifPresent(body -> clientTick.accept(this, body));
			return;
		}
		if (craft.isEmpty() || !(getFirstPassenger() instanceof ServerPlayer player)) {
			ejectPassengers();
			discard();
			return;
		}
		DeckSpot next = walk(spot(), craft.get(), player.getYRot(), player.getLastClientInput());
		show(next);
		stand(craft.get(), next);
	}

	@Override
	protected void positionRider(Entity passenger, MoveFunction move) {
		move.accept(passenger, getX(), getY(), getZ());
		float turn = Mth.wrapDegrees(getYRot() - yRotO);
		passenger.setYRot(passenger.getYRot() + turn);
		passenger.setYHeadRot(passenger.getYHeadRot() + turn);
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
