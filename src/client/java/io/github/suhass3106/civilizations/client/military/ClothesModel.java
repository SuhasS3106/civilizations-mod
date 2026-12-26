package io.github.suhass3106.civilizations.client.military;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;

final class ClothesModel extends HumanoidModel<SoldierRenderState> {
	private static final String DYED = "dye_";
	private static final int LIMB = 1;
	private static final int PIECE = 2;

	ClothesModel(ModelPart root, boolean dyed) {
		super(root);
		root.visit(new PoseStack(), (pose, path, index, cube) -> show(root, path.split("/"), dyed));
	}

	private static void show(ModelPart root, String[] path, boolean dyed) {
		ModelPart limb = root.getChild(path[LIMB]);
		if (path.length == PIECE) {
			limb.skipDraw = dyed;
			return;
		}
		limb.getChild(path[PIECE]).visible = path[PIECE].startsWith(DYED) == dyed;
	}
}
