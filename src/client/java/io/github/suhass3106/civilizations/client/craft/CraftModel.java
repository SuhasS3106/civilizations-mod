package io.github.suhass3106.civilizations.client.craft;

import java.util.List;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;

final class CraftModel extends EntityModel<CraftRenderState> {
	private final KeyframeAnimation idle;
	private final KeyframeAnimation walk;
	private final KeyframeAnimation run;
	private final List<KeyframeAnimation> attack;

	CraftModel(ModelPart root, CraftLook look) {
		super(root);
		idle = look.idle().bake(root);
		walk = look.walk().bake(root);
		run = look.run().bake(root);
		attack = look.attack().stream().map((AnimationDefinition animation) -> animation.bake(root)).toList();
	}

	@Override
	public void setupAnim(CraftRenderState state) {
		super.setupAnim(state);
		idle.apply(state.idle, state.ageInTicks);
		walk.apply(state.walk, state.ageInTicks);
		run.apply(state.run, state.ageInTicks);
		attack.forEach(animation -> animation.apply(state.attack, state.ageInTicks));
	}
}
