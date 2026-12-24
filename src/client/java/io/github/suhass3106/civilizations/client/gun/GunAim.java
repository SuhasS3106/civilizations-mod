package io.github.suhass3106.civilizations.client.gun;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.suhass3106.civilizations.military.gun.GunItem;
import io.github.suhass3106.civilizations.military.gun.GunParts;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;

public final class GunAim {
	private static final float DOWN_PER_TICK = 0.25F;
	private static final float TO_CENTRE = 0.56F;
	private static final float TO_EYE = 0.265F;

	private static float before;
	private static float now;

	private GunAim() {
	}

	static void tick(Minecraft client) {
		before = now;
		boolean aims = GunControls.active(client) && GunItem.isAimedBy(client.player);
		now = Mth.clamp(now + (aims ? 1F / GunParts.feel(client.player.getUseItem()).aimTicks() : -DOWN_PER_TICK), 0, 1);
	}

	public static void moveToEye(PoseStack pose, HumanoidArm arm, float partialTick) {
		float progress = (float) Mth.smoothstep(Mth.lerp(partialTick, before, now));
		float side = arm == HumanoidArm.RIGHT ? -1 : 1;
		pose.translate(side * TO_CENTRE * progress, TO_EYE * progress, 0);
	}
}
