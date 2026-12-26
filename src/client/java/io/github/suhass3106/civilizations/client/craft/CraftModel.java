package io.github.suhass3106.civilizations.client.craft;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;

final class CraftModel extends EntityModel<CraftRenderState> {
	private final Consumer<CraftRenderState> movement;

	CraftModel(ModelPart root, CraftLook look) {
		super(root);
		movement = look.keys().map(keys -> played(root, keys)).orElseGet(() -> new MovingParts(root)::move);
	}

	private static Consumer<CraftRenderState> played(ModelPart root, CraftLook.Keys keys) {
		KeyframeAnimation idle = keys.idle().bake(root);
		KeyframeAnimation walk = keys.walk().bake(root);
		KeyframeAnimation run = keys.run().bake(root);
		List<KeyframeAnimation> attack = keys.attack().stream().map(animation -> animation.bake(root)).toList();
		return state -> {
			idle.apply(state.idle, state.ageInTicks);
			walk.apply(state.walk, state.ageInTicks);
			run.apply(state.run, state.ageInTicks);
			attack.forEach(animation -> animation.apply(state.attack, state.ageInTicks));
		};
	}

	@Override
	public void setupAnim(CraftRenderState state) {
		super.setupAnim(state);
		movement.accept(state);
	}
}
