package io.github.suhass3106.civilizations.client.placement;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.suhass3106.civilizations.construction.TemplateTransform;
import io.github.suhass3106.civilizations.network.CivPayloads.PlacementStart;
import io.github.suhass3106.civilizations.network.CivPayloads.PlacementVerdict;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.placement.EntranceSide;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;

public final class GhostRenderer {
	private static final int GREEN = 0x6655FF55;
	private static final int RED = 0x66FF5555;
	private static final int AMBER = 0x66FFAA00;
	private static final int PENDING = 0x66AAAAAA;
	private static final int LINE_GREEN = 0xFF55FF55;
	private static final int LINE_RED = 0xFFFF5555;
	private static final int LINE_WHITE = 0xFFFFFFFF;
	private static final float LINE_WIDTH = 2.0F;
	private static final float DASH = 0.5F;
	private static final float BLOCK_GROUND_OFFSET = 0.015F;
	private static final float GROUND_OFFSET = 1.025F;
	private static final float BLOCKER_HEIGHT = 6.0F;

	private static final float ARROW_START = 0.5F;
	private static final float ARROW_TIP = 1.5F;
	private static final float ARROW_HEAD = 0.4F;
	private static final float ARROW_HALF_WIDTH = 0.3F;

	private static final GhostMesh MESH = new GhostMesh();
	private static final RenderType BLOCKS = RenderType.create("civ_ghost_blocks",
		RenderSetup.builder(RenderPipelines.ENTITY_TRANSLUCENT_CULL)
			.withTexture("Sampler0", TextureAtlas.LOCATION_BLOCKS)
			.useLightmap()
			.useOverlay()
			.sortOnUpload()
			.setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
			.createRenderSetup());

	private GhostRenderer() {
	}

	public static void register() {
		LevelRenderEvents.COLLECT_SUBMITS.register(GhostRenderer::collect);
	}

	private static void collect(LevelRenderContext context) {
		PlacementSession session = PlacementSession.get();
		if (!session.active() || session.origin() == null) {
			return;
		}
		PlacementStart start = session.start();
		int rotation = session.rotation();
		float[] vertices = MESH.vertices(start, rotation);
		Optional<PlacementVerdict> verdict = session.currentVerdict();
		int fill = session.armed() ? AMBER : verdict.map(v -> v.problems().isEmpty() ? GREEN : RED).orElse(PENDING);
		int entranceColour = verdict
			.map(v -> v.problems().contains("NOT_ON_ROAD") || v.problems().contains("NO_PATH") ? LINE_RED : LINE_GREEN)
			.orElse(LINE_WHITE);
		BlockPos entrance = TemplateTransform.rotate(start.entrance(), rotation);
		float[] bounds = bounds(start, rotation);
		Vec3 camera = context.levelState().cameraRenderState.pos;
		BlockPos origin = session.shownOrigin();
		PoseStack pose = context.poseStack();
		pose.pushPose();
		pose.translate(origin.getX() - camera.x, origin.getY() - camera.y, origin.getZ() - camera.z);
		Optional<Pos> outward = EntranceSide.outward(TemplateTransform.footprint(start.size(), rotation),
			Positions.toPos(entrance));
		pose.pushPose();
		pose.translate(0.0F, BLOCK_GROUND_OFFSET, 0.0F);
		context.submitNodeCollector().submitCustomGeometry(pose, BLOCKS, (p, consumer) -> blocks(p, consumer, vertices, fill));
		pose.popPose();
		context.submitNodeCollector().submitCustomGeometry(pose, RenderTypes.lines(), (p, consumer) -> {
			dashedRectangle(p, consumer, bounds, start.buffer());
			box(p, consumer, entrance, entranceColour);
			outward.ifPresent(side -> arrow(p, consumer, entrance, side, entranceColour));
			verdict.ifPresent(v -> {
				int trackColour = v.problems().contains("TRACKS_BLOCKED") ? LINE_RED : LINE_WHITE;
				areas(p, consumer, v.trackBoxes(), origin, 0, trackColour);
				areas(p, consumer, v.blockerBoxes(), origin, BLOCKER_HEIGHT, LINE_RED);
				areas(p, consumer, v.pathBoxes(), origin, 0, LINE_GREEN);
			});
		});
		pose.popPose();
	}

	private static void areas(PoseStack.Pose pose, VertexConsumer consumer, List<BlockPos> corners, BlockPos origin,
			float height, int colour) {
		for (int i = 0; i + 1 < corners.size(); i += 2) {
			BlockPos min = corners.get(i);
			BlockPos max = corners.get(i + 1);
			float x0 = min.getX() - origin.getX();
			float z0 = min.getZ() - origin.getZ();
			float x1 = max.getX() + 1 - origin.getX();
			float z1 = max.getZ() + 1 - origin.getZ();
			float y0 = min.getY() - origin.getY() + GROUND_OFFSET;
			float y1 = y0 + height;
			for (float y : height > 0 ? new float[] {y0, y1} : new float[] {y0}) {
				line(pose, consumer, x0, y, z0, x1, y, z0, colour);
				line(pose, consumer, x1, y, z0, x1, y, z1, colour);
				line(pose, consumer, x1, y, z1, x0, y, z1, colour);
				line(pose, consumer, x0, y, z1, x0, y, z0, colour);
			}
			if (height > 0) {
				line(pose, consumer, x0, y0, z0, x0, y1, z0, colour);
				line(pose, consumer, x1, y0, z0, x1, y1, z0, colour);
				line(pose, consumer, x1, y0, z1, x1, y1, z1, colour);
				line(pose, consumer, x0, y0, z1, x0, y1, z1, colour);
			}
		}
	}

