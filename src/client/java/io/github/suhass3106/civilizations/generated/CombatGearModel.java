package io.github.suhass3106.civilizations.generated;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

public final class CombatGearModel {
    private CombatGearModel() {
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-4.4F, -0.4F, -3.4F, 8.8F, 13.4F, 6.8F).texOffs(32, 0).addBox(-5.1F, 0.6F, -4.1F, 10.2F, 9.0F, 8.2F).texOffs(22, 21).addBox(-3.8F, -1.2F, -4.1F, 2.0F, 2.2F, 8.2F).texOffs(22, 21).addBox(1.8F, -1.2F, -4.1F, 2.0F, 2.2F, 8.2F).texOffs(116, 35).addBox(-3.6F, 5.2F, -5.4F, 2.2F, 4.0F, 1.4F).texOffs(116, 35).addBox(-1.1F, 5.2F, -5.4F, 2.2F, 4.0F, 1.4F).texOffs(116, 35).addBox(1.4F, 5.2F, -5.4F, 2.2F, 4.0F, 1.4F).texOffs(43, 21).addBox(-3.4F, 1.0F, 4.0F, 6.8F, 8.0F, 2.8F).texOffs(18, 21).addBox(3.4F, -8.0F, 5.0F, 0.8F, 11.0F, 0.8F).texOffs(63, 21).addBox(-4.8F, 10.4F, -3.8F, 9.6F, 1.4F, 7.6F).texOffs(40, 35).addBox(-6.4F, 10.6F, -1.6F, 2.0F, 3.8F, 3.4F).texOffs(40, 35).addBox(4.4F, 10.6F, -1.6F, 2.0F, 3.8F, 3.4F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition dyeBody = body.addOrReplaceChild("dye_body", CubeListBuilder.create().texOffs(10, 44).addBox(-3.2F, 1.4F, -4.5F, 6.4F, 3.0F, 0.5F).texOffs(24, 44).addBox(-3.0F, 1.6F, 6.7F, 6.0F, 3.4F, 0.5F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(88, 0).addBox(-4.6F, -11.4F, -4.6F, 9.2F, 4.6F, 9.2F).texOffs(98, 21).addBox(-3.6F, -12.3F, -3.6F, 7.2F, 1.1F, 7.4F).texOffs(51, 35).addBox(-5.6F, -7.4F, -1.4F, 1.4F, 3.8F, 3.4F).texOffs(106, 35).addBox(-5.1F, -9.4F, -2.8F, 0.7F, 1.2F, 4.2F).texOffs(51, 35).addBox(4.2F, -7.4F, -1.4F, 1.4F, 3.8F, 3.4F).texOffs(106, 35).addBox(4.4F, -9.4F, -2.8F, 0.7F, 1.2F, 4.2F).texOffs(47, 44).addBox(-1.4F, -10.8F, -5.8F, 2.8F, 2.4F, 1.4F).texOffs(56, 44).addBox(-4.4F, -8.6F, -5.3F, 8.8F, 2.0F, 0.9F).texOffs(0, 44).addBox(3.6F, -3.4F, -5.4F, 0.6F, 0.6F, 4.4F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition hat = head.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition dyeHead = head.addOrReplaceChild("dye_head", CubeListBuilder.create().texOffs(61, 35).addBox(-4.7F, -10.0F, 1.4F, 9.4F, 2.6F, 3.5F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition rightArm = root.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(69, 0).addBox(-3.3F, -2.4F, -2.3F, 4.6F, 11.0F, 4.6F).texOffs(87, 35).addBox(-3.35F, 8.4F, -2.35F, 4.7F, 1.9F, 4.7F), PartPose.offset(-5.0F, 2.0F, 0.0F));
        PartDefinition dyeRightArm = rightArm.addOrReplaceChild("dye_right_arm", CubeListBuilder.create().texOffs(0, 35).addBox(-3.5F, -1.0F, -2.5F, 5.0F, 4.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition rightLeg = root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(0, 21).addBox(-2.25F, 0.0F, -2.25F, 4.5F, 9.0F, 4.5F).texOffs(20, 35).addBox(-2.4F, 9.0F, -2.4F, 4.8F, 3.2F, 4.8F).texOffs(37, 44).addBox(-1.8F, 4.4F, -3.0F, 3.6F, 3.0F, 1.0F), PartPose.offset(-2.0F, 12.0F, 0.0F));
        PartDefinition leftArm = root.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(69, 0).addBox(-1.3F, -2.4F, -2.3F, 4.6F, 11.0F, 4.6F).texOffs(87, 35).addBox(-1.35F, 8.4F, -2.35F, 4.7F, 1.9F, 4.7F), PartPose.offset(5.0F, 2.0F, 0.0F));
        PartDefinition dyeLeftArm = leftArm.addOrReplaceChild("dye_left_arm", CubeListBuilder.create().texOffs(0, 35).addBox(-1.5F, -1.0F, -2.5F, 5.0F, 4.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition leftLeg = root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(0, 21).addBox(-2.25F, 0.0F, -2.25F, 4.5F, 9.0F, 4.5F).texOffs(20, 35).addBox(-2.4F, 9.0F, -2.4F, 4.8F, 3.2F, 4.8F).texOffs(37, 44).addBox(-1.8F, 4.4F, -3.0F, 3.6F, 3.0F, 1.0F), PartPose.offset(2.0F, 12.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }
}
