package io.github.suhass3106.civilizations.client.craft;

import io.github.suhass3106.civilizations.military.craft.CraftBody;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMoves;
import io.github.suhass3106.civilizations.sim.military.craft.CraftShape;
import io.github.suhass3106.civilizations.sim.military.craft.ExhaustFlame;
import io.github.suhass3106.civilizations.sim.military.craft.SampleCraft;
import io.github.suhass3106.civilizations.sim.military.craft.Suspension;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.AnimationState;
import org.joml.Quaternionf;

public class CraftRenderState extends EntityRenderState {
	public CraftShape shape = SampleCraft.TANK.shape();
	public float yaw;
	public float pitch;
	public float roll;
	public Quaternionf rotation = new Quaternionf();
	public boolean hidden;
	public float attackAge = CraftBody.ATTACK_TICKS;
	public ExhaustFlame flame = ExhaustFlame.NONE;
	public CraftMoves.View moves= CraftMoves.View.STILL;
	public Suspension.View suspension = Suspension.View.STILL;
	public final AnimationState idle = new AnimationState();
	public final AnimationState walk = new AnimationState();
	public final AnimationState run = new AnimationState();
	public final AnimationState attack = new AnimationState();
}
