package io.github.suhass3106.civilizations.client.train;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.rail.train.CarKind;
import io.github.suhass3106.civilizations.train.TrainEntity;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Unit;
import net.minecraft.world.phys.AABB;

public class TrainRenderer extends EntityRenderer<TrainEntity, TrainRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(
		Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "train"), "main");
	public static final ModelLayerLocation COACH_BOX = new ModelLayerLocation(
		Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "train"), "coach_box");
	public static final ModelLayerLocation WAGON_BOX = new ModelLayerLocation(
		Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "train"), "wagon_box");
	public static final ModelLayerLocation COACH_GLASS_LAYER = new ModelLayerLocation(
		Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "train"), "coach_glass");
	public static final ModelLayerLocation COACH_LAMP_LAYER = new ModelLayerLocation(
		Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "train"), "coach_lamps");
	private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(
		CivilizationsMod.MOD_ID, "textures/entity/train.png");
	private static final Identifier COACH_SHELL = Identifier.fromNamespaceAndPath(
		CivilizationsMod.MOD_ID, "textures/entity/coach_shell.png");
	private static final Identifier COACH_GLASS = Identifier.fromNamespaceAndPath(
		CivilizationsMod.MOD_ID, "textures/entity/coach_glass.png");
	private static final Identifier COACH_LAMP = Identifier.fromNamespaceAndPath(
		CivilizationsMod.MOD_ID, "textures/entity/coach_lamp.png");
	private static final float PIXEL = 1 / 16F;
	private static final float MODEL_CENTRE_Z = 9.5F;
	private static final float MODEL_GROUND = 1.501F;
	private static final float HEIGHT = 3.1F;

	private final TrainEntityModel locomotive;
	private final Model.Simple coach;
	private final Model.Simple wagon;
	private final Model.Simple coachGlass;
	private final Model.Simple coachLamps;

	public TrainRenderer(EntityRendererProvider.Context context) {
		super(context);
		this.locomotive = new TrainEntityModel(context.bakeLayer(LAYER));
		this.coach = new Model.Simple(context.bakeLayer(COACH_BOX), RenderTypes::entityCutout);
		this.coachGlass = new Model.Simple(context.bakeLayer(COACH_GLASS_LAYER), RenderTypes::entityTranslucent);
		this.coachLamps = new Model.Simple(context.bakeLayer(COACH_LAMP_LAYER), RenderTypes::eyes);
		this.wagon = new Model.Simple(context.bakeLayer(WAGON_BOX), RenderTypes::entityCutout);
		this.shadowRadius = 1.5F;
	}

	public static LayerDefinition box(CarKind kind) {
		MeshDefinition mesh = new MeshDefinition();
		float length = (float) kind.length() * 16;
		float height = kind == CarKind.WAGON ? 40 : HEIGHT * 16;
		mesh.getRoot().addOrReplaceChild("box", CubeListBuilder.create().texOffs(0, 0)
			.addBox(-17, 24 - height, -length / 2, 34, height, length), PartPose.ZERO);
		return LayerDefinition.create(mesh, 1024, 1024);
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
		poseStack.scale(-1, -1, 1);
		poseStack.translate(0, -MODEL_GROUND, 0);
		int overlay = OverlayTexture.NO_OVERLAY;
		switch (state.kind) {
			case LOCOMOTIVE -> {
				poseStack.translate(0, 0, -MODEL_CENTRE_Z * PIXEL);
				locomotive.setupAnim(state);
				collector.submitModel(locomotive, state, poseStack, RenderTypes.entityCutout(TEXTURE),
					state.lightCoords, overlay, state.outlineColor, null);
			}
			case COACH -> {
				collector.submitModel(coach, Unit.INSTANCE, poseStack, RenderTypes.entityCutout(COACH_SHELL),
					state.lightCoords, overlay, state.outlineColor, null);
				collector.submitModel(coachGlass, Unit.INSTANCE, poseStack, RenderTypes.entityTranslucent(COACH_GLASS),
					state.lightCoords, overlay, state.outlineColor, null);
				collector.submitModel(coachLamps, Unit.INSTANCE, poseStack, RenderTypes.eyes(COACH_LAMP),
					LightCoordsUtil.FULL_BRIGHT, overlay, state.outlineColor, null);
			}
			case WAGON -> collector.submitModel(wagon, Unit.INSTANCE, poseStack, RenderTypes.entityCutout(TEXTURE),
				state.lightCoords, overlay, state.outlineColor, null);
		}
		poseStack.popPose();
		super.submit(state, poseStack, collector, camera);
	}

	@Override
	protected AABB getBoundingBoxForCulling(TrainEntity entity) {
		double reach = entity.kind().length() / 2;
		return entity.getBoundingBox().inflate(reach, 0.5, reach);
	}
}