	private static void blocks(PoseStack.Pose pose, VertexConsumer consumer, float[] vertices, int fill) {
		for (int i = 0; i < vertices.length; i += GhostMesh.FLOATS_PER_VERTEX) {
			consumer.addVertex(pose, vertices[i], vertices[i + 1], vertices[i + 2])
				.setColor(fill)
				.setUv(vertices[i + 3], vertices[i + 4])
				.setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(LightCoordsUtil.FULL_BRIGHT)
				.setNormal(pose, vertices[i + 5], vertices[i + 6], vertices[i + 7]);
		}
	}

	private static void arrow(PoseStack.Pose pose, VertexConsumer consumer, BlockPos entrance, Pos side, int colour) {
		float cx = entrance.getX() + 0.5F;
		float cz = entrance.getZ() + 0.5F;
		float dx = side.x();
		float dz = side.z();
		float tipX = cx + dx * ARROW_TIP;
		float tipZ = cz + dz * ARROW_TIP;
		float backX = tipX - dx * ARROW_HEAD;
		float backZ = tipZ - dz * ARROW_HEAD;
		line(pose, consumer, cx + dx * ARROW_START, GROUND_OFFSET, cz + dz * ARROW_START, tipX, GROUND_OFFSET, tipZ, colour);
		line(pose, consumer, tipX, GROUND_OFFSET, tipZ, backX + dz * ARROW_HALF_WIDTH, GROUND_OFFSET,
			backZ + dx * ARROW_HALF_WIDTH, colour);
		line(pose, consumer, tipX, GROUND_OFFSET, tipZ, backX - dz * ARROW_HALF_WIDTH, GROUND_OFFSET,
			backZ - dx * ARROW_HALF_WIDTH, colour);
	}

	private static float[] bounds(PlacementStart start, int rotation) {
		Set<Pos> footprint = TemplateTransform.footprint(start.size(), rotation);
		float minX = footprint.stream().mapToInt(Pos::x).min().orElse(0);
		float maxX = footprint.stream().mapToInt(Pos::x).max().orElse(0) + 1;
		float minZ = footprint.stream().mapToInt(Pos::z).min().orElse(0);
		float maxZ = footprint.stream().mapToInt(Pos::z).max().orElse(0) + 1;
		return new float[] {minX, minZ, maxX, maxZ};
	}

	private static void dashedRectangle(PoseStack.Pose pose, VertexConsumer consumer, float[] bounds, int buffer) {
		float x0 = bounds[0] - buffer;
		float z0 = bounds[1] - buffer;
		float x1 = bounds[2] + buffer;
		float z1 = bounds[3] + buffer;
		dashedLine(pose, consumer, x0, z0, x1, z0);
		dashedLine(pose, consumer, x0, z1, x1, z1);
		dashedLine(pose, consumer, x0, z0, x0, z1);
		dashedLine(pose, consumer, x1, z0, x1, z1);
	}

	private static void dashedLine(PoseStack.Pose pose, VertexConsumer consumer, float x0, float z0, float x1, float z1) {
		float length = Math.max(Math.abs(x1 - x0), Math.abs(z1 - z0));
		float dx = (x1 - x0) / length;
		float dz = (z1 - z0) / length;
		for (float t = 0; t < length; t += 2 * DASH) {
			float end = Math.min(t + DASH, length);
			line(pose, consumer, x0 + dx * t, GROUND_OFFSET, z0 + dz * t, x0 + dx * end, GROUND_OFFSET, z0 + dz * end,
				LINE_WHITE);
		}
	}

	private static void box(PoseStack.Pose pose, VertexConsumer consumer, BlockPos at, int colour) {
		float x = at.getX();
		float y = at.getY();
		float z = at.getZ();
		for (int i = 0; i < 2; i++) {
			line(pose, consumer, x, y + i, z, x + 1, y + i, z, colour);
			line(pose, consumer, x, y + i, z + 1, x + 1, y + i, z + 1, colour);
			line(pose, consumer, x, y + i, z, x, y + i, z + 1, colour);
			line(pose, consumer, x + 1, y + i, z, x + 1, y + i, z + 1, colour);
		}
		for (int dx = 0; dx < 2; dx++) {
			for (int dz = 0; dz < 2; dz++) {
				line(pose, consumer, x + dx, y, z + dz, x + dx, y + 1, z + dz, colour);
			}
		}
	}

	private static void line(PoseStack.Pose pose, VertexConsumer consumer, float x0, float y0, float z0, float x1,
			float y1, float z1, int colour) {
		float nx = x1 - x0;
		float ny = y1 - y0;
		float nz = z1 - z0;
		float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
		consumer.addVertex(pose, x0, y0, z0).setColor(colour).setNormal(pose, nx / length, ny / length, nz / length)
			.setLineWidth(LINE_WIDTH);
		consumer.addVertex(pose, x1, y1, z1).setColor(colour).setNormal(pose, nx / length, ny / length, nz / length)
			.setLineWidth(LINE_WIDTH);
	}
}
