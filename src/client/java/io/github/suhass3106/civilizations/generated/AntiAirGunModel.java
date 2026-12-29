package io.github.suhass3106.civilizations.generated;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

public final class AntiAirGunModel {
    private AntiAirGunModel() {
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(145, 30).addBox(-12.0F, -5.0F, 15.0F, 7.0F, 5.0F, 6.0F), PartPose.offset(0.0F, 24.0F, 0.0F));
        PartDefinition arm1 = body.addOrReplaceChild("arm_1", CubeListBuilder.create().texOffs(164, 0).addBox(-2.0F, -4.0F, 4.0F, 4.0F, 3.0F, 17.0F).texOffs(107, 35).addBox(-3.0F, -1.4F, 17.0F, 6.0F, 1.4F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.785398F, 0.0F));
        PartDefinition arm2 = body.addOrReplaceChild("arm_2", CubeListBuilder.create().texOffs(164, 0).addBox(-2.0F, -4.0F, 4.0F, 4.0F, 3.0F, 17.0F).texOffs(107, 35).addBox(-3.0F, -1.4F, 17.0F, 6.0F, 1.4F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 2.356194F, 0.0F));
        PartDefinition arm3 = body.addOrReplaceChild("arm_3", CubeListBuilder.create().texOffs(164, 0).addBox(-2.0F, -4.0F, 4.0F, 4.0F, 3.0F, 17.0F).texOffs(107, 35).addBox(-3.0F, -1.4F, 17.0F, 6.0F, 1.4F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 3.926991F, 0.0F));
        PartDefinition arm4 = body.addOrReplaceChild("arm_4", CubeListBuilder.create().texOffs(164, 0).addBox(-2.0F, -4.0F, 4.0F, 4.0F, 3.0F, 17.0F).texOffs(107, 35).addBox(-3.0F, -1.34F, 17.0F, 6.0F, 1.4F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 5.497787F, 0.0F));
        PartDefinition pedestal = body.addOrReplaceChild("pedestal", CubeListBuilder.create().texOffs(107, 16).addBox(-4.68F, -9.94F, -4.68F, 9.36F, 9.0F, 9.36F).texOffs(198, 21).addBox(-6.0F, -9.88F, -2.7F, 12.0F, 8.76F, 5.4F).texOffs(206, 0).addBox(-2.7F, -9.76F, -6.0F, 5.4F, 8.52F, 12.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition wheelL = body.addOrReplaceChild("wheel_l", CubeListBuilder.create().texOffs(25, 35).addBox(-3.2F, -2.5F, -2.5F, 6.4F, 5.0F, 5.0F).texOffs(0, 22).addBox(-1.2F, -4.9F, -4.9F, 2.4F, 9.8F, 9.8F), PartPose.offset(-14.0F, -5.4F, 0.0F));
        PartDefinition wheelLRim1 = wheelL.addOrReplaceChild("wheel_l_rim_1", CubeListBuilder.create().texOffs(241, 0).addBox(-1.7F, -5.4F, -1.755F, 3.4F, 2.5F, 3.509F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition wheelLRim2 = wheelL.addOrReplaceChild("wheel_l_rim_2", CubeListBuilder.create().texOffs(241, 7).addBox(-1.53F, -5.4F, -1.755F, 3.3F, 2.5F, 3.509F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.628319F, 0.0F, 0.0F));
        PartDefinition wheelLRim3 = wheelL.addOrReplaceChild("wheel_l_rim_3", CubeListBuilder.create().texOffs(241, 0).addBox(-1.7F, -5.4F, -1.755F, 3.4F, 2.5F, 3.509F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.256637F, 0.0F, 0.0F));
        PartDefinition wheelLRim4 = wheelL.addOrReplaceChild("wheel_l_rim_4", CubeListBuilder.create().texOffs(241, 7).addBox(-1.53F, -5.4F, -1.755F, 3.3F, 2.5F, 3.509F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.884956F, 0.0F, 0.0F));
        PartDefinition wheelLRim5 = wheelL.addOrReplaceChild("wheel_l_rim_5", CubeListBuilder.create().texOffs(241, 0).addBox(-1.7F, -5.4F, -1.755F, 3.4F, 2.5F, 3.509F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.513274F, 0.0F, 0.0F));
        PartDefinition wheelLRim6 = wheelL.addOrReplaceChild("wheel_l_rim_6", CubeListBuilder.create().texOffs(241, 7).addBox(-1.53F, -5.4F, -1.755F, 3.3F, 2.5F, 3.509F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 3.141593F, 0.0F, 0.0F));
        PartDefinition wheelLRim7 = wheelL.addOrReplaceChild("wheel_l_rim_7", CubeListBuilder.create().texOffs(241, 0).addBox(-1.7F, -5.4F, -1.755F, 3.4F, 2.5F, 3.509F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 3.769911F, 0.0F, 0.0F));
        PartDefinition wheelLRim8 = wheelL.addOrReplaceChild("wheel_l_rim_8", CubeListBuilder.create().texOffs(241, 7).addBox(-1.53F, -5.4F, -1.755F, 3.3F, 2.5F, 3.509F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 4.39823F, 0.0F, 0.0F));
        PartDefinition wheelLRim9 = wheelL.addOrReplaceChild("wheel_l_rim_9", CubeListBuilder.create().texOffs(241, 0).addBox(-1.7F, -5.4F, -1.755F, 3.4F, 2.5F, 3.509F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 5.026548F, 0.0F, 0.0F));
        PartDefinition wheelLRim10 = wheelL.addOrReplaceChild("wheel_l_rim_10", CubeListBuilder.create().texOffs(241, 7).addBox(-1.53F, -5.4F, -1.755F, 3.3F, 2.5F, 3.509F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 5.654867F, 0.0F, 0.0F));
        PartDefinition wheelR = body.addOrReplaceChild("wheel_r", CubeListBuilder.create().texOffs(25, 35).addBox(-3.2F, -2.5F, -2.5F, 6.4F, 5.0F, 5.0F).texOffs(0, 22).addBox(-1.2F, -4.9F, -4.9F, 2.4F, 9.8F, 9.8F), PartPose.offset(14.0F, -5.4F, 0.0F));
        PartDefinition wheelRRim1 = wheelR.addOrReplaceChild("wheel_r_rim_1", CubeListBuilder.create().texOffs(241, 0).addBox(-1.7F, -5.4F, -1.755F, 3.4F, 2.5F, 3.509F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition wheelRRim2 = wheelR.addOrReplaceChild("wheel_r_rim_2", CubeListBuilder.create().texOffs(241, 7).addBox(-1.77F, -5.4F, -1.755F, 3.3F, 2.5F, 3.509F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.628319F, 0.0F, 0.0F));
        PartDefinition wheelRRim3 = wheelR.addOrReplaceChild("wheel_r_rim_3", CubeListBuilder.create().texOffs(241, 0).addBox(-1.7F, -5.4F, -1.755F, 3.4F, 2.5F, 3.509F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.256637F, 0.0F, 0.0F));
        PartDefinition wheelRRim4 = wheelR.addOrReplaceChild("wheel_r_rim_4", CubeListBuilder.create().texOffs(241, 7).addBox(-1.77F, -5.4F, -1.755F, 3.3F, 2.5F, 3.509F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.884956F, 0.0F, 0.0F));
        PartDefinition wheelRRim5 = wheelR.addOrReplaceChild("wheel_r_rim_5", CubeListBuilder.create().texOffs(241, 0).addBox(-1.7F, -5.4F, -1.755F, 3.4F, 2.5F, 3.509F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.513274F, 0.0F, 0.0F));
        PartDefinition wheelRRim6 = wheelR.addOrReplaceChild("wheel_r_rim_6", CubeListBuilder.create().texOffs(241, 7).addBox(-1.77F, -5.4F, -1.755F, 3.3F, 2.5F, 3.509F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 3.141593F, 0.0F, 0.0F));
        PartDefinition wheelRRim7 = wheelR.addOrReplaceChild("wheel_r_rim_7", CubeListBuilder.create().texOffs(241, 0).addBox(-1.7F, -5.4F, -1.755F, 3.4F, 2.5F, 3.509F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 3.769911F, 0.0F, 0.0F));
        PartDefinition wheelRRim8 = wheelR.addOrReplaceChild("wheel_r_rim_8", CubeListBuilder.create().texOffs(241, 7).addBox(-1.77F, -5.4F, -1.755F, 3.3F, 2.5F, 3.509F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 4.39823F, 0.0F, 0.0F));
        PartDefinition wheelRRim9 = wheelR.addOrReplaceChild("wheel_r_rim_9", CubeListBuilder.create().texOffs(241, 0).addBox(-1.7F, -5.4F, -1.755F, 3.4F, 2.5F, 3.509F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 5.026548F, 0.0F, 0.0F));
        PartDefinition wheelRRim10 = wheelR.addOrReplaceChild("wheel_r_rim_10", CubeListBuilder.create().texOffs(241, 7).addBox(-1.77F, -5.4F, -1.755F, 3.3F, 2.5F, 3.509F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 5.654867F, 0.0F, 0.0F));
        PartDefinition axle1 = body.addOrReplaceChild("axle_1", CubeListBuilder.create().texOffs(171, 36).addBox(0.0F, -1.0F, -1.0F, 28.0F, 2.0F, 2.0F), PartPose.offset(-14.0F, -5.4F, 0.0F));
        PartDefinition turret = body.addOrReplaceChild("turret", CubeListBuilder.create().texOffs(107, 0).addBox(-7.02F, -1.8F, -7.02F, 14.04F, 1.8F, 14.04F).texOffs(145, 20).addBox(-9.0F, -1.68F, -4.05F, 18.0F, 1.56F, 8.1F).texOffs(54, 0).addBox(-4.05F, -1.56F, -9.0F, 8.1F, 1.32F, 18.0F).texOffs(233, 21).addBox(5.4F, -15.0F, -4.0F, 2.0F, 13.2F, 9.0F).texOffs(233, 21).addBox(-7.4F, -15.0F, -4.0F, 2.0F, 13.2F, 9.0F).texOffs(64, 38).addBox(8.0F, -5.4F, 4.0F, 4.0F, 1.4F, 5.0F).texOffs(64, 38).addBox(-12.0F, -5.4F, 4.0F, 4.0F, 1.4F, 5.0F).texOffs(145, 16).addBox(9.4F, -4.0F, 6.0F, 1.2F, 3.0F, 1.0F).texOffs(145, 16).addBox(-10.6F, -4.0F, 6.0F, 1.2F, 3.0F, 1.0F).texOffs(241, 14).addBox(8.0F, -10.0F, 8.6F, 4.0F, 4.6F, 1.2F).texOffs(241, 14).addBox(-12.0F, -10.0F, 8.6F, 4.0F, 4.6F, 1.2F).texOffs(89, 20).addBox(5.0F, -18.0F, -7.4F, 8.0F, 12.0F, 1.0F).texOffs(89, 20).addBox(-13.0F, -18.0F, -7.4F, 8.0F, 12.0F, 1.0F), PartPose.offset(0.0F, -10.0F, 0.0F));
        PartDefinition barrel = turret.addOrReplaceChild("barrel", CubeListBuilder.create().texOffs(0, 0).addBox(-5.4F, -3.0F, -7.0F, 10.8F, 6.0F, 16.0F).texOffs(25, 22).addBox(-4.5F, -1.7F, -16.0F, 3.4F, 3.4F, 9.0F).texOffs(54, 20).addBox(-3.9F, -1.1F, -31.0F, 2.2F, 2.2F, 15.0F).texOffs(48, 38).addBox(-4.6F, -1.8F, -34.0F, 3.6F, 3.6F, 4.0F).texOffs(89, 33).addBox(-4.2F, -8.0F, -3.0F, 2.8F, 5.0F, 6.0F).texOffs(25, 22).addBox(1.1F, -1.7F, -16.0F, 3.4F, 3.4F, 9.0F).texOffs(54, 20).addBox(1.7F, -1.1F, -31.0F, 2.2F, 2.2F, 15.0F).texOffs(48, 38).addBox(1.0F, -1.8F, -34.0F, 3.6F, 3.6F, 4.0F).texOffs(89, 33).addBox(1.4F, -8.0F, -3.0F, 2.8F, 5.0F, 6.0F).texOffs(252, 14).addBox(-0.4F, -8.0F, -9.0F, 0.8F, 5.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -14.0F, 0.0F, -0.558505F, 0.0F, 0.0F));
        PartDefinition sight = barrel.addOrReplaceChild("sight", CubeListBuilder.create(), PartPose.offset(0.0F, -9.0F, -8.4F));
        PartDefinition sightRing1 = sight.addOrReplaceChild("sight_ring_1", CubeListBuilder.create().texOffs(150, 16).addBox(-1.6F, -3.0F, -0.3F, 3.2F, 0.7F, 0.6F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition sightRing2 = sight.addOrReplaceChild("sight_ring_2", CubeListBuilder.create().texOffs(150, 16).addBox(-1.6F, -3.0F, -0.3F, 3.2F, 0.7F, 0.6F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.047198F));
        PartDefinition sightRing3 = sight.addOrReplaceChild("sight_ring_3", CubeListBuilder.create().texOffs(150, 16).addBox(-1.6F, -3.0F, -0.3F, 3.2F, 0.7F, 0.6F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 2.094395F));
        PartDefinition sightRing4 = sight.addOrReplaceChild("sight_ring_4", CubeListBuilder.create().texOffs(150, 16).addBox(-1.6F, -3.0F, -0.3F, 3.2F, 0.7F, 0.6F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 3.141593F));
        PartDefinition sightRing5 = sight.addOrReplaceChild("sight_ring_5", CubeListBuilder.create().texOffs(150, 16).addBox(-1.6F, -3.0F, -0.3F, 3.2F, 0.7F, 0.6F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 4.18879F));
        PartDefinition sightRing6 = sight.addOrReplaceChild("sight_ring_6", CubeListBuilder.create().texOffs(150, 16).addBox(-1.6F, -3.0F, -0.3F, 3.2F, 0.7F, 0.6F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 5.235988F));
        return LayerDefinition.create(mesh, 256, 256);
    }
}
