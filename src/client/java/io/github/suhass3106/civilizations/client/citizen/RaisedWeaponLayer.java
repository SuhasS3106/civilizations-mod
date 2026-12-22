package io.github.suhass3106.civilizations.client.citizen;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.npc.VillagerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.VillagerRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;

public final class RaisedWeaponLayer extends RenderLayer<VillagerRenderState, VillagerModel> {
	private static final float PIXEL = 1.0F / 16.0F;

	public RaisedWeaponLayer(RenderLayerParent<VillagerRenderState, VillagerModel> renderer) {
		super(renderer);
	}

	@Override
	public void submit(PoseStack poseStack, SubmitNodeCollector collector, int lightCoords, VillagerRenderState state,
			float yRot, float xRot) {
		if (state instanceof CitizenRenderState citizen && citizen.raisesWeapon
				&& getParentModel() instanceof CitizenModel model) {
			poseStack.pushPose();
			model.translateToWeaponHand(poseStack);
			poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
			poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
			poseStack.translate(PIXEL, 2 * PIXEL, -10 * PIXEL);
			citizen.weapon.submit(poseStack, collector, lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
			poseStack.popPose();
		}
	}
}
