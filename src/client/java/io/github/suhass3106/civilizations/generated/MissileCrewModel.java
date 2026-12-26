package io.github.suhass3106.civilizations.generated;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

public final class MissileCrewModel {
    private MissileCrewModel() {
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(213, 41).addBox(6.0F, -6.0F, 8.0F, 6.0F, 6.0F, 10.0F), PartPose.offset(0.0F, 24.0F, 0.0F));
        PartDefinition leg1 = body.addOrReplaceChild("leg_1", CubeListBuilder.create().texOffs(238, 67).addBox(-2.0F, 11.0F, 10.0F, 4.0F, 1.0F, 4.0F), PartPose.offset(0.0F, -12.0F, 0.0F));
        PartDefinition leg2 = leg1.addOrReplaceChild("leg_2", CubeListBuilder.create().texOffs(22, 73).addBox(0.0F, -0.9F, -0.9F, 15.556F, 1.8F, 1.8F), PartPose.offsetAndRotation(0.0F, 0.0F, 1.0F, -1.570796F, -0.785398F, 1.570796F));
        PartDefinition leg3 = body.addOrReplaceChild("leg_3", CubeListBuilder.create().texOffs(238, 67).addBox(-2.0F, 11.0F, 10.0F, 4.0F, 1.0F, 4.0F), PartPose.offsetAndRotation(0.0F, -12.0F, 0.0F, 0.0F, 2.181662F, 0.0F));
        PartDefinition leg4 = leg3.addOrReplaceChild("leg_4", CubeListBuilder.create().texOffs(22, 73).addBox(0.0F, -0.9F, -0.9F, 15.556F, 1.8F, 1.8F), PartPose.offsetAndRotation(0.0F, 0.0F, 1.0F, -1.570796F, -0.785398F, 1.570796F));
        PartDefinition leg5 = body.addOrReplaceChild("leg_5", CubeListBuilder.create().texOffs(238, 67).addBox(-2.0F, 11.0F, 10.0F, 4.0F, 1.0F, 4.0F), PartPose.offsetAndRotation(0.0F, -12.0F, 0.0F, 0.0F, 4.101524F, 0.0F));
        PartDefinition leg6 = leg5.addOrReplaceChild("leg_6", CubeListBuilder.create().texOffs(22, 73).addBox(0.0F, -0.9F, -0.9F, 15.556F, 1.8F, 1.8F), PartPose.offsetAndRotation(0.0F, 0.0F, 1.0F, -1.570796F, -0.785398F, 1.570796F));
        PartDefinition post = body.addOrReplaceChild("post", CubeListBuilder.create().texOffs(57, 73).addBox(-1.872F, -15.0F, -1.872F, 3.744F, 5.0F, 3.744F).texOffs(90, 73).addBox(-2.4F, -14.88F, -1.08F, 4.8F, 4.76F, 2.16F).texOffs(238, 57).addBox(-1.08F, -14.76F, -2.4F, 2.16F, 4.52F, 4.8F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition turret = body.addOrReplaceChild("turret", CubeListBuilder.create().texOffs(213, 72).addBox(-4.0F, -2.0F, -4.0F, 8.0F, 2.0F, 9.0F).texOffs(237, 0).addBox(3.0F, -7.0F, -3.0F, 1.2F, 5.0F, 7.0F).texOffs(237, 0).addBox(-4.2F, -7.0F, -3.0F, 1.2F, 5.0F, 7.0F), PartPose.offset(0.0F, -15.0F, 0.0F));
        PartDefinition barrel = turret.addOrReplaceChild("barrel", CubeListBuilder.create().texOffs(0, 0).addBox(-2.262F, -2.262F, -18.0F, 4.524F, 4.524F, 35.0F).texOffs(80, 0).addBox(-2.9F, -1.305F, -17.88F, 5.8F, 2.61F, 34.76F).texOffs(162, 0).addBox(-1.305F, -2.9F, -17.76F, 2.61F, 5.8F, 34.52F).texOffs(237, 12).addBox(-2.73F, -2.73F, 15.0F, 5.46F, 5.46F, 4.0F).texOffs(0, 73).addBox(-3.5F, -1.575F, 15.12F, 7.0F, 3.15F, 3.76F).texOffs(237, 22).addBox(-1.575F, -3.5F, 15.24F, 3.15F, 7.0F, 3.52F).texOffs(237, 12).addBox(-2.73F, -2.73F, -19.0F, 5.46F, 5.46F, 4.0F).texOffs(0, 73).addBox(-3.5F, -1.575F, -18.88F, 7.0F, 3.15F, 3.76F).texOffs(237, 22).addBox(-1.575F, -3.5F, -18.76F, 3.15F, 7.0F, 3.52F).texOffs(104, 73).addBox(-1.9F, -1.9F, -19.3F, 3.8F, 3.8F, 0.8F).texOffs(213, 57).addBox(3.0F, -4.0F, -5.0F, 4.4F, 6.4F, 8.0F).texOffs(71, 40).addBox(3.8F, -3.0F, -5.4F, 2.8F, 3.6F, 0.6F).texOffs(245, 50).addBox(4.0F, -2.0F, 2.8F, 2.4F, 3.0F, 2.6F).texOffs(71, 45).addBox(1.4F, 2.4F, 8.0F, 1.2F, 3.6F, 1.4F).texOffs(71, 45).addBox(-2.6F, 2.4F, 8.0F, 1.2F, 3.6F, 1.4F), PartPose.offsetAndRotation(0.0F, -5.4F, 0.0F, -0.05236F, 0.0F, 0.0F));
        PartDefinition spare1 = body.addOrReplaceChild("spare_1", CubeListBuilder.create().texOffs(80, 38).addBox(-2.106F, -2.106F, -14.0F, 4.212F, 4.212F, 30.0F).texOffs(0, 40).addBox(-2.7F, -1.215F, -13.88F, 5.4F, 2.43F, 29.76F).texOffs(149, 41).addBox(-1.215F, -2.7F, -13.76F, 2.43F, 5.4F, 29.52F).texOffs(237, 33).addBox(-2.34F, -2.34F, -15.0F, 4.68F, 4.68F, 3.0F).texOffs(72, 73).addBox(-3.0F, -1.35F, -14.88F, 6.0F, 2.7F, 2.76F).texOffs(245, 41).addBox(-1.35F, -3.0F, -14.76F, 2.7F, 6.0F, 2.52F), PartPose.offset(-8.4F, -2.8F, 2.0F));
        PartDefinition spare2 = body.addOrReplaceChild("spare_2", CubeListBuilder.create().texOffs(80, 38).addBox(-2.106F, -2.106F, -14.0F, 4.212F, 4.212F, 30.0F).texOffs(0, 40).addBox(-2.7F, -1.215F, -13.88F, 5.4F, 2.43F, 29.76F).texOffs(149, 41).addBox(-1.215F, -2.7F, -13.76F, 2.43F, 5.4F, 29.52F).texOffs(237, 33).addBox(-2.34F, -2.34F, -15.0F, 4.68F, 4.68F, 3.0F).texOffs(72, 73).addBox(-3.0F, -1.35F, -14.88F, 6.0F, 2.7F, 2.76F).texOffs(245, 41).addBox(-1.35F, -3.0F, -14.76F, 2.7F, 6.0F, 2.52F), PartPose.offset(-8.2F, -8.0F, 2.0F));
        return LayerDefinition.create(mesh, 256, 256);
    }
}
