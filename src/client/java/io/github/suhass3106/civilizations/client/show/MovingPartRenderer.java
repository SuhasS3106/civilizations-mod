package io.github.suhass3106.civilizations.client.show;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.suhass3106.civilizations.block.MovingPart;
import io.github.suhass3106.civilizations.block.MovingPartBlock;
import io.github.suhass3106.civilizations.block.MovingPartBlockEntity;
import io.github.suhass3106.civilizations.construction.MovingParts;
import io.github.suhass3106.civilizations.sim.show.PartMoment;
import io.github.suhass3106.civilizations.sim.show.PartPlace;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class MovingPartRenderer implements BlockEntityRenderer<MovingPartBlockEntity, MovingPartRenderer.State> {
	private static final float QUARTER_TURN = 90;
	private static final float MIDDLE = 0.5F;
	private static final int WHITE = 0xFFFFFFFF;

	private record Drawn(float[] mesh, Vec3 joint, PartPlace place, boolean glows) {
	}

	public static final class State extends BlockEntityRenderState {
		private final List<Drawn> drawn = new ArrayList<>();
		private float facing;
	}

	private MovingPartRenderer() {
	}

	public static void register() {
		BlockEntityRendererRegistry.register(MovingPartBlockEntity.TYPE, context -> new MovingPartRenderer());
		LoadedParts.register();
		PartVoices.register();
		PartEffects.register();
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
		state.drawn.clear();
		if (level == null || !LoadedParts.isDrawn(part)) {
			return;
		}
		MovingPart kind = part.part();
		state.facing = MovingParts.turns(part.getBlockState().getValue(MovingPartBlock.FACING)) * QUARTER_TURN;
		PartMoment now = part.clock().at(partialTick, level.getOverworldClockTime(), level.getRainLevel(partialTick),
			state.facing);
		add(state, kind, Vec3.ZERO, now);
		kind.limbs().forEach(limb -> add(state, limb.part(), new Vec3(limb.x(), limb.y(), limb.z()), now));
	}

	private static void add(State state, MovingPart part, Vec3 joint, PartMoment now) {
		PartPlace moved = part.move().place().apply(now);
		PartPlace place = LoadedParts.moves() || !moved.drawn() ? moved : PartPlace.REST;
		if (place.drawn()) {
			state.drawn.add(new Drawn(PartMesh.of(part), joint, place, part.glows()));
		}
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		poseStack.pushPose();
		poseStack.translate(MIDDLE, MIDDLE, MIDDLE);
		poseStack.mulPose(Axis.YP.rotationDegrees(-state.facing));
		for (Drawn one : state.drawn) {
			submit(one, one.glows ? LightCoordsUtil.FULL_BRIGHT : state.lightCoords, poseStack, collector);
		}
		poseStack.popPose();
	}

	private static void submit(Drawn one, int light, PoseStack poseStack, SubmitNodeCollector collector) {
		PartPlace place = one.place;
		poseStack.pushPose();
		poseStack.translate(one.joint.x + place.moveX(), one.joint.y + place.moveY(), one.joint.z + place.moveZ());
		poseStack.mulPose(Axis.YP.rotationDegrees((float) place.turnY()));
		poseStack.mulPose(Axis.XP.rotationDegrees((float) place.turnX()));
		poseStack.mulPose(Axis.ZP.rotationDegrees((float) place.turnZ()));
		float[] mesh = one.mesh;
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
