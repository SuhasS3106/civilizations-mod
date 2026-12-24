package io.github.suhass3106.civilizations.client.gun;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.military.gun.GunItem;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class GunPose {
	private static final RenderStateDataKey<Boolean> RAISED =
		RenderStateDataKey.create(() -> CivilizationsMod.MOD_ID + ":gun_raised");
	private static final int RAISED_TICKS = 10;
	private static final float HALF_TURN = (float) Math.PI / 2;

	private static final double SHOULDER_HEIGHT = 1.29;
	private static final double SHOULDER_SIDE = 0.293;
	private static final double CROUCH_DROP = 0.305;
	private static final double BARREL_LENGTH = 1.863;
	private static final double BARREL_HEIGHT = 0.215;
	private static final double BARREL_SIDE = 0.059;

	private static final double OWN_BARREL_LENGTH = 1.86;
	private static final double OWN_HIP_SIDE = 0.56;
	private static final double OWN_HIP_DROP = 0.336;
	private static final double OWN_AIMED_DROP = 0.05;
	private static final double HAND_FOV = 70;
	private static final double BODY_SCALE = 0.9;
	private static final double OWN_SCALE = 0.6;

	private static final Map<Integer, Integer> RAISED_FOR = new HashMap<>();

	private GunPose() {
	}

	static void tick() {
		RAISED_FOR.replaceAll((id, left) -> left - 1);
		RAISED_FOR.values().removeIf(left -> left <= 0);
	}

	static void raise(LivingEntity shooter) {
		RAISED_FOR.put(shooter.getId(), RAISED_TICKS);
	}

	public static boolean isRaised(LivingEntity shooter) {
		return GunItem.isAimedBy(shooter)
			|| RAISED_FOR.containsKey(shooter.getId()) && shooter.getMainHandItem().getItem() instanceof GunItem;
	}

	public static void remember(HumanoidRenderState state, boolean raised) {
		state.setData(RAISED, raised);
	}

	public static void pointGun(HumanoidModel<?> model, HumanoidRenderState state) {
		if (!state.getDataOrDefault(RAISED, false)) {
			return;
		}
		ModelPart arm = state.mainArm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
		arm.xRot = model.head.xRot - HALF_TURN;
		arm.yRot = model.head.yRot;
		arm.zRot = 0;
	}

	static Vec3 muzzle(LivingEntity shooter, Minecraft client) {
		boolean ownEyes = shooter == client.player && client.options.getCameraType().isFirstPerson();
		return ownEyes ? muzzleInOwnView(shooter, client) : muzzleOnBody(shooter);
	}

	private static Vec3 muzzleOnBody(LivingEntity shooter) {
		double side = sideOf(shooter);
		double height = SHOULDER_HEIGHT - (shooter.isCrouching() ? CROUCH_DROP : 0);
		return shooter.position().add(0, height * shooter.getScale(), 0)
			.add(right(shooter.yBodyRot).scale(side * SHOULDER_SIDE * shooter.getScale()))
			.add(alongBarrel(shooter, side * BARREL_SIDE, BARREL_HEIGHT,
				BARREL_LENGTH - BODY_SCALE * GunItem.missingLength(shooter)).scale(shooter.getScale()));
	}

	private static Vec3 muzzleInOwnView(LivingEntity shooter, Minecraft client) {
		double length = OWN_BARREL_LENGTH - OWN_SCALE * GunItem.missingLength(shooter);
		if (GunItem.isAimedBy(shooter)) {
			return shooter.getEyePosition().add(alongBarrel(shooter, 0, -OWN_AIMED_DROP, length));
		}
		double wider = Math.tan(Math.toRadians(client.options.fov().get() / 2.0)) / Math.tan(Math.toRadians(HAND_FOV / 2));
		return shooter.getEyePosition().add(alongBarrel(shooter, sideOf(shooter) * OWN_HIP_SIDE * wider,
			-OWN_HIP_DROP * wider, length));
	}

	private static Vec3 alongBarrel(LivingEntity shooter, double side, double up, double forward) {
		float pitch = shooter.getXRot();
		float yaw = shooter.getYHeadRot();
		return right(yaw).scale(side)
			.add(Vec3.directionFromRotation(pitch - 90, yaw).scale(up))
			.add(Vec3.directionFromRotation(pitch, yaw).scale(forward));
	}

	private static double sideOf(LivingEntity shooter) {
		return shooter.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
	}

	private static Vec3 right(float yaw) {
		return Vec3.directionFromRotation(0, yaw + 90);
	}
}
