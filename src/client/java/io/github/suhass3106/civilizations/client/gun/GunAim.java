package io.github.suhass3106.civilizations.client.gun;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.suhass3106.civilizations.military.gun.GunItem;
import io.github.suhass3106.civilizations.military.gun.GunParts;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class GunAim {
	private static final float DOWN_PER_TICK = 0.25F;

	private static float before;
	private static float now;

	private GunAim() {
	}

	static void tick(Minecraft client) {
		before = now;
		boolean aims = GunControls.active(client) && GunItem.isAimedBy(client.player);
		now = Mth.clamp(now + (aims ? 1F / GunParts.feel(client.player.getUseItem()).aimTicks() : -DOWN_PER_TICK), 0, 1);
	}

	public static void moveToEye(PoseStack pose, ItemStack gun, HumanoidArm arm, float partialTick) {
		float progress = (float) Mth.smoothstep(Mth.lerp(partialTick, before, now));
		Vec3 move = GunView.of(gun).toEye(gun).scale(progress);
		pose.translate(arm == HumanoidArm.RIGHT ? move.x : -move.x, move.y, move.z);
	}
}
