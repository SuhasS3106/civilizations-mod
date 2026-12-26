package io.github.suhass3106.civilizations.generated;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

public final class DroneModel {
    private DroneModel() {
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-5.0F, -9.0F, -8.0F, 10.0F, 4.0F, 16.0F).texOffs(52, 0).addBox(-3.6F, -10.4F, -6.0F, 7.2F, 1.4F, 11.0F).texOffs(139, 0).addBox(-2.0F, -5.0F, -7.0F, 4.0F, 3.0F, 4.0F).texOffs(239, 2).addBox(-1.2F, -4.4F, -7.6F, 2.4F, 2.0F, 0.8F).texOffs(252, 0).addBox(-0.4F, -13.0F, 5.0F, 0.8F, 3.0F, 0.8F).texOffs(89, 0).addBox(-7.0F, -1.0F, -7.0F, 1.0F, 1.0F, 14.0F).texOffs(246, 2).addBox(-5.4F, -8.0F, -8.6F, 1.0F, 2.0F, 0.8F).texOffs(89, 0).addBox(6.0F, -1.0F, -7.0F, 1.0F, 1.0F, 14.0F).texOffs(246, 2).addBox(4.4F, -8.0F, -8.6F, 1.0F, 2.0F, 0.8F), PartPose.offset(0.0F, 24.0F, 0.0F));
        PartDefinition foot1 = body.addOrReplaceChild("foot_1", CubeListBuilder.create().texOffs(239, 0).addBox(0.0F, -0.5F, -0.5F, 5.148F, 1.0F, 1.0F), PartPose.offsetAndRotation(-4.0F, -5.0F, -5.0F, 3.141593F, 0.0F, 2.077902F));
        PartDefinition foot2 = body.addOrReplaceChild("foot_2", CubeListBuilder.create().texOffs(239, 0).addBox(0.0F, -0.5F, -0.5F, 5.148F, 1.0F, 1.0F), PartPose.offsetAndRotation(-4.0F, -5.0F, 5.0F, 3.141593F, 0.0F, 2.077902F));
        PartDefinition arm1 = body.addOrReplaceChild("arm_1", CubeListBuilder.create().texOffs(155, 0).addBox(0.0F, -0.8F, -1.0F, 11.409F, 1.6F, 2.0F), PartPose.offsetAndRotation(-3.0F, -7.4F, -5.0F, -3.114331F, 0.660572F, -3.097174F));
        PartDefinition motor1 = body.addOrReplaceChild("motor_1", CubeListBuilder.create().texOffs(182, 0).addBox(-1.56F, -3.0F, -1.56F, 3.12F, 4.4F, 3.12F).texOffs(207, 0).addBox(-2.0F, -2.88F, -0.9F, 4.0F, 4.16F, 1.8F).texOffs(195, 0).addBox(-0.9F, -2.76F, -2.0F, 1.8F, 3.92F, 4.0F), PartPose.offset(-12.0F, -7.8F, -12.0F));
        PartDefinition rotorFl = motor1.addOrReplaceChild("rotor_fl", CubeListBuilder.create().texOffs(219, 0).addBox(-4.0F, -0.4F, -0.8F, 8.0F, 0.6F, 1.6F).texOffs(119, 0).addBox(-0.8F, -0.3F, -4.0F, 1.6F, 0.6F, 8.0F), PartPose.offset(0.0F, -3.4F, 0.0F));
        PartDefinition arm2 = body.addOrReplaceChild("arm_2", CubeListBuilder.create().texOffs(155, 0).addBox(0.0F, -0.8F, -1.0F, 11.409F, 1.6F, 2.0F), PartPose.offsetAndRotation(-3.0F, -7.4F, 5.0F, 3.114331F, -0.660572F, -3.097174F));
        PartDefinition motor2 = body.addOrReplaceChild("motor_2", CubeListBuilder.create().texOffs(182, 0).addBox(-1.56F, -3.0F, -1.56F, 3.12F, 4.4F, 3.12F).texOffs(207, 0).addBox(-2.0F, -2.88F, -0.9F, 4.0F, 4.16F, 1.8F).texOffs(195, 0).addBox(-0.9F, -2.76F, -2.0F, 1.8F, 3.92F, 4.0F), PartPose.offset(-12.0F, -7.8F, 12.0F));
        PartDefinition rotorBl = motor2.addOrReplaceChild("rotor_bl", CubeListBuilder.create().texOffs(219, 0).addBox(-4.0F, -0.4F, -0.8F, 8.0F, 0.6F, 1.6F).texOffs(119, 0).addBox(-0.8F, -0.3F, -4.0F, 1.6F, 0.6F, 8.0F), PartPose.offset(0.0F, -3.4F, 0.0F));
        PartDefinition foot3 = body.addOrReplaceChild("foot_3", CubeListBuilder.create().texOffs(239, 0).addBox(0.0F, -0.5F, -0.5F, 5.148F, 1.0F, 1.0F), PartPose.offsetAndRotation(4.0F, -5.0F, -5.0F, 0.0F, 0.0F, 1.063691F));
        PartDefinition foot4 = body.addOrReplaceChild("foot_4", CubeListBuilder.create().texOffs(239, 0).addBox(0.0F, -0.5F, -0.5F, 5.148F, 1.0F, 1.0F), PartPose.offsetAndRotation(4.0F, -5.0F, 5.0F, 0.0F, 0.0F, 1.063691F));
        PartDefinition arm3 = body.addOrReplaceChild("arm_3", CubeListBuilder.create().texOffs(155, 0).addBox(0.0F, -0.8F, -1.0F, 11.409F, 1.6F, 2.0F), PartPose.offsetAndRotation(3.0F, -7.4F, -5.0F, -0.027262F, 0.660572F, -0.044419F));
        PartDefinition motor3 = body.addOrReplaceChild("motor_3", CubeListBuilder.create().texOffs(182, 0).addBox(-1.56F, -3.0F, -1.56F, 3.12F, 4.4F, 3.12F).texOffs(207, 0).addBox(-2.0F, -2.88F, -0.9F, 4.0F, 4.16F, 1.8F).texOffs(195, 0).addBox(-0.9F, -2.76F, -2.0F, 1.8F, 3.92F, 4.0F), PartPose.offset(12.0F, -7.8F, -12.0F));
        PartDefinition rotorFr = motor3.addOrReplaceChild("rotor_fr", CubeListBuilder.create().texOffs(219, 0).addBox(-4.0F, -0.4F, -0.8F, 8.0F, 0.6F, 1.6F).texOffs(119, 0).addBox(-0.8F, -0.3F, -4.0F, 1.6F, 0.6F, 8.0F), PartPose.offset(0.0F, -3.4F, 0.0F));
        PartDefinition arm4 = body.addOrReplaceChild("arm_4", CubeListBuilder.create().texOffs(155, 0).addBox(0.0F, -0.8F, -1.0F, 11.409F, 1.6F, 2.0F), PartPose.offsetAndRotation(3.0F, -7.4F, 5.0F, 0.027262F, -0.660572F, -0.044419F));
        PartDefinition motor4 = body.addOrReplaceChild("motor_4", CubeListBuilder.create().texOffs(182, 0).addBox(-1.56F, -3.0F, -1.56F, 3.12F, 4.4F, 3.12F).texOffs(207, 0).addBox(-2.0F, -2.88F, -0.9F, 4.0F, 4.16F, 1.8F).texOffs(195, 0).addBox(-0.9F, -2.76F, -2.0F, 1.8F, 3.92F, 4.0F), PartPose.offset(12.0F, -7.8F, 12.0F));
        PartDefinition rotorBr = motor4.addOrReplaceChild("rotor_br", CubeListBuilder.create().texOffs(219, 0).addBox(-4.0F, -0.4F, -0.8F, 8.0F, 0.6F, 1.6F).texOffs(119, 0).addBox(-0.8F, -0.3F, -4.0F, 1.6F, 0.6F, 8.0F), PartPose.offset(0.0F, -3.4F, 0.0F));
        return LayerDefinition.create(mesh, 256, 256);
    }
}
