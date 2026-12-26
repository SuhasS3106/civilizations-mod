package io.github.suhass3106.civilizations.client.train;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.generated.CoachAnimations;
import io.github.suhass3106.civilizations.generated.WagonAnimations;
import io.github.suhass3106.civilizations.sim.rail.train.CarKind;
import io.github.suhass3106.civilizations.train.TrainEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;

public class TrainRenderer extends EntityRenderer<TrainEntity, TrainRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(
		Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "train"), "main");
	public static final ModelLayerLocation COACH_LAYER = new ModelLayerLocation(
		Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "coach"), "main");
	public static final ModelLayerLocation WAGON_LAYER = new ModelLayerLocation(
		Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "wagon"), "main");
	private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(
		CivilizationsMod.MOD_ID, "textures/entity/train.png");
	private static final Identifier COACH_TEXTURE = Identifier.fromNamespaceAndPath(
		CivilizationsMod.MOD_ID, "textures/entity/coach.png");
	private static final Identifier WAGON_TEXTURE = Identifier.fromNamespaceAndPath(
		CivilizationsMod.MOD_ID, "textures/entity/wagon.png");
	private static final float PIXEL = 1 / 16F;
	private static final float MODEL_CENTRE_Z = 9.5F;
	private static final float MODEL_GROUND = 1.501F;
	private static final float SCALE = (float) CarKind.SCALE;
	private static final float FITS_A_PLATFORM = 0.92F;
	private final TrainEntityModel locomotive;
	private final CarModel coach;
	private final CarModel wagon;

	public TrainRenderer(EntityRendererProvider.Context context) {
		super(context);
		this.locomotive = new TrainEntityModel(context.bakeLayer(LAYER));
		this.coach = new CarModel(context.bakeLayer(COACH_LAYER),
			CoachAnimations.IDLE, CoachAnimations.WALK, CoachAnimations.RUN);
		this.wagon = new CarModel(context.bakeLayer(WAGON_LAYER),
			WagonAnimations.IDLE, WagonAnimations.WALK, WagonAnimations.RUN);
		this.shadowRadius = 1.5F * SCALE;
	}

	@Override
	public TrainRenderState createRenderState() {
		return new TrainRenderState();
	}

	@Override
	public void extractRenderState(TrainEntity entity, TrainRenderState state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		state.kind = entity.kind();
		state.yaw = entity.getYRot(partialTick);
		state.pitch = entity.getXRot(partialTick);
		state.idleAnimationState.copyFrom(entity.idleAnimationState);
		state.walkAnimationState.copyFrom(entity.walkAnimationState);
		state.runAnimationState.copyFrom(entity.runAnimationState);
		state.bellAnimationState.copyFrom(entity.bellAnimationState);
	}

	@Override
	public void submit(TrainRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
			CameraRenderState camera) {
		poseStack.pushPose();
		poseStack.mulPose(Axis.YP.rotationDegrees(180 - state.yaw));
		poseStack.mulPose(Axis.XP.rotationDegrees(-state.pitch));
		poseStack.scale(-SCALE * FITS_A_PLATFORM, -SCALE, SCALE);
		poseStack.translate(0, -MODEL_GROUND, 0);
		int overlay = OverlayTexture.NO_OVERLAY;
		switch (state.kind) {
			case LOCOMOTIVE -> {
				poseStack.translate(0, 0, -MODEL_CENTRE_Z * PIXEL);
				locomotive.setupAnim(state);
				collector.submitModel(locomotive, state, poseStack, RenderTypes.entityCutout(TEXTURE),
					state.lightCoords, overlay, state.outlineColor, null);
			}
			case COACH -> submitCar(coach, COACH_TEXTURE, state, poseStack, collector);
			case WAGON -> submitCar(wagon, WAGON_TEXTURE, state, poseStack, collector);
		}
		poseStack.popPose();
		super.submit(state, poseStack, collector, camera);
	}

	private static void submitCar(CarModel model, Identifier texture, TrainRenderState state, PoseStack poseStack,
			SubmitNodeCollector collector) {
		model.setupAnim(state);
		collector.submitModel(model, state, poseStack, RenderTypes.entityCutout(texture),
			state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor, null);
	}

	@Override
	protected AABB getBoundingBoxForCulling(TrainEntity entity) {
		double reach = entity.kind().length() / 2;
		return entity.getBoundingBox().inflate(reach, 0.5, reach);
	}
}
