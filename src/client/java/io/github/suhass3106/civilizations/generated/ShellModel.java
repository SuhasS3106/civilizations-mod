package io.github.suhass3106.civilizations.generated;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

public final class ShellModel {
    private ShellModel() {
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(50, 11).addBox(-0.546F, -0.546F, -6.0F, 1.092F, 1.092F, 1.4F).texOffs(0, 16).addBox(-0.7F, -0.315F, -5.88F, 1.4F, 0.63F, 1.16F).texOffs(55, 11).addBox(-0.315F, -0.7F, -5.76F, 0.63F, 1.4F, 0.92F).texOffs(0, 11).addBox(-1.014F, -1.014F, -5.0F, 2.028F, 2.028F, 2.4F).texOffs(30, 11).addBox(-1.3F, -0.585F, -4.88F, 2.6F, 1.17F, 2.16F).texOffs(18, 11).addBox(-0.585F, -1.3F, -4.76F, 1.17F, 2.6F, 1.92F).texOffs(17, 0).addBox(-1.404F, -1.404F, -3.0F, 2.808F, 2.808F, 7.0F).texOffs(37, 0).addBox(-1.8F, -0.81F, -2.88F, 3.6F, 1.62F, 6.76F).texOffs(0, 0).addBox(-0.81F, -1.8F, -2.76F, 1.62F, 3.6F, 6.52F).texOffs(9, 11).addBox(-1.56F, -1.56F, 2.0F, 3.12F, 3.12F, 1.0F).texOffs(40, 11).addBox(-2.0F, -0.9F, 2.12F, 4.0F, 1.8F, 0.76F).texOffs(25, 11).addBox(-0.9F, -2.0F, 2.24F, 1.8F, 4.0F, 0.52F), PartPose.offset(0.0F, 24.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }
}
