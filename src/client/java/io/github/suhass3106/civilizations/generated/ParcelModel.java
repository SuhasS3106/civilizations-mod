package io.github.suhass3106.civilizations.generated;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

public final class ParcelModel {
    private ParcelModel() {
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 60).addBox(-7.0F, -5.0F, -7.0F, 14.0F, 10.0F, 14.0F).texOffs(88, 34).addBox(-4.4F, -5.3F, -7.3F, 1.0F, 10.6F, 14.6F).texOffs(88, 34).addBox(3.4F, -5.3F, -7.3F, 1.0F, 10.6F, 14.6F).texOffs(0, 84).addBox(-7.3F, -5.2F, -0.5F, 14.6F, 10.4F, 1.0F).texOffs(0, 0).addBox(-15.0F, -32.0F, -15.0F, 30.0F, 3.4F, 30.0F).texOffs(0, 34).addBox(-11.0F, -35.0F, -11.0F, 22.0F, 3.2F, 22.0F).texOffs(56, 60).addBox(-6.0F, -37.0F, -6.0F, 12.0F, 2.2F, 12.0F), PartPose.offset(0.0F, 24.0F, 0.0F));
        PartDefinition cord1 = body.addOrReplaceChild("cord_1", CubeListBuilder.create().texOffs(32, 84).addBox(0.0F, -0.25F, -0.25F, 25.65F, 0.5F, 0.5F), PartPose.offsetAndRotation(-6.4F, -5.0F, -6.4F, -2.389408F, 0.252183F, -1.831391F));
        PartDefinition cord2 = body.addOrReplaceChild("cord_2", CubeListBuilder.create().texOffs(32, 84).addBox(0.0F, -0.25F, -0.25F, 25.65F, 0.5F, 0.5F), PartPose.offsetAndRotation(-6.4F, -5.0F, 6.4F, 2.389408F, -0.252183F, -1.831391F));
        PartDefinition cord3 = body.addOrReplaceChild("cord_3", CubeListBuilder.create().texOffs(32, 84).addBox(0.0F, -0.25F, -0.25F, 25.65F, 0.5F, 0.5F), PartPose.offsetAndRotation(6.4F, -5.0F, -6.4F, -0.752185F, 0.252183F, -1.310201F));
        PartDefinition cord4 = body.addOrReplaceChild("cord_4", CubeListBuilder.create().texOffs(32, 84).addBox(0.0F, -0.25F, -0.25F, 25.65F, 0.5F, 0.5F), PartPose.offsetAndRotation(6.4F, -5.0F, 6.4F, 0.752185F, -0.252183F, -1.310201F));
        return LayerDefinition.create(mesh, 128, 128);
    }
}
