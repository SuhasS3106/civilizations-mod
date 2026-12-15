package io.github.suhass3106.civilizations.client.debug;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.suhass3106.civilizations.network.BuilderDebugPayload;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

public final class BuilderDebugClient {
	public static final int SCAFFOLD_YELLOW = 0xFFEB3B;
	private static final int OPAQUE = 0xFF000000;
	private static final int FILL_ALPHA = 0xB0000000;
	private static final float INFLATE = 0.004F;
	private static volatile Map<Integer, Integer> colours = Map.of();
	private static volatile Map<BlockPos, Integer> blocks = Map.of();

	private BuilderDebugClient() {
	}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(BuilderDebugPayload.TYPE, (payload, context) -> accept(payload));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> accept(BuilderDebugPayload.off()));
		LevelRenderEvents.COLLECT_SUBMITS.register(BuilderDebugClient::collect);
	}

	public static OptionalInt colourOf(int entityId) {
		Integer colour = colours.get(entityId);
		return colour == null ? OptionalInt.empty() : OptionalInt.of(colour);
	}

	private static void accept(BuilderDebugPayload payload) {
		Map<Integer, Integer> nextColours = new HashMap<>();
		Map<BlockPos, Integer> nextBlocks = new HashMap<>();
		if (payload.enabled()) {
			for (BlockPos pos : payload.scaffolding()) {
				nextBlocks.put(pos, SCAFFOLD_YELLOW);
			}
			for (BuilderDebugPayload.Marker marker : payload.builders()) {
				nextColours.put(marker.entityId(), marker.colour());
				marker.target().ifPresent(pos -> nextBlocks.put(pos, marker.colour()));
			}
		}
		colours = Map.copyOf(nextColours);
		blocks = Map.copyOf(nextBlocks);
	}

	private static void collect(LevelRenderContext context) {
		Map<BlockPos, Integer> current = blocks;
		if (current.isEmpty()) {
			return;
		}
		Vec3 camera = context.levelState().cameraRenderState.pos;
		PoseStack pose = context.poseStack();
		pose.pushPose();
		pose.translate(-camera.x, -camera.y, -camera.z);
		List<Map.Entry<BlockPos, Integer>> entries = List.copyOf(current.entrySet());
		context.submitNodeCollector().submitCustomGeometry(pose, RenderTypes.debugQuads(), (p, consumer) -> {
			for (Map.Entry<BlockPos, Integer> entry : entries) {
				cube(p, consumer, entry.getKey(), FILL_ALPHA | entry.getValue());
			}
		});
		pose.popPose();
	}

	private static void cube(PoseStack.Pose pose, VertexConsumer consumer, BlockPos at, int colour) {
		float x0 = at.getX() - INFLATE;
		float y0 = at.getY() - INFLATE;
		float z0 = at.getZ() - INFLATE;
		float x1 = at.getX() + 1 + INFLATE;
		float y1 = at.getY() + 1 + INFLATE;
		float z1 = at.getZ() + 1 + INFLATE;
		quad(pose, consumer, colour, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
		quad(pose, consumer, colour, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
		quad(pose, consumer, colour, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0);
		quad(pose, consumer, colour, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
		quad(pose, consumer, colour, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
		quad(pose, consumer, colour, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1);
	}

	private static void quad(PoseStack.Pose pose, VertexConsumer consumer, int colour, float ax, float ay, float az,
			float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz) {
		consumer.addVertex(pose, ax, ay, az).setColor(colour);
		consumer.addVertex(pose, bx, by, bz).setColor(colour);
		consumer.addVertex(pose, cx, cy, cz).setColor(colour);
		consumer.addVertex(pose, dx, dy, dz).setColor(colour);
	}

	public static int opaque(int colour) {
		return OPAQUE | colour;
	}
}
