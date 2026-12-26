package io.github.suhass3106.civilizations.generated;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

public final class TorpedoModel {
    private TorpedoModel() {
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(87, 113).addBox(-1.716F, -1.716F, -21.0F, 3.432F, 3.432F, 2.0F).texOffs(0, 121).addBox(-2.2F, -0.99F, -20.88F, 4.4F, 1.98F, 1.76F).texOffs(107, 113).addBox(-0.99F, -2.2F, -20.76F, 1.98F, 4.4F, 1.52F).texOffs(0, 39).addBox(-2.496F, -2.496F, -19.6F, 4.992F, 4.992F, 32.6F).texOffs(0, 77).addBox(-3.2F, -1.44F, -19.48F, 6.4F, 2.88F, 32.36F).texOffs(0, 0).addBox(-1.44F, -3.2F, -19.36F, 2.88F, 6.4F, 32.12F).texOffs(23, 113).addBox(-1.872F, -1.872F, 12.6F, 3.744F, 3.744F, 3.4F).texOffs(59, 113).addBox(-2.4F, -1.08F, 12.72F, 4.8F, 2.16F, 3.16F).texOffs(38, 113).addBox(-1.08F, -2.4F, 12.84F, 2.16F, 4.8F, 2.92F).texOffs(75, 113).addBox(-1.092F, -1.092F, 15.6F, 2.184F, 2.184F, 3.4F).texOffs(114, 113).addBox(-1.4F, -0.63F, 15.72F, 2.8F, 1.26F, 3.16F).texOffs(98, 113).addBox(-0.63F, -1.4F, 15.84F, 1.26F, 2.8F, 2.92F).texOffs(93, 77).addBox(-2.574F, -2.574F, -16.0F, 5.148F, 5.148F, 5.0F).texOffs(0, 113).addBox(-3.3F, -1.485F, -15.88F, 6.6F, 2.97F, 4.76F).texOffs(78, 77).addBox(-1.485F, -3.3F, -15.76F, 2.97F, 6.6F, 4.52F), PartPose.offset(0.0F, 24.0F, 0.0F));
        PartDefinition finTurn1 = body.addOrReplaceChild("fin_turn_1", CubeListBuilder.create().texOffs(49, 113).addBox(-0.3F, -5.0F, 13.0F, 0.6F, 4.0F, 4.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition finTurn2 = body.addOrReplaceChild("fin_turn_2", CubeListBuilder.create().texOffs(49, 113).addBox(-0.3F, -5.0F, 13.0F, 0.6F, 4.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.570796F));
        PartDefinition finTurn3 = body.addOrReplaceChild("fin_turn_3", CubeListBuilder.create().texOffs(49, 113).addBox(-0.3F, -5.0F, 13.0F, 0.6F, 4.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 3.141593F));
        PartDefinition finTurn4 = body.addOrReplaceChild("fin_turn_4", CubeListBuilder.create().texOffs(49, 113).addBox(-0.3F, -5.0F, 13.0F, 0.6F, 4.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 4.712389F));
        PartDefinition propeller20 = body.addOrReplaceChild("propeller_20", CubeListBuilder.create().texOffs(13, 121).addBox(-3.6F, -0.7F, -0.4F, 7.2F, 1.4F, 0.8F), PartPose.offsetAndRotation(0.0F, 0.0F, 18.0F, 0.0F, 0.0F, 0.349066F));
        PartDefinition propeller80 = body.addOrReplaceChild("propeller_80", CubeListBuilder.create().texOffs(13, 121).addBox(-3.6F, -0.7F, -0.4F, 7.2F, 1.4F, 0.8F), PartPose.offsetAndRotation(0.0F, 0.0F, 18.0F, 0.0F, 0.0F, 1.396263F));
        PartDefinition propeller140 = body.addOrReplaceChild("propeller_140", CubeListBuilder.create().texOffs(13, 121).addBox(-3.6F, -0.7F, -0.4F, 7.2F, 1.4F, 0.8F), PartPose.offsetAndRotation(0.0F, 0.0F, 18.0F, 0.0F, 0.0F, 2.443461F));
        return LayerDefinition.create(mesh, 128, 128);
    }
}
