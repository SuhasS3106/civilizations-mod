package io.github.suhass3106.civilizations.client.craft;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.military.craft.Exhausts;
import io.github.suhass3106.civilizations.sim.military.craft.ExhaustFlame;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;

final class FlameRenderer {
	private static final Identifier TEXTURE =
		Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "textures/entity/exhaust_flame.png");
	private static final int FRAMES = 4;
	private static final float ROWS = 2 * FRAMES + 1;
	private static final float DISC = 0.25F;
	private static final int PLANES = 3;
	private static final float WIDER = 1.15F;
	private static final float FLICKER = 0.08F;
	private static final float FLICKER_SPEED = 2.3F;
	private static final float RING_START = 0.12F;
	private static final float RING_STEP = 0.15F;
	private static final float SMALLER_RING = 0.14F;
	private static final float OFF_THE_NOZZLE = 0.02F;

	private record Corner(float x, float y, float z, float u, float v) {
	}

	private FlameRenderer() {
	}

	static void submit(PoseStack poseStack, SubmitNodeCollector collector, Exhausts exhausts, ExhaustFlame flame,
			float age) {
		if (!flame.isVisible()) {
			return;
		}
		collector.submitCustomGeometry(poseStack, RenderTypes.eyes(TEXTURE), (pose, buffer) -> {
			for (int i = 0; i < exhausts.places().size(); i++) {
				draw(pose, buffer, exhausts.places().get(i), (float) exhausts.radius(), flame, age + i * FRAMES / 2F);
			}
		});
	}

	private static void draw(PoseStack.Pose pose, VertexConsumer buffer, Vec3d place, float radius, ExhaustFlame flame,
			float age) {
		int colour = Math.round((float) flame.brightness() * 255) << 24 | 0xFFFFFF;
		float x = (float) place.x();
		float y = (float) place.y();
		float z = (float) place.z() + OFF_THE_NOZZLE;
		float length = (float) flame.length() * radius * (1 + Mth.sin(age * FLICKER_SPEED) * FLICKER);
		int frame = Math.floorMod((int) age, FRAMES) + (flame.boosts() ? FRAMES : 0);
		float top = frame / ROWS;
		float bottom = (frame + 1) / ROWS;
		for (int plane = 0; plane < PLANES; plane++) {
			float turn = Mth.PI * plane / PLANES;
			float dx = Mth.cos(turn) * radius * WIDER;
			float dy = Mth.sin(turn) * radius * WIDER;
			bothSides(pose, buffer, colour, new Corner(x - dx, y - dy, z, 0, top),
				new Corner(x - dx, y - dy, z + length, 1, top), new Corner(x + dx, y + dy, z + length, 1, bottom),
				new Corner(x + dx, y + dy, z, 0, bottom));
		}
		disc(pose, buffer, colour, x, y, z, radius, 0);
		for (int ring = 0; ring < flame.rings(); ring++) {
			disc(pose, buffer, colour, x, y, z + length * (RING_START + ring * RING_STEP),
				radius * (1 - ring * SMALLER_RING), DISC);
		}
	}

	private static void disc(PoseStack.Pose pose, VertexConsumer buffer, int colour, float x, float y, float z,
			float radius, float left) {
		float top = (ROWS - 1) / ROWS;
		bothSides(pose, buffer, colour, new Corner(x - radius, y - radius, z, left, top),
			new Corner(x + radius, y - radius, z, left + DISC, top), new Corner(x + radius, y + radius, z, left + DISC, 1),
			new Corner(x - radius, y + radius, z, left, 1));
	}

	private static void bothSides(PoseStack.Pose pose, VertexConsumer buffer, int colour, Corner a, Corner b, Corner c,
			Corner d) {
		for (Corner corner : new Corner[] {a, b, c, d, d, c, b, a}) {
			buffer.addVertex(pose, corner.x(), corner.y(), corner.z()).setColor(colour).setUv(corner.u(), corner.v())
				.setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
		}
	}
}
