package io.github.suhass3106.civilizations.generated;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

public final class BattledressModel {
    private BattledressModel() {
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-4.5F, -0.4F, -3.5F, 9.0F, 13.4F, 7.0F).texOffs(29, 34).addBox(-4.7F, 10.0F, -3.7F, 9.4F, 1.4F, 7.4F).texOffs(32, 0).addBox(-3.2F, -0.8F, -3.8F, 1.4F, 10.8F, 7.6F).texOffs(76, 44).addBox(-3.8F, 5.6F, -4.8F, 3.0F, 4.0F, 1.4F).texOffs(85, 44).addBox(-4.6F, 11.0F, -4.2F, 2.2F, 3.0F, 2.2F).texOffs(32, 0).addBox(1.8F, -0.8F, -3.8F, 1.4F, 10.8F, 7.6F).texOffs(76, 44).addBox(0.8F, 5.6F, -4.8F, 3.0F, 4.0F, 1.4F).texOffs(85, 44).addBox(2.4F, 11.0F, -4.2F, 2.2F, 3.0F, 2.2F).texOffs(87, 21).addBox(-3.6F, 0.4F, 3.4F, 7.2F, 8.6F, 3.2F).texOffs(65, 44).addBox(-1.6F, 9.6F, 3.6F, 3.2F, 3.4F, 2.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition dyeBody = body.addOrReplaceChild("dye_body", CubeListBuilder.create().texOffs(0, 44).addBox(-3.8F, 0.0F, 3.6F, 7.6F, 4.0F, 3.3F).texOffs(0, 34).addBox(-3.2F, -1.4F, -4.0F, 6.4F, 2.2F, 7.8F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(69, 0).addBox(-4.7F, -11.6F, -4.7F, 9.4F, 5.0F, 9.4F).texOffs(63, 34).addBox(-3.8F, -12.8F, -3.8F, 7.6F, 1.4F, 7.6F).texOffs(0, 21).addBox(-5.8F, -7.2F, -6.0F, 11.6F, 0.8F, 11.8F).texOffs(62, 44).addBox(-4.4F, -6.6F, -1.6F, 0.4F, 6.8F, 1.0F).texOffs(62, 44).addBox(4.0F, -6.6F, -1.6F, 0.4F, 6.8F, 1.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition hat = head.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition dyeHead = head.addOrReplaceChild("dye_head", CubeListBuilder.create().texOffs(47, 21).addBox(-4.95F, -9.0F, -4.95F, 9.9F, 1.6F, 9.9F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition rightArm = root.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(50, 0).addBox(-3.35F, -2.4F, -2.35F, 4.7F, 11.4F, 4.7F), PartPose.offset(-5.0F, 2.0F, 0.0F));
        PartDefinition dyeRightArm = rightArm.addOrReplaceChild("dye_right_arm", CubeListBuilder.create().texOffs(94, 34).addBox(-3.6F, 1.4F, -2.6F, 5.2F, 3.0F, 5.2F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition rightLeg = root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(107, 0).addBox(-2.25F, 0.0F, -2.25F, 4.5F, 9.0F, 4.5F).texOffs(22, 44).addBox(-2.4F, 7.4F, -2.4F, 4.8F, 2.6F, 4.8F).texOffs(42, 44).addBox(-2.4F, 9.4F, -2.4F, 4.8F, 2.8F, 4.8F), PartPose.offset(-2.0F, 12.0F, 0.0F));
        PartDefinition leftArm = root.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(50, 0).addBox(-1.35F, -2.4F, -2.35F, 4.7F, 11.4F, 4.7F), PartPose.offset(5.0F, 2.0F, 0.0F));
        PartDefinition dyeLeftArm = leftArm.addOrReplaceChild("dye_left_arm", CubeListBuilder.create().texOffs(94, 34).addBox(-1.6F, 1.4F, -2.6F, 5.2F, 3.0F, 5.2F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition leftLeg = root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(107, 0).addBox(-2.25F, 0.0F, -2.25F, 4.5F, 9.0F, 4.5F).texOffs(22, 44).addBox(-2.4F, 7.4F, -2.4F, 4.8F, 2.6F, 4.8F).texOffs(42, 44).addBox(-2.4F, 9.4F, -2.4F, 4.8F, 2.8F, 4.8F), PartPose.offset(2.0F, 12.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }
}
