package io.github.suhass3106.civilizations.client.mixin;

import io.github.suhass3106.civilizations.client.craft.ChaseView;
import io.github.suhass3106.civilizations.client.craft.GunnerView;
import io.github.suhass3106.civilizations.client.craft.PilotSeat;
import net.minecraft.client.Camera;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class ChaseCameraMixin {
	@Shadow
	private Entity entity;
	@Shadow
	@Final
	private Vector3f forwards;
	@Shadow
	@Final
	private Vector3f up;
	@Shadow
	@Final
	private Vector3f left;
	@Shadow
	@Final
	private Quaternionf rotation;

	@Shadow
	protected abstract void setRotation(float yaw, float pitch);

	@Shadow
	protected abstract void setPosition(Vec3 position);

	@Shadow
	protected abstract void move(float ahead, float higher, float side);

	@Shadow
	private float getMaxZoom(float wanted) {
		throw new AssertionError();
	}

	@Inject(method = "alignWithEntity", at = @At("TAIL"))
	private void civilizations$flyWithTheAircraft(float partialTick, CallbackInfo info) {
		GunnerView.eye(entity, partialTick).ifPresent(this::setPosition);
		PilotSeat.frame(entity, partialTick).ifPresent(view -> {
			civilizations$turn(view.rotation());
			setPosition(view.centre());
			if (view.behind() > 0) {
				float zoom = getMaxZoom(view.behind());
				move(-zoom, zoom * ChaseView.RISE, 0);
			}
		});
	}

	private void civilizations$turn(Quaternionf turned) {
		Vector3f ahead = new Vector3f(0, 0, -1).rotate(turned);
		setRotation((float) Mth.atan2(-ahead.x, ahead.z) * Mth.RAD_TO_DEG,
			(float) -Math.asin(Math.clamp(ahead.y, -1F, 1F)) * Mth.RAD_TO_DEG);
		rotation.set(turned);
		forwards.set(ahead);
		up.set(0, 1, 0).rotate(turned);
		left.set(-1, 0, 0).rotate(turned);
	}
}
