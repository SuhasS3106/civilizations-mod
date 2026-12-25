package io.github.suhass3106.civilizations.client.gate;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.block.GateBlock;
import io.github.suhass3106.civilizations.block.GateBlockEntity;
import io.github.suhass3106.civilizations.generated.GateAnimations;
import io.github.suhass3106.civilizations.generated.GateModel;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.phys.Vec3;

public final class GateRenderer implements BlockEntityRenderer<GateBlockEntity, GateRenderer.State> {
	private static final ModelLayerLocation LAYER =
		new ModelLayerLocation(Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "gate"), "main");
	private static final Identifier TEXTURE =
		Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "textures/entity/gate.png");
	private static final float MODEL_WIDTH = 5;
	private static final float MODEL_HEIGHT = 6;
	private static final float MODEL_GROUND = 1.5F;
	private static final int VIEW_DISTANCE = 128;

	private final Wings wings;

	public static final class State extends BlockEntityRenderState {
		private final AnimationState opening = new AnimationState();
		private final AnimationState closing = new AnimationState();
		private float age;
		private int width = 1;
		private int height = 1;
		private boolean alongX = true;
	}

	private static final class Wings extends Model<State> {
		private final KeyframeAnimation open;
		private final KeyframeAnimation close;

		Wings(ModelPart root) {
			super(root, RenderTypes::entityCutout);
			open = GateAnimations.OPEN.bake(root);
			close = GateAnimations.CLOSE.bake(root);
		}

		@Override
		public void setupAnim(State state) {
			super.setupAnim(state);
			open.apply(state.opening, state.age);
			close.apply(state.closing, state.age);
		}
	}

	private GateRenderer(BlockEntityRendererProvider.Context context) {
		wings = new Wings(context.bakeLayer(LAYER));
	}

	public static void register() {
		ModelLayerRegistry.registerModelLayer(LAYER, GateModel::createBodyLayer);
		BlockEntityRendererRegistry.register(GateBlockEntity.TYPE, GateRenderer::new);
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(GateBlockEntity gate, State state, float partialTick, Vec3 camera,
			ModelFeatureRenderer.CrumblingOverlay breaking) {
		BlockEntityRenderer.super.extractRenderState(gate, state, partialTick, camera, breaking);
		state.opening.copyFrom(gate.opening);
		state.closing.copyFrom(gate.closing);
		state.age = gate.age() + partialTick;
		state.width = gate.width();
		state.height = gate.height();
		state.alongX = gate.getBlockState().getValue(GateBlock.AXIS) == Direction.Axis.X;
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		poseStack.pushPose();
		float half = state.width / 2F;
		poseStack.translate(state.alongX ? half : 0.5F, 0, state.alongX ? 0.5F : half);
		if (!state.alongX) {
			poseStack.mulPose(Axis.YP.rotationDegrees(90));
		}
		poseStack.scale(state.width / MODEL_WIDTH, state.height / MODEL_HEIGHT, 1);
		poseStack.scale(-1, -1, 1);
		poseStack.translate(0, -MODEL_GROUND, 0);
		collector.submitModel(wings, state, poseStack, TEXTURE, state.lightCoords, OverlayTexture.NO_OVERLAY, 0,
			state.breakProgress);
		poseStack.popPose();
	}

	@Override
	public boolean shouldRenderOffScreen() {
		return true;
	}

	@Override
	public int getViewDistance() {
		return VIEW_DISTANCE;
	}
}
