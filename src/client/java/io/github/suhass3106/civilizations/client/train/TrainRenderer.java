package io.github.suhass3106.civilizations.client.train;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.train.TrainEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;

public class TrainRenderer extends MobRenderer<TrainEntity, TrainRenderState, TrainEntityModel> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(
		Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "train"), "main");
	private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(
		CivilizationsMod.MOD_ID, "textures/entity/train.png");

	public TrainRenderer(EntityRendererProvider.Context context) {
		super(context, new TrainEntityModel(context.bakeLayer(LAYER)), 1.5F);
	}

	@Override
	public Identifier getTextureLocation(TrainRenderState state) {
		return TEXTURE;
	}

	@Override
	public TrainRenderState createRenderState() {
		return new TrainRenderState();
	}

	@Override
	public void extractRenderState(TrainEntity entity, TrainRenderState state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		state.idleAnimationState.copyFrom(entity.idleAnimationState);
		state.walkAnimationState.copyFrom(entity.walkAnimationState);
		state.runAnimationState.copyFrom(entity.runAnimationState);
		state.bellAnimationState.copyFrom(entity.bellAnimationState);
	}

	@Override
	protected AABB getBoundingBoxForCulling(TrainEntity entity) {
		return super.getBoundingBoxForCulling(entity).inflate(5.5, 0.5, 5.5);
	}
}
