package io.github.suhass3106.civilizations.generated;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

public final class FieldTunicModel {
    private FieldTunicModel() {
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-4.5F, -0.4F, -3.5F, 9.0F, 15.0F, 7.0F).texOffs(21, 43).addBox(-3.6F, 9.6F, -4.6F, 2.6F, 2.8F, 1.2F).texOffs(21, 43).addBox(1.0F, 9.6F, -4.6F, 2.6F, 2.8F, 1.2F).texOffs(0, 34).addBox(-4.7F, 10.2F, -3.7F, 9.4F, 1.2F, 7.4F).texOffs(29, 43).addBox(-1.0F, 10.0F, -4.2F, 2.0F, 1.6F, 0.6F).texOffs(0, 22).addBox(-3.8F, 1.2F, 3.5F, 7.6F, 8.2F, 2.9F).texOffs(85, 34).addBox(-4.6F, -0.8F, 3.6F, 9.2F, 2.6F, 2.6F).texOffs(91, 0).addBox(-3.0F, -1.0F, 3.4F, 0.8F, 10.6F, 3.2F).texOffs(91, 0).addBox(2.2F, -1.0F, 3.4F, 0.8F, 10.6F, 3.2F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition dyeBody = body.addOrReplaceChild("dye_body", CubeListBuilder.create().texOffs(58, 22).addBox(-3.4F, -1.3F, -3.8F, 6.8F, 1.6F, 7.6F).texOffs(109, 34).addBox(-6.8F, -1.0F, -1.8F, 3.8F, 1.0F, 3.6F).texOffs(109, 34).addBox(3.0F, -1.0F, -1.8F, 3.8F, 1.0F, 3.6F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition strap1 = body.addOrReplaceChild("strap_1", CubeListBuilder.create().texOffs(51, 0).addBox(-0.8F, -7.2F, 0.0F, 1.6F, 14.4F, 0.4F), PartPose.offsetAndRotation(0.0F, 6.0F, -3.75F, 0.0F, 0.0F, 0.628319F));
        PartDefinition strap2 = body.addOrReplaceChild("strap_2", CubeListBuilder.create().texOffs(51, 0).addBox(-0.8F, -7.2F, 0.0F, 1.6F, 14.4F, 0.4F), PartPose.offsetAndRotation(0.0F, 6.0F, 3.35F, 0.0F, 0.0F, 0.628319F));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(21, 22).addBox(-4.55F, -7.6F, -4.55F, 9.1F, 1.2F, 9.1F).texOffs(0, 43).addBox(-3.8F, -7.0F, -7.0F, 7.6F, 0.7F, 2.6F).texOffs(35, 43).addBox(-1.0F, -10.6F, -4.9F, 2.0F, 2.0F, 0.6F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition hat = head.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition dyeHead = head.addOrReplaceChild("dye_head", CubeListBuilder.create().texOffs(55, 0).addBox(-4.4F, -12.0F, -4.4F, 8.8F, 5.0F, 8.8F).texOffs(34, 34).addBox(-3.8F, -13.2F, -3.2F, 7.6F, 1.2F, 7.4F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition rightArm = root.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(32, 0).addBox(-3.35F, -2.4F, -2.35F, 4.7F, 11.2F, 4.7F), PartPose.offset(-5.0F, 2.0F, 0.0F));
        PartDefinition dyeRightArm = rightArm.addOrReplaceChild("dye_right_arm", CubeListBuilder.create().texOffs(64, 34).addBox(-3.6F, 7.2F, -2.6F, 5.2F, 1.8F, 5.2F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition rightLeg = root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(87, 22).addBox(-2.4F, 7.0F, -2.4F, 4.8F, 5.2F, 4.8F), PartPose.offset(-2.0F, 12.0F, 0.0F));
        PartDefinition dyeRightLeg = rightLeg.addOrReplaceChild("dye_right_leg", CubeListBuilder.create().texOffs(99, 0).addBox(-2.25F, 0.0F, -2.25F, 4.5F, 8.0F, 4.5F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition leftArm = root.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(32, 0).addBox(-1.35F, -2.4F, -2.35F, 4.7F, 11.2F, 4.7F), PartPose.offset(5.0F, 2.0F, 0.0F));
        PartDefinition dyeLeftArm = leftArm.addOrReplaceChild("dye_left_arm", CubeListBuilder.create().texOffs(64, 34).addBox(-1.6F, 7.2F, -2.6F, 5.2F, 1.8F, 5.2F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition leftLeg = root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(87, 22).addBox(-2.4F, 7.0F, -2.4F, 4.8F, 5.2F, 4.8F), PartPose.offset(2.0F, 12.0F, 0.0F));
        PartDefinition dyeLeftLeg = leftLeg.addOrReplaceChild("dye_left_leg", CubeListBuilder.create().texOffs(99, 0).addBox(-2.25F, 0.0F, -2.25F, 4.5F, 8.0F, 4.5F), PartPose.offset(0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }
}
