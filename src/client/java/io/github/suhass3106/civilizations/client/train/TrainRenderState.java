package io.github.suhass3106.civilizations.client.train;

import io.github.suhass3106.civilizations.sim.rail.train.CarKind;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.AnimationState;

public class TrainRenderState extends EntityRenderState {
	public final AnimationState idleAnimationState = new AnimationState();
	public final AnimationState walkAnimationState = new AnimationState();
	public final AnimationState runAnimationState = new AnimationState();
	public final AnimationState bellAnimationState = new AnimationState();
	public CarKind kind = CarKind.LOCOMOTIVE;
	public float yaw;
	public float pitch;
}
