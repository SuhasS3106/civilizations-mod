package io.github.suhass3106.civilizations.client.military;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.suhass3106.civilizations.network.TelegraphWires;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLevelEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class TelegraphWireRenderer {
	private static final int COLOUR = 0xFF2B2622;
	private static final float WIDTH = 2;

	private static List<List<Vec3>> wires = List.of();

	private TelegraphWireRenderer() {
	}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(TelegraphWires.TYPE, (payload, context) ->
			wires = payload.spans().stream().flatMap(span -> span.wires().stream()).toList());
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> wires = List.of()));
		ClientLevelEvents.AFTER_CLIENT_LEVEL_CHANGE.register((client, level) -> {
			if (level.dimension() != Level.OVERWORLD) {
				wires = List.of();
			}
		});
		LevelRenderEvents.COLLECT_SUBMITS.register(TelegraphWireRenderer::collect);
	}

	private static void collect(LevelRenderContext context) {
		if (wires.isEmpty() || Minecraft.getInstance().level.dimension() != Level.OVERWORLD) {
			return;
		}
		Vec3 camera = context.levelState().cameraRenderState.pos;
		List<List<Vec3>> drawn = wires;
		context.submitNodeCollector().submitCustomGeometry(context.poseStack(), RenderTypes.lines(), (pose, consumer) ->
			drawn.forEach(wire -> draw(pose, consumer, wire, camera)));
	}

	private static void draw(PoseStack.Pose pose, VertexConsumer consumer, List<Vec3> wire, Vec3 camera) {
		for (int piece = 1; piece < wire.size(); piece++) {
			Vec3 from = wire.get(piece - 1).subtract(camera);
			Vec3 to = wire.get(piece).subtract(camera);
			Vec3 along = to.subtract(from).normalize();
			for (Vec3 end : List.of(from, to)) {
				consumer.addVertex(pose, (float) end.x, (float) end.y, (float) end.z).setColor(COLOUR)
					.setNormal(pose, (float) along.x, (float) along.y, (float) along.z).setLineWidth(WIDTH);
			}
		}
	}
}
