package io.github.suhass3106.civilizations.client.craft;

import io.github.suhass3106.civilizations.sim.military.craft.SampleCraft;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

public class CraftRenderState extends EntityRenderState {
	public SampleCraft sample = SampleCraft.TANK;
	public int length;
	public float yaw;
	public float pitch;
	public float roll;
	public float lookYaw;
}
