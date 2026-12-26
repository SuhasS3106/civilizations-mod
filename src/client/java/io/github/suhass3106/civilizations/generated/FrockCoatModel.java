package io.github.suhass3106.civilizations.generated;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

public final class FrockCoatModel {
    private FrockCoatModel() {
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(44, 41).addBox(-2.8F, 17.4F, 3.8F, 2.1F, 1.7F, 0.2F).texOffs(67, 32).addBox(-6.6F, -0.9F, -2.4F, 3.2F, 1.2F, 4.8F).texOffs(44, 41).addBox(0.7F, 17.4F, 3.8F, 2.1F, 1.7F, 0.2F).texOffs(67, 32).addBox(3.4F, -0.9F, -2.4F, 3.2F, 1.2F, 4.8F).texOffs(0, 41).addBox(-2.0F, -1.2F, -3.8F, 4.0F, 2.0F, 0.6F).texOffs(0, 32).addBox(-4.7F, 10.6F, -3.7F, 9.4F, 1.2F, 7.4F).texOffs(94, 20).addBox(-6.6F, 10.5F, -1.0F, 2.2F, 4.5F, 4.6F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition dyeBody = body.addOrReplaceChild("dye_body", CubeListBuilder.create().texOffs(0, 0).addBox(-4.5F, -0.4F, -3.5F, 9.0F, 12.4F, 7.0F).texOffs(56, 32).addBox(-4.8F, 12.0F, 3.0F, 4.2F, 7.0F, 0.9F).texOffs(83, 20).addBox(-4.8F, 12.0F, -1.5F, 0.8F, 6.0F, 4.5F).texOffs(56, 32).addBox(0.6F, 12.0F, 3.0F, 4.2F, 7.0F, 0.9F).texOffs(83, 20).addBox(4.0F, 12.0F, -1.5F, 0.8F, 6.0F, 4.5F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition strap1 = body.addOrReplaceChild("strap_1", CubeListBuilder.create().texOffs(51, 0).addBox(-0.8F, -7.2F, 0.0F, 1.6F, 14.4F, 0.4F), PartPose.offsetAndRotation(0.0F, 6.0F, -3.75F, 0.0F, 0.0F, -0.628319F));
        PartDefinition strap2 = body.addOrReplaceChild("strap_2", CubeListBuilder.create().texOffs(51, 0).addBox(-0.8F, -7.2F, 0.0F, 1.6F, 14.4F, 0.4F), PartPose.offsetAndRotation(0.0F, 6.0F, 3.35F, 0.0F, 0.0F, -0.628319F));
        PartDefinition strap3 = body.addOrReplaceChild("strap_3", CubeListBuilder.create().texOffs(51, 0).addBox(-0.8F, -7.2F, 0.0F, 1.6F, 14.4F, 0.4F), PartPose.offsetAndRotation(0.0F, 6.0F, -3.75F, 0.0F, 0.0F, 0.628319F));
        PartDefinition strap4 = body.addOrReplaceChild("strap_4", CubeListBuilder.create().texOffs(51, 0).addBox(-0.8F, -7.2F, 0.0F, 1.6F, 14.4F, 0.4F), PartPose.offsetAndRotation(0.0F, 6.0F, 3.35F, 0.0F, 0.0F, 0.628319F));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(55, 0).addBox(-4.1F, -13.0F, -4.1F, 8.2F, 4.6F, 8.2F).texOffs(0, 20).addBox(-5.8F, -8.8F, -5.4F, 11.6F, 0.8F, 10.8F).texOffs(115, 32).addBox(-2.0F, -1.6F, 4.0F, 4.0F, 3.0F, 1.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition hat = head.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition brim1 = head.addOrReplaceChild("brim_1", CubeListBuilder.create().texOffs(87, 32).addBox(-6.4F, -2.6F, 3.4F, 12.8F, 2.8F, 1.0F), PartPose.offset(0.0F, -8.4F, 0.0F));
        PartDefinition lace1 = head.addOrReplaceChild("lace_1", CubeListBuilder.create().texOffs(16, 41).addBox(-6.4F, -3.2F, 3.3F, 12.8F, 0.7F, 1.2F), PartPose.offset(0.0F, -8.4F, 0.0F));
        PartDefinition brim2 = head.addOrReplaceChild("brim_2", CubeListBuilder.create().texOffs(87, 32).addBox(-6.4F, -2.6F, 3.4F, 12.8F, 2.8F, 1.0F), PartPose.offsetAndRotation(0.0F, -8.4F, 0.0F, 0.0F, 2.094395F, 0.0F));
        PartDefinition lace2 = head.addOrReplaceChild("lace_2", CubeListBuilder.create().texOffs(16, 41).addBox(-6.4F, -3.2F, 3.3F, 12.8F, 0.7F, 1.2F), PartPose.offsetAndRotation(0.0F, -8.4F, 0.0F, 0.0F, 2.094395F, 0.0F));
        PartDefinition brim3 = head.addOrReplaceChild("brim_3", CubeListBuilder.create().texOffs(87, 32).addBox(-6.4F, -2.6F, 3.4F, 12.8F, 2.8F, 1.0F), PartPose.offsetAndRotation(0.0F, -8.4F, 0.0F, 0.0F, 4.18879F, 0.0F));
        PartDefinition lace3 = head.addOrReplaceChild("lace_3", CubeListBuilder.create().texOffs(16, 41).addBox(-6.4F, -3.2F, 3.3F, 12.8F, 0.7F, 1.2F), PartPose.offsetAndRotation(0.0F, -8.4F, 0.0F, 0.0F, 4.18879F, 0.0F));
        PartDefinition dyeHead = head.addOrReplaceChild("dye_head", CubeListBuilder.create().texOffs(10, 41).addBox(2.4F, -12.6F, -5.0F, 2.2F, 2.4F, 0.6F).texOffs(83, 32).addBox(2.9F, -16.2F, -4.8F, 1.2F, 4.2F, 0.8F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition rightArm = root.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(34, 32).addBox(-3.7F, 7.0F, -2.7F, 5.4F, 2.4F, 5.4F), PartPose.offset(-5.0F, 2.0F, 0.0F));
        PartDefinition dyeRightArm = rightArm.addOrReplaceChild("dye_right_arm", CubeListBuilder.create().texOffs(32, 0).addBox(-3.35F, -2.4F, -2.35F, 4.7F, 9.9F, 4.7F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition rightLeg = root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(45, 20).addBox(-2.2F, 0.0F, -2.2F, 4.4F, 7.0F, 4.4F).texOffs(63, 20).addBox(-2.4F, 6.0F, -2.4F, 4.8F, 6.2F, 4.8F), PartPose.offset(-2.0F, 12.0F, 0.0F));
        PartDefinition leftArm = root.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(34, 32).addBox(-1.7F, 7.0F, -2.7F, 5.4F, 2.4F, 5.4F), PartPose.offset(5.0F, 2.0F, 0.0F));
        PartDefinition dyeLeftArm = leftArm.addOrReplaceChild("dye_left_arm", CubeListBuilder.create().texOffs(32, 0).addBox(-1.35F, -2.4F, -2.35F, 4.7F, 9.9F, 4.7F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition leftLeg = root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(45, 20).addBox(-2.2F, 0.0F, -2.2F, 4.4F, 7.0F, 4.4F).texOffs(63, 20).addBox(-2.4F, 6.0F, -2.4F, 4.8F, 6.2F, 4.8F), PartPose.offset(2.0F, 12.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }
}
