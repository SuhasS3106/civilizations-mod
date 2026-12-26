package io.github.suhass3106.civilizations.client.military;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.military.body.Detail;
import io.github.suhass3106.civilizations.military.body.SoldierBody;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.phys.Vec3;

public final class FarSoldiers {
	private static final RenderType WHITE = RenderTypes.entityCutout(
		Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "textures/entity/debug_white.png"));
	private static final int SKIN = 0xFFBD8B72;
	private static final int CLOTH = 0xFF6B4A34;
	private static final int TROUSERS = 0xFF3F3229;
	private static final int METAL = 0xFFB9BDC2;
	private static final double LEG_SWING = 0.35;
	private static final float SWING_SPEED = 0.6662F;

	private static List<SoldierBody> distant = List.of();
	private static Set<Integer> hidden = Set.of();

	private record Figure(Vec3 feet, double cos, double sin, int light) {
		private Vec3 at(double x, double y, double z) {
			return feet.add(x * cos - z * sin, y, x * sin + z * cos);
		}

		private Vec3 direction(double x, double y, double z) {
			return new Vec3(x * cos - z * sin, y, x * sin + z * cos);
		}
	}

	private FarSoldiers() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(FarSoldiers::sort);
		LevelRenderEvents.COLLECT_SUBMITS.register(FarSoldiers::collect);
	}

	static boolean isHidden(SoldierBody soldier) {
		return hidden.contains(soldier.getId());
	}

	private static void sort(Minecraft client) {
		if (client.level == null || client.getCameraEntity() == null) {
			distant = List.of();
			hidden = Set.of();
			return;
		}
		Vec3 camera = client.getCameraEntity().position();
		List<SoldierBody> soldiers = new ArrayList<>();
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof SoldierBody soldier) {
				soldiers.add(soldier);
			}
		}
		int limit = CivilizationsMod.CONFIG.visibleSoldiers();
		Set<Integer> tooMany = new HashSet<>();
		if (soldiers.size() > limit) {
			soldiers.sort(Comparator.comparingDouble(soldier -> soldier.distanceToSqr(camera)));
			soldiers.subList(limit, soldiers.size()).forEach(soldier -> tooMany.add(soldier.getId()));
			soldiers = soldiers.subList(0, limit);
		}
		hidden = tooMany;
		distant = soldiers.stream()
			.filter(soldier -> soldier.distanceToSqr(camera) > square(Detail.GROUP.farthest() - 2)).toList();
	}

	private static double square(double number) {
		return number * number;
	}

	private static void collect(LevelRenderContext context) {
		ClientLevel level = Minecraft.getInstance().level;
		if (distant.isEmpty() || level == null) {
			return;
		}
		Vec3 camera = context.levelState().cameraRenderState.pos;
		Frustum frustum = context.levelState().cameraRenderState.cullFrustum;
		float partialTick = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
		List<SoldierBody> drawn = distant.stream()
			.filter(soldier -> !soldier.isRemoved() && !soldier.shouldRenderAtSqrDistance(soldier.distanceToSqr(camera)))
			.filter(soldier -> frustum == null || frustum.isVisible(soldier.getBoundingBox()))
			.toList();
		if (drawn.isEmpty()) {
			return;
		}
		context.submitNodeCollector().submitCustomGeometry(context.poseStack(), WHITE, (pose, consumer) ->
			drawn.forEach(soldier -> draw(pose, consumer, soldier, camera, partialTick)));
	}

	private static void draw(PoseStack.Pose pose, VertexConsumer consumer, SoldierBody soldier, Vec3 camera,
			float partialTick) {
		double yaw = Math.toRadians(Mth.rotLerp(partialTick, soldier.yBodyRotO, soldier.yBodyRot));
		int light = LightCoordsUtil.getLightCoords(soldier.level(), soldier.blockPosition());
		Figure figure = new Figure(soldier.getPosition(partialTick).subtract(camera), Math.cos(yaw), Math.sin(yaw), light);
		boolean armoured = !soldier.getItemBySlot(EquipmentSlot.CHEST).isEmpty();
		boolean helmet = !soldier.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
		double swing = Math.sin(soldier.walkAnimation.position(partialTick) * SWING_SPEED)
			* soldier.walkAnimation.speed(partialTick) * LEG_SWING;
		box(pose, consumer, figure, TROUSERS, -0.23, 0, -0.12 + swing, -0.01, 0.75, 0.12 + swing);
		box(pose, consumer, figure, TROUSERS, 0.01, 0, -0.12 - swing, 0.23, 0.75, 0.12 - swing);
		int coat = soldier.clothes().isEmpty() ? armoured ? METAL : CLOTH : ARGB.opaque(soldier.colour());
		box(pose, consumer, figure, coat, -0.42, 0.75, -0.14, 0.42, 1.42, 0.14);
		box(pose, consumer, figure, helmet ? METAL : SKIN, -0.23, 1.42, -0.23, 0.23, 1.92, 0.23);
	}

	private static void box(PoseStack.Pose pose, VertexConsumer consumer, Figure figure, int colour, double x0, double y0,
			double z0, double x1, double y1, double z1) {
		quad(pose, consumer, figure, colour, figure.direction(0, 1, 0), figure.at(x0, y1, z0), figure.at(x0, y1, z1),
			figure.at(x1, y1, z1), figure.at(x1, y1, z0));
		quad(pose, consumer, figure, colour, figure.direction(0, 0, -1), figure.at(x0, y0, z0), figure.at(x0, y1, z0),
			figure.at(x1, y1, z0), figure.at(x1, y0, z0));
		quad(pose, consumer, figure, colour, figure.direction(0, 0, 1), figure.at(x0, y0, z1), figure.at(x1, y0, z1),
			figure.at(x1, y1, z1), figure.at(x0, y1, z1));
		quad(pose, consumer, figure, colour, figure.direction(-1, 0, 0), figure.at(x0, y0, z0), figure.at(x0, y0, z1),
			figure.at(x0, y1, z1), figure.at(x0, y1, z0));
		quad(pose, consumer, figure, colour, figure.direction(1, 0, 0), figure.at(x1, y0, z0), figure.at(x1, y1, z0),
			figure.at(x1, y1, z1), figure.at(x1, y0, z1));
	}

	private static void quad(PoseStack.Pose pose, VertexConsumer consumer, Figure figure, int colour, Vec3 normal,
			Vec3... corners) {
		for (Vec3 corner : corners) {
			consumer.addVertex(pose, (float) corner.x, (float) corner.y, (float) corner.z)
				.setColor(colour)
				.setUv(0.5F, 0.5F)
				.setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(figure.light())
				.setNormal(pose, (float) normal.x, (float) normal.y, (float) normal.z);
		}
	}
}
