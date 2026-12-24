package io.github.suhass3106.civilizations.client.military;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;

public final class SoldierModel extends HumanoidModel<HumanoidRenderState> {
	public SoldierModel(ModelPart citizen) {
		super(citizen);
		citizen.getChild("arms").visible = false;
	}
}
