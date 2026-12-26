package io.github.suhass3106.civilizations.generated;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

public final class BunkerGunModel {
    private BunkerGunModel() {
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-12.0F, -3.0F, -10.0F, 24.0F, 3.0F, 26.0F).texOffs(180, 54).addBox(5.0F, -10.0F, 12.0F, 2.6F, 7.0F, 2.6F).texOffs(202, 25).addBox(5.4F, -12.6F, 12.4F, 1.8F, 2.6F, 1.8F).texOffs(180, 54).addBox(8.4F, -10.0F, 12.0F, 2.6F, 7.0F, 2.6F).texOffs(202, 25).addBox(8.8F, -12.6F, 12.4F, 1.8F, 2.6F, 1.8F).texOffs(180, 54).addBox(-11.6F, -10.0F, 12.0F, 2.6F, 7.0F, 2.6F).texOffs(202, 25).addBox(-11.2F, -12.6F, 12.4F, 1.8F, 2.6F, 1.8F).texOffs(180, 54).addBox(-8.2F, -10.0F, 12.0F, 2.6F, 7.0F, 2.6F).texOffs(202, 25).addBox(-7.8F, -12.6F, 12.4F, 1.8F, 2.6F, 1.8F), PartPose.offset(0.0F, 24.0F, 0.0F));
        PartDefinition pedestal = body.addOrReplaceChild("pedestal", CubeListBuilder.create().texOffs(211, 23).addBox(-4.992F, -12.0F, -4.992F, 9.984F, 10.0F, 9.984F).texOffs(202, 43).addBox(-6.4F, -11.88F, -2.88F, 12.8F, 9.76F, 5.76F).texOffs(211, 0).addBox(-2.88F, -11.76F, -6.4F, 5.76F, 9.52F, 12.8F), PartPose.offset(0.0F, 0.0F, 2.0F));
        PartDefinition turret = body.addOrReplaceChild("turret", CubeListBuilder.create().texOffs(0, 29).addBox(-8.0F, -2.0F, -8.0F, 16.0F, 2.0F, 17.0F).texOffs(66, 29).addBox(5.0F, -10.0F, -5.0F, 2.4F, 8.0F, 11.0F).texOffs(66, 29).addBox(-7.4F, -10.0F, -5.0F, 2.4F, 8.0F, 11.0F).texOffs(100, 27).addBox(4.4F, -17.0F, -12.0F, 10.6F, 22.0F, 3.4F).texOffs(100, 27).addBox(-15.0F, -17.0F, -12.0F, 10.6F, 22.0F, 3.4F).texOffs(114, 54).addBox(-4.4F, -17.0F, -12.0F, 8.8F, 6.0F, 3.4F).texOffs(128, 42).addBox(-4.4F, -3.0F, -12.0F, 8.8F, 8.0F, 3.4F).texOffs(240, 54).addBox(9.0F, -13.0F, -12.5F, 3.0F, 2.4F, 4.1F).texOffs(240, 54).addBox(-12.0F, -13.0F, -12.5F, 3.0F, 2.4F, 4.1F).texOffs(59, 48).addBox(-9.4F, -6.0F, -6.0F, 1.4F, 2.0F, 12.0F), PartPose.offset(0.0F, -12.0F, 2.0F));
        PartDefinition barrel = turret.addOrReplaceChild("barrel", CubeListBuilder.create().texOffs(100, 0).addBox(-2.964F, -2.964F, -12.0F, 5.928F, 5.928F, 21.0F).texOffs(154, 0).addBox(-3.8F, -1.71F, -11.88F, 7.6F, 3.42F, 20.76F).texOffs(154, 25).addBox(-1.71F, -3.8F, -11.76F, 3.42F, 7.6F, 20.52F).texOffs(0, 48).addBox(-2.028F, -2.028F, -22.0F, 4.056F, 4.056F, 10.0F).texOffs(29, 48).addBox(-2.6F, -1.17F, -21.88F, 5.2F, 2.34F, 9.76F).texOffs(128, 27).addBox(-1.17F, -2.6F, -21.76F, 2.34F, 5.2F, 9.52F).texOffs(139, 54).addBox(-2.652F, -2.652F, -25.0F, 5.304F, 5.304F, 4.0F).texOffs(158, 54).addBox(-3.4F, -1.53F, -24.88F, 6.8F, 3.06F, 3.76F).texOffs(240, 43).addBox(-1.53F, -3.4F, -24.76F, 3.06F, 6.8F, 3.52F).texOffs(202, 30).addBox(-1.5F, -1.5F, -25.3F, 3.0F, 3.0F, 0.8F).texOffs(86, 53).addBox(-4.4F, -4.0F, 8.0F, 8.8F, 8.0F, 5.0F).texOffs(202, 34).addBox(4.4F, -0.8F, 10.0F, 3.0F, 1.6F, 1.4F), PartPose.offset(0.0F, -7.0F, -2.0F));
        return LayerDefinition.create(mesh, 256, 256);
    }
}
