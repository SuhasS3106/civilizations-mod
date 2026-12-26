package io.github.suhass3106.civilizations.generated;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

public final class TabardModel {
    private TabardModel() {
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-4.4F, -0.3F, -3.4F, 8.8F, 12.7F, 6.8F).texOffs(0, 20).addBox(-5.8F, 9.6F, -4.8F, 11.6F, 1.6F, 9.6F).texOffs(73, 32).addBox(-1.0F, 9.4F, -5.1F, 2.0F, 2.0F, 0.4F).texOffs(62, 32).addBox(3.4F, 11.0F, -3.4F, 2.6F, 3.0F, 2.8F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition dyeBody = body.addOrReplaceChild("dye_body", CubeListBuilder.create().texOffs(61, 20).addBox(-4.3F, -0.6F, -4.7F, 8.6F, 11.6F, 0.4F).texOffs(53, 32).addBox(-4.5F, 11.0F, -4.7F, 4.1F, 6.5F, 0.4F).texOffs(53, 32).addBox(0.4F, 11.0F, -4.7F, 4.1F, 6.5F, 0.4F).texOffs(61, 20).addBox(-4.3F, -0.6F, 4.3F, 8.6F, 11.6F, 0.4F).texOffs(53, 32).addBox(-4.5F, 11.0F, 4.3F, 4.1F, 6.5F, 0.4F).texOffs(53, 32).addBox(0.4F, 11.0F, 4.3F, 4.1F, 6.5F, 0.4F).texOffs(0, 32).addBox(-4.4F, -1.1F, -4.7F, 8.8F, 0.6F, 9.4F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition hat = head.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition dyeHead = head.addOrReplaceChild("dye_head", CubeListBuilder.create().texOffs(51, 0).addBox(-4.4F, -10.4F, -4.4F, 8.8F, 4.4F, 8.8F).texOffs(87, 0).addBox(-4.4F, -6.0F, -3.0F, 0.8F, 6.2F, 7.4F).texOffs(87, 0).addBox(3.6F, -6.0F, -3.0F, 0.8F, 6.2F, 7.4F).texOffs(37, 32).addBox(-3.6F, -6.0F, 3.6F, 7.2F, 6.2F, 0.8F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition rightArm = root.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(32, 0).addBox(-3.3F, -2.3F, -2.3F, 4.6F, 11.3F, 4.6F), PartPose.offset(-5.0F, 2.0F, 0.0F));
        PartDefinition rightLeg = root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(43, 20).addBox(-2.2F, 0.0F, -2.2F, 4.4F, 7.0F, 4.4F).texOffs(79, 20).addBox(-2.4F, 6.5F, -2.4F, 4.8F, 5.7F, 4.8F), PartPose.offset(-2.0F, 12.0F, 0.0F));
        PartDefinition leftArm = root.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(32, 0).addBox(-1.3F, -2.3F, -2.3F, 4.6F, 11.3F, 4.6F), PartPose.offset(5.0F, 2.0F, 0.0F));
        PartDefinition leftLeg = root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(43, 20).addBox(-2.2F, 0.0F, -2.2F, 4.4F, 7.0F, 4.4F).texOffs(79, 20).addBox(-2.4F, 6.5F, -2.4F, 4.8F, 5.7F, 4.8F), PartPose.offset(2.0F, 12.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }
}
