package io.github.suhass3106.civilizations.client.train;

import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;

public class CarModel extends EntityModel<TrainRenderState> {
	private final KeyframeAnimation idleAnimation;
	private final KeyframeAnimation walkAnimation;
	private final KeyframeAnimation runAnimation;

	public CarModel(ModelPart root, AnimationDefinition idle, AnimationDefinition walk, AnimationDefinition run) {
		super(root);
		this.idleAnimation = idle.bake(root);
		this.walkAnimation = walk.bake(root);
		this.runAnimation = run.bake(root);
	}

	@Override
	public void setupAnim(TrainRenderState state) {
		super.setupAnim(state);
		idleAnimation.apply(state.idleAnimationState, state.ageInTicks);
		walkAnimation.apply(state.walkAnimationState, state.ageInTicks);
		runAnimation.apply(state.runAnimationState, state.ageInTicks);
	}
}
