package io.github.suhass3106.civilizations.client.craft;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.suhass3106.civilizations.military.craft.CraftBody;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.AABB;

public class BoxCraftRenderer extends EntityRenderer<CraftBody, CraftRenderState> {
	private static final int GREEN = 0x5C6B3C;
	private static final int DARK = 0x33382A;
	private static final int GREY = 0x8A9096;
	private static final int RED = 0xA83A32;
	private static final int WOOD = 0x8A6238;
	private static final int DECK = 0xB08A58;
	private static final int WHITE = 0xD8D4C8;

	private static final List<Box> TANK_HULL = List.of(
		new Box(-1.6, 0, -3, -1, 1, 3, DARK),
		new Box(1, 0, -3, 1.6, 1, 3, DARK),
		new Box(-1, 0.3, -2.8, 1, 1.4, 2.8, GREEN));
	private static final List<Box> TANK_TURRET = List.of(
		new Box(-0.9, 1.4, -1.2, 0.9, 2.3, 1, GREEN),
		new Box(-0.12, 1.75, 1, 0.12, 1.99, 4, DARK));
	private static final List<Box> AIRCRAFT = List.of(
		new Box(-0.6, 0.5, -4, 0.6, 1.6, 3.6, GREY),
		new Box(-5, 0.9, 0, 5, 1.05, 1.8, GREY),
		new Box(-1.8, 1.2, -4, 1.8, 1.3, -3, GREY),
		new Box(-0.08, 1.6, -4, 0.08, 2.6, -3, RED),
		new Box(-0.15, 0.95, 3.6, 0.15, 1.25, 4, DARK),
		new Box(-1.3, 0, 0.8, -1.1, 0.9, 1.2, DARK),
		new Box(1.1, 0, 0.8, 1.3, 0.9, 1.2, DARK));

	private record Box(double x0, double y0, double z0, double x1, double y1, double z1, int rgb) {
	}

	public BoxCraftRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public CraftRenderState createRenderState() {
		return new CraftRenderState();
	}

	@Override
	public void extractRenderState(CraftBody entity, CraftRenderState state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		state.sample = entity.sample();
		state.length = entity.length();
		state.yaw = entity.getYRot(partialTick);
		state.pitch = entity.getXRot(partialTick);
		state.roll = entity.roll(partialTick);
		state.lookYaw = entity.getFirstPassenger() == null ? state.yaw : entity.getFirstPassenger().getYRot(partialTick);
	}

	@Override
	public void submit(CraftRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
			CameraRenderState camera) {
		poseStack.pushPose();
		poseStack.mulPose(Axis.YP.rotationDegrees(-state.yaw));
		poseStack.mulPose(Axis.XP.rotationDegrees(state.pitch));
		poseStack.mulPose(Axis.ZP.rotationDegrees(state.roll));
		switch (state.sample) {
			case TANK -> {
				submit(TANK_HULL, poseStack, collector);
				poseStack.mulPose(Axis.YP.rotationDegrees(state.yaw - state.lookYaw));
				submit(TANK_TURRET, poseStack, collector);
			}
			case AIRCRAFT -> submit(AIRCRAFT, poseStack, collector);
			case SHIP -> submit(ship(state.length / 2.0, state.sample.width() / 2), poseStack, collector);
		}
		poseStack.popPose();
		super.submit(state, poseStack, collector, camera);
	}

	private static List<Box> ship(double halfLength, double halfWidth) {
		double bow = halfLength - halfWidth;
		return List.of(
			new Box(-halfWidth, -1.5, -halfLength, halfWidth, 1.9, bow, WOOD),
			new Box(-halfWidth / 2, -1.5, bow, halfWidth / 2, 1.9, halfLength, WOOD),
			new Box(-halfWidth, 1.9, -halfLength, halfWidth, 2, bow, DECK),
			new Box(-halfWidth / 2, 1.9, bow, halfWidth / 2, 2, halfLength, DECK),
			new Box(-0.3, 2, -halfLength / 3 - 0.3, 0.3, 14, -halfLength / 3 + 0.3, WOOD),
			new Box(-halfWidth, 6, -halfLength / 3 + 0.3, halfWidth, 13, -halfLength / 3 + 0.4, WHITE));
	}

	private static void submit(List<Box> boxes, PoseStack poseStack, SubmitNodeCollector collector) {
		collector.submitCustomGeometry(poseStack, RenderTypes.debugQuads(),
			(pose, consumer) -> boxes.forEach(box -> draw(pose, consumer, box)));
	}

	private static void draw(PoseStack.Pose pose, VertexConsumer consumer, Box box) {
		float x0 = (float) box.x0();
		float y0 = (float) box.y0();
		float z0 = (float) box.z0();
		float x1 = (float) box.x1();
		float y1 = (float) box.y1();
		float z1 = (float) box.z1();
		quad(pose, consumer, shade(box.rgb(), 0.5F), x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
		quad(pose, consumer, shade(box.rgb(), 1F), x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
		quad(pose, consumer, shade(box.rgb(), 0.8F), x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0);
		quad(pose, consumer, shade(box.rgb(), 0.8F), x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
		quad(pose, consumer, shade(box.rgb(), 0.65F), x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
		quad(pose, consumer, shade(box.rgb(), 0.65F), x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1);
	}

	private static int shade(int rgb, float light) {
		int red = (int) ((rgb >> 16 & 0xFF) * light);
		int green = (int) ((rgb >> 8 & 0xFF) * light);
		int blue = (int) ((rgb & 0xFF) * light);
		return 0xFF000000 | red << 16 | green << 8 | blue;
	}

	private static void quad(PoseStack.Pose pose, VertexConsumer consumer, int colour, float... corners) {
		for (int i = 0; i < corners.length; i += 3) {
			consumer.addVertex(pose, corners[i], corners[i + 1], corners[i + 2]).setColor(colour);
		}
	}

	@Override
	protected AABB getBoundingBoxForCulling(CraftBody entity) {
		return entity.getBoundingBox().inflate(entity.length() / 2.0 + 2, 14, entity.length() / 2.0 + 2);
	}
}
