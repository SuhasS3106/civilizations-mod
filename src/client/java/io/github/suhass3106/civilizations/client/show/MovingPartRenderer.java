package io.github.suhass3106.civilizations.client.show;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.suhass3106.civilizations.block.MovingPart;
import io.github.suhass3106.civilizations.block.MovingPartBlock;
import io.github.suhass3106.civilizations.block.MovingPartBlockEntity;
import io.github.suhass3106.civilizations.construction.MovingParts;
import io.github.suhass3106.civilizations.sim.show.PartPlace;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class MovingPartRenderer implements BlockEntityRenderer<MovingPartBlockEntity, MovingPartRenderer.State> {
	private static final float QUARTER_TURN = 90;
	private static final float MIDDLE = 0.5F;
	private static final int WHITE = 0xFFFFFFFF;

	public static final class State extends BlockEntityRenderState {
		private float[] mesh = new float[0];
		private PartPlace place = PartPlace.HIDDEN;
		private float facing;
	}

	private MovingPartRenderer() {
	}

	public static void register() {
		BlockEntityRendererRegistry.register(MovingPartBlockEntity.TYPE, context -> new MovingPartRenderer());
		LoadedParts.register();
		PartVoices.register();
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(MovingPartBlockEntity part, State state, float partialTick, Vec3 camera,
			ModelFeatureRenderer.CrumblingOverlay breaking) {
		BlockEntityRenderer.super.extractRenderState(part, state, partialTick, camera, breaking);
		Level level = part.getLevel();
		if (level == null || !LoadedParts.isDrawn(part)) {
			state.place = PartPlace.HIDDEN;
			return;
		}
		int turns = MovingParts.turns(part.getBlockState().getValue(MovingPartBlock.FACING));
		MovingPart kind = part.part();
		state.facing = turns * QUARTER_TURN;
		state.mesh = PartMesh.of(kind);
		state.place = LoadedParts.moves() ? kind.move().place().apply(part.clock().at(partialTick,
			level.getOverworldClockTime(), level.getRainLevel(partialTick), state.facing)) : PartPlace.REST;
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		PartPlace place = state.place;
		if (!place.drawn() || state.mesh.length == 0) {
			return;
		}
		poseStack.pushPose();
		poseStack.translate(MIDDLE, MIDDLE, MIDDLE);
		poseStack.mulPose(Axis.YP.rotationDegrees(-state.facing));
		poseStack.translate(place.moveX(), place.moveY(), place.moveZ());
		poseStack.mulPose(Axis.YP.rotationDegrees((float) place.turnY()));
		poseStack.mulPose(Axis.XP.rotationDegrees((float) place.turnX()));
		poseStack.mulPose(Axis.ZP.rotationDegrees((float) place.turnZ()));
		float[] mesh = state.mesh;
		int light = state.lightCoords;
		collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(TextureAtlas.LOCATION_BLOCKS),
			(pose, consumer) -> draw(pose, consumer, mesh, light));
		poseStack.popPose();
	}

	private static void draw(PoseStack.Pose pose, VertexConsumer consumer, float[] mesh, int light) {
		for (int i = 0; i < mesh.length; i += PartMesh.FLOATS_PER_VERTEX) {
			consumer.addVertex(pose, mesh[i], mesh[i + 1], mesh[i + 2])
				.setColor(WHITE)
				.setUv(mesh[i + 3], mesh[i + 4])
				.setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(light)
				.setNormal(pose, mesh[i + 5], mesh[i + 6], mesh[i + 7]);
		}
	}

	@Override
	public boolean shouldRenderOffScreen() {
		return true;
	}

	@Override
	public int getViewDistance() {
		return MovingPart.FAR;
	}
}
