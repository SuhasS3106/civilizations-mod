package io.github.suhass3106.civilizations.generated;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

public final class MissileModel {
    private MissileModel() {
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(44, 54).addBox(-0.702F, -0.702F, -16.0F, 1.404F, 1.404F, 2.0F).texOffs(77, 54).addBox(-0.9F, -0.405F, -15.88F, 1.8F, 0.81F, 1.76F).texOffs(51, 54).addBox(-0.405F, -0.9F, -15.76F, 0.81F, 1.8F, 1.52F).texOffs(68, 28).addBox(-1.248F, -1.248F, -14.4F, 2.496F, 2.496F, 2.8F).texOffs(20, 54).addBox(-1.6F, -0.72F, -14.28F, 3.2F, 1.44F, 2.56F).texOffs(79, 28).addBox(-0.72F, -1.6F, -14.16F, 1.44F, 3.2F, 2.32F).texOffs(0, 0).addBox(-1.638F, -1.638F, -12.0F, 3.276F, 3.276F, 24.0F).texOffs(0, 28).addBox(-2.1F, -0.945F, -11.88F, 4.2F, 1.89F, 23.76F).texOffs(55, 0).addBox(-0.945F, -2.1F, -11.76F, 1.89F, 4.2F, 23.52F).texOffs(101, 28).addBox(-1.716F, -1.716F, -9.0F, 3.432F, 3.432F, 1.4F).texOffs(32, 54).addBox(-2.2F, -0.99F, -8.88F, 4.4F, 1.98F, 1.16F).texOffs(95, 28).addBox(-0.99F, -2.2F, -8.76F, 1.98F, 4.4F, 0.92F).texOffs(111, 28).addBox(-1.716F, -1.716F, 9.0F, 3.432F, 3.432F, 1.0F).texOffs(56, 54).addBox(-2.2F, -0.99F, 9.12F, 4.4F, 1.98F, 0.76F).texOffs(15, 54).addBox(-0.99F, -2.2F, 9.24F, 1.98F, 4.4F, 0.52F).texOffs(0, 54).addBox(-1.248F, -1.248F, 11.8F, 2.496F, 2.496F, 1.6F).texOffs(67, 54).addBox(-1.6F, -0.72F, 11.92F, 3.2F, 1.44F, 1.36F).texOffs(9, 54).addBox(-0.72F, -1.6F, 12.04F, 1.44F, 3.2F, 1.12F), PartPose.offset(0.0F, 24.0F, 0.0F));
        PartDefinition finTurn1 = body.addOrReplaceChild("fin_turn_1", CubeListBuilder.create().texOffs(56, 28).addBox(-0.3F, -5.4F, 7.0F, 0.6F, 4.4F, 5.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.785398F));
        PartDefinition finTurn2 = body.addOrReplaceChild("fin_turn_2", CubeListBuilder.create().texOffs(56, 28).addBox(-0.3F, -5.4F, 7.0F, 0.6F, 4.4F, 5.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 2.356194F));
        PartDefinition finTurn3 = body.addOrReplaceChild("fin_turn_3", CubeListBuilder.create().texOffs(56, 28).addBox(-0.3F, -5.4F, 7.0F, 0.6F, 4.4F, 5.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 3.926991F));
        PartDefinition finTurn4 = body.addOrReplaceChild("fin_turn_4", CubeListBuilder.create().texOffs(56, 28).addBox(-0.3F, -5.4F, 7.0F, 0.6F, 4.4F, 5.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 5.497787F));
        PartDefinition finTurn5 = body.addOrReplaceChild("fin_turn_5", CubeListBuilder.create().texOffs(87, 28).addBox(-0.3F, -3.8F, -6.0F, 0.6F, 2.8F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.785398F));
        PartDefinition finTurn6 = body.addOrReplaceChild("fin_turn_6", CubeListBuilder.create().texOffs(87, 28).addBox(-0.3F, -3.8F, -6.0F, 0.6F, 2.8F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 2.356194F));
        PartDefinition finTurn7 = body.addOrReplaceChild("fin_turn_7", CubeListBuilder.create().texOffs(87, 28).addBox(-0.3F, -3.8F, -6.0F, 0.6F, 2.8F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 3.926991F));
        PartDefinition finTurn8 = body.addOrReplaceChild("fin_turn_8", CubeListBuilder.create().texOffs(87, 28).addBox(-0.3F, -3.8F, -6.0F, 0.6F, 2.8F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 5.497787F));
        return LayerDefinition.create(mesh, 128, 64);
    }
}
