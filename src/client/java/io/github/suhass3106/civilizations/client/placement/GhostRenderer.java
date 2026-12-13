package io.github.suhass3106.civilizations.client.placement;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.suhass3106.civilizations.construction.TemplateTransform;
import io.github.suhass3106.civilizations.network.CivPayloads.PlacementStart;
import io.github.suhass3106.civilizations.network.CivPayloads.PlacementVerdict;
import io.github.suhass3106.civilizations.network.CivPayloads.TemplateBlock;
import io.github.suhass3106.civilizations.sim.Pos;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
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
	private static final float GROUND_OFFSET = 1.02F;

	private static final int[][] NEIGHBOURS = {{0, 1, 0}, {0, -1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}};
	private static final float[][] FACES = {
		{0, 1, 0, 0, 1, 1, 1, 1, 1, 1, 1, 0},
		{0, 0, 0, 1, 0, 0, 1, 0, 1, 0, 0, 1},
		{0, 0, 0, 0, 1, 0, 1, 1, 0, 1, 0, 0},
		{0, 0, 1, 1, 0, 1, 1, 1, 1, 0, 1, 1},
		{0, 0, 0, 0, 0, 1, 0, 1, 1, 0, 1, 0},
		{1, 0, 0, 1, 1, 0, 1, 1, 1, 1, 0, 1}
	};

	private static PlacementStart meshStart;
	private static int meshRotation = -1;
	private static float[] mesh = new float[0];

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
		float[] quads = meshFor(start, rotation);
		Optional<PlacementVerdict> verdict = session.currentVerdict();
		int fill = session.armed() ? AMBER : verdict.map(v -> v.problems().isEmpty() ? GREEN : RED).orElse(PENDING);
		int entranceColour = verdict
			.map(v -> v.problems().contains("NOT_ON_ROAD") ? LINE_RED : LINE_GREEN)
			.orElse(LINE_WHITE);
		BlockPos entrance = TemplateTransform.rotate(start.entrance(), rotation);
		float[] bounds = bounds(start, rotation);
		Vec3 camera = context.levelState().cameraRenderState.pos;
		BlockPos origin = session.origin();
		PoseStack pose = context.poseStack();
		pose.pushPose();
		pose.translate(origin.getX() - camera.x, origin.getY() - camera.y, origin.getZ() - camera.z);
		context.submitNodeCollector().submitCustomGeometry(pose, RenderTypes.debugQuads(), (p, consumer) -> {
			for (int i = 0; i < quads.length; i += 3) {
				consumer.addVertex(p, quads[i], quads[i + 1], quads[i + 2]).setColor(fill);
			}
		});
		context.submitNodeCollector().submitCustomGeometry(pose, RenderTypes.lines(), (p, consumer) -> {
			dashedRectangle(p, consumer, bounds, start.buffer());
			box(p, consumer, entrance, entranceColour);
		});
		pose.popPose();
	}

	private static float[] bounds(PlacementStart start, int rotation) {
		Set<Pos> footprint = TemplateTransform.footprint(start.size(), rotation);
		float minX = footprint.stream().mapToInt(Pos::x).min().orElse(0);
		float maxX = footprint.stream().mapToInt(Pos::x).max().orElse(0) + 1;
		float minZ = footprint.stream().mapToInt(Pos::z).min().orElse(0);
		float maxZ = footprint.stream().mapToInt(Pos::z).max().orElse(0) + 1;
		return new float[] {minX, minZ, maxX, maxZ};
	}

	private static float[] meshFor(PlacementStart start, int rotation) {
		if (start != meshStart || rotation != meshRotation) {
			Set<BlockPos> blocks = new HashSet<>();
			for (TemplateBlock block : start.blocks()) {
				blocks.add(TemplateTransform.rotate(block.pos(), rotation));
			}
			List<Float> out = new ArrayList<>();
			for (BlockPos block : blocks) {
				for (int face = 0; face < FACES.length; face++) {
					int[] n = NEIGHBOURS[face];
					if (!blocks.contains(block.offset(n[0], n[1], n[2]))) {
						for (int v = 0; v < 12; v += 3) {
							out.add(block.getX() + FACES[face][v]);
							out.add(block.getY() + FACES[face][v + 1]);
							out.add(block.getZ() + FACES[face][v + 2]);
						}
					}
				}
			}
			mesh = new float[out.size()];
			for (int i = 0; i < mesh.length; i++) {
				mesh[i] = out.get(i);
			}
			meshStart = start;
			meshRotation = rotation;
		}
		return mesh;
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
