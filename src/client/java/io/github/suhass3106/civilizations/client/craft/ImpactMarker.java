package io.github.suhass3106.civilizations.client.craft;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.suhass3106.civilizations.client.craft.GunnerView.Sight;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.Vec3;

final class ImpactMarker {
	private static final int CORNERS = 32;
	private static final float WIDTH = 4;
	private static final double ABOVE_THE_GROUND = 0.15;
	private static final double CROSS = 0.6;
	private static final int COLOUR = 0xFFFF5A3C;
	private static final double TICKS_BETWEEN = 2;
	private static final double A_JUMP = 24;

	private ImpactMarker() {
	}

	static void register() {
		LevelRenderEvents.COLLECT_SUBMITS.register(ImpactMarker::collect);
	}

	static Optional<Vec3> place(Sight sight, long now, float partialTick) {
		double part = Math.clamp((now - sight.at() + partialTick) / TICKS_BETWEEN, 0, 1);
		return sight.now().impact().map(place -> sight.before().filter(old -> old.distanceTo(place) < A_JUMP)
			.map(old -> old.lerp(place, part)).orElse(place));
	}

	static Optional<Vec3> place(float partialTick) {
		return GunnerView.sight().flatMap(sight ->
			place(sight, Minecraft.getInstance().level.getGameTime(), partialTick));
	}

	private static void collect(LevelRenderContext context) {
		float radius = GunnerView.sight().map(sight -> sight.now().radius()).orElse(0F);
		if (radius <= 0) {
			return;
		}
		Vec3 camera = context.levelState().cameraRenderState.pos;
		place(Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false)).ifPresent(place -> {
			List<Vec3> lines = lines(place.subtract(camera).add(0, ABOVE_THE_GROUND, 0), radius);
			context.submitNodeCollector().submitCustomGeometry(context.poseStack(), RenderTypes.lines(),
				(pose, consumer) -> draw(pose, consumer, lines));
		});
	}

	static List<Vec3> lines(Vec3 middle, double radius) {
		List<Vec3> ends = new ArrayList<>();
		for (int corner = 0; corner < CORNERS; corner++) {
			ends.add(onTheRing(middle, radius, corner));
			ends.add(onTheRing(middle, radius, corner + 1));
		}
		ends.addAll(List.of(middle.add(-CROSS, 0, 0), middle.add(CROSS, 0, 0), middle.add(0, 0, -CROSS),
			middle.add(0, 0, CROSS)));
		return ends;
	}

	private static Vec3 onTheRing(Vec3 middle, double radius, int corner) {
		double angle = 2 * Math.PI * corner / CORNERS;
		return middle.add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
	}

	private static void draw(PoseStack.Pose pose, VertexConsumer consumer, List<Vec3> ends) {
		for (int i = 0; i < ends.size(); i += 2) {
			Vec3 along = ends.get(i + 1).subtract(ends.get(i)).normalize();
			for (Vec3 end : ends.subList(i, i + 2)) {
				consumer.addVertex(pose, (float) end.x, (float) end.y, (float) end.z).setColor(COLOUR)
					.setNormal(pose, (float) along.x, (float) along.y, (float) along.z).setLineWidth(WIDTH);
			}
		}
	}
}
