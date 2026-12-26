package io.github.suhass3106.civilizations.client.military;

import io.github.suhass3106.civilizations.military.body.SoldierBody;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;

public final class SoldierRenderState extends HumanoidRenderState {
	public String clothes = "";
	public int colour = SoldierBody.UNDYED;
}
