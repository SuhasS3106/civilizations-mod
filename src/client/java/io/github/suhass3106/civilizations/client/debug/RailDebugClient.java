package io.github.suhass3106.civilizations.client.debug;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.suhass3106.civilizations.network.RailDebugPayload;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

public final class RailDebugClient {
	private static final int FULL_BRIGHT = 0xF000F0;
	private static final double READABLE_DISTANCE = 12;
	private static volatile List<RailDebugPayload.Label> labels = List.of();

	private RailDebugClient() {
	}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(RailDebugPayload.TYPE,
			(payload, context) -> labels = payload.enabled() ? List.copyOf(payload.labels()) : List.of());
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> labels = List.of());
		LevelRenderEvents.COLLECT_SUBMITS.register(RailDebugClient::collect);
	}

	private static void collect(LevelRenderContext context) {
		List<RailDebugPayload.Label> current = labels;
		if (current.isEmpty()) {
			return;
		}
		Vec3 camera = context.levelState().cameraRenderState.pos;
		PoseStack pose = context.poseStack();
		for (RailDebugPayload.Label label : current) {
			Vec3 at = new Vec3(label.x(), label.y(), label.z());
			float scale = (float) Math.max(1, at.distanceTo(camera) / READABLE_DISTANCE);
			pose.pushPose();
			pose.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
			pose.scale(scale, scale, scale);
			context.submitNodeCollector().submitNameTag(pose, Vec3.ZERO, 0,
				Component.literal(label.text()).withColor(label.colour()), true, FULL_BRIGHT,
				context.levelState().cameraRenderState);
			pose.popPose();
		}
	}
}
