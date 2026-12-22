package io.github.suhass3106.civilizations.client.citizen;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.AnimationUtils;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.MeshTransformer;
import net.minecraft.client.model.npc.VillagerModel;
import net.minecraft.client.renderer.entity.state.VillagerRenderState;
import net.minecraft.world.entity.HumanoidArm;

public final class CitizenModel extends VillagerModel {
	private static final float VILLAGER_SCALE = 0.9375F;
	private static final int TEXTURE_SIZE = 64;

	private final ModelPart crossedArms;
	private final ModelPart rightArm;
	private final ModelPart leftArm;

	public CitizenModel(ModelPart root) {
		super(root);
		this.crossedArms = root.getChild("arms");
		this.rightArm = root.getChild("right_arm");
		this.leftArm = root.getChild("left_arm");
	}

	public static LayerDefinition createBodyLayer() {
		return withSeparateArms(VillagerModel.createBodyModel());
	}

	public static LayerDefinition createNoHatLayer() {
		return withSeparateArms(VillagerModel.createNoHatModel());
	}

	private static LayerDefinition withSeparateArms(MeshDefinition mesh) {
		mesh.getRoot().addOrReplaceChild("right_arm",
			CubeListBuilder.create()
				.texOffs(44, 22).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F)
				.texOffs(16, 8).addBox(-3.0F, 6.0F, -2.0F, 4.0F, 4.0F, 4.0F),
			PartPose.offset(-5.0F, 2.0F, 0.0F));
		mesh.getRoot().addOrReplaceChild("left_arm",
			CubeListBuilder.create().mirror()
				.texOffs(44, 22).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F)
				.texOffs(16, 8).addBox(-1.0F, 6.0F, -2.0F, 4.0F, 4.0F, 4.0F),
			PartPose.offset(5.0F, 2.0F, 0.0F));
		return LayerDefinition.create(mesh, TEXTURE_SIZE, TEXTURE_SIZE).apply(MeshTransformer.scaling(VILLAGER_SCALE));
	}

	@Override
	public void setupAnim(VillagerRenderState state) {
		super.setupAnim(state);
		boolean raisesWeapon = state instanceof CitizenRenderState citizen && citizen.raisesWeapon;
		crossedArms.visible = !raisesWeapon;
		rightArm.visible = raisesWeapon;
		leftArm.visible = raisesWeapon;
		if (state instanceof CitizenRenderState citizen && raisesWeapon) {
			AnimationUtils.swingWeaponDown(rightArm, leftArm, HumanoidArm.RIGHT, citizen.swing, citizen.ageInTicks);
		}
	}

	public void translateToWeaponHand(PoseStack poseStack) {
		root.translateAndRotate(poseStack);
		rightArm.translateAndRotate(poseStack);
	}
}
