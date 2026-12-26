package io.github.suhass3106.civilizations.generated;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

public final class BombModel {
    private BombModel() {
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(51, 28).addBox(-1.248F, -1.248F, -11.0F, 2.496F, 2.496F, 2.0F).texOffs(66, 28).addBox(-1.6F, -0.72F, -10.88F, 3.2F, 1.44F, 1.76F).texOffs(60, 28).addBox(-0.72F, -1.6F, -10.76F, 1.44F, 3.2F, 1.52F).texOffs(0, 19).addBox(-2.34F, -2.34F, -9.4F, 4.68F, 4.68F, 3.4F).texOffs(105, 19).addBox(-3.0F, -1.35F, -9.28F, 6.0F, 2.7F, 3.16F).texOffs(17, 19).addBox(-1.35F, -3.0F, -9.16F, 2.7F, 6.0F, 2.92F).texOffs(29, 0).addBox(-2.964F, -2.964F, -6.4F, 5.928F, 5.928F, 11.4F).texOffs(64, 0).addBox(-3.8F, -1.71F, -6.28F, 7.6F, 3.42F, 11.16F).texOffs(0, 0).addBox(-1.71F, -3.8F, -6.16F, 3.42F, 7.6F, 10.92F).texOffs(49, 19).addBox(-2.184F, -2.184F, 4.6F, 4.368F, 4.368F, 3.4F).texOffs(0, 28).addBox(-2.8F, -1.26F, 4.72F, 5.6F, 2.52F, 3.16F).texOffs(29, 19).addBox(-1.26F, -2.8F, 4.84F, 2.52F, 5.6F, 2.92F).texOffs(91, 19).addBox(-1.248F, -1.248F, 7.6F, 2.496F, 2.496F, 4.4F).texOffs(18, 28).addBox(-1.6F, -0.72F, 7.72F, 3.2F, 1.44F, 4.16F).texOffs(80, 19).addBox(-0.72F, -1.6F, 7.84F, 1.44F, 3.2F, 3.92F).texOffs(65, 19).addBox(-3.081F, -3.081F, -4.0F, 6.162F, 6.162F, 1.0F).texOffs(33, 28).addBox(-3.95F, -1.778F, -3.88F, 7.9F, 3.555F, 0.76F).texOffs(40, 19).addBox(-1.778F, -3.95F, -3.76F, 3.555F, 7.9F, 0.52F).texOffs(76, 28).addBox(-4.4F, -4.4F, 11.0F, 8.8F, 0.6F, 2.0F).texOffs(76, 28).addBox(-4.4F, 3.8F, 11.0F, 8.8F, 0.6F, 2.0F).texOffs(116, 0).addBox(-4.4F, -3.8F, 11.0F, 0.6F, 7.6F, 2.0F).texOffs(116, 0).addBox(3.8F, -3.8F, 11.0F, 0.6F, 7.6F, 2.0F), PartPose.offset(0.0F, 24.0F, 0.0F));
        PartDefinition finTurn1 = body.addOrReplaceChild("fin_turn_1", CubeListBuilder.create().texOffs(102, 0).addBox(-0.3F, -5.0F, 7.0F, 0.6F, 4.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.785398F));
        PartDefinition finTurn2 = body.addOrReplaceChild("fin_turn_2", CubeListBuilder.create().texOffs(102, 0).addBox(-0.3F, -5.0F, 7.0F, 0.6F, 4.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 2.356194F));
        PartDefinition finTurn3 = body.addOrReplaceChild("fin_turn_3", CubeListBuilder.create().texOffs(102, 0).addBox(-0.3F, -5.0F, 7.0F, 0.6F, 4.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 3.926991F));
        PartDefinition finTurn4 = body.addOrReplaceChild("fin_turn_4", CubeListBuilder.create().texOffs(102, 0).addBox(-0.3F, -5.0F, 7.0F, 0.6F, 4.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 5.497787F));
        return LayerDefinition.create(mesh, 128, 64);
    }
}
