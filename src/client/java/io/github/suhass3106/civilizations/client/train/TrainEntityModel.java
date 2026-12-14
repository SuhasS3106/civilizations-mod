package io.github.suhass3106.civilizations.client.train;

import io.github.suhass3106.civilizations.generated.TrainAnimations;
import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;

public class TrainEntityModel extends EntityModel<TrainRenderState> {
	private final KeyframeAnimation idleAnimation;
	private final KeyframeAnimation walkAnimation;
	private final KeyframeAnimation runAnimation;
	private final KeyframeAnimation bellAnimation;

	public TrainEntityModel(ModelPart root) {
		super(root);
		this.idleAnimation = TrainAnimations.IDLE.bake(root);
		this.walkAnimation = TrainAnimations.WALK.bake(root);
		this.runAnimation = TrainAnimations.RUN.bake(root);
		this.bellAnimation = TrainAnimations.BELL.bake(root);
	}

	@Override
	public void setupAnim(TrainRenderState state) {
		super.setupAnim(state);
		idleAnimation.apply(state.idleAnimationState, state.ageInTicks);
		walkAnimation.apply(state.walkAnimationState, state.ageInTicks);
		runAnimation.apply(state.runAnimationState, state.ageInTicks);
		bellAnimation.apply(state.bellAnimationState, state.ageInTicks);
	}
}
