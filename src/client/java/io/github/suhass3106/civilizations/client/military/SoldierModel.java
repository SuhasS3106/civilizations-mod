package io.github.suhass3106.civilizations.client.military;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;

public final class SoldierModel extends HumanoidModel<SoldierRenderState> {
	private final ModelPart robe;

	public SoldierModel(ModelPart citizen) {
		super(citizen);
		citizen.getChild("arms").visible = false;
		robe = body.getChild("jacket");
	}

	@Override
	public void setupAnim(SoldierRenderState state) {
		super.setupAnim(state);
		robe.visible = state.clothes.isEmpty();
	}
}
