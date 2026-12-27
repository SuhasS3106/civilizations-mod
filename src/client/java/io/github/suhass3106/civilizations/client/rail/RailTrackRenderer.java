package io.github.suhass3106.civilizations.client.rail;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.military.craft.LevelGround;
import io.github.suhass3106.civilizations.network.EdgeView;
import io.github.suhass3106.civilizations.network.RailSyncPayload;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class RailTrackRenderer {
	private static final int WHITE = 0xFFFFFFFF;
	private static final float GROUND_OFFSET = 0.015F;
	private static final RenderType TRACK = RenderTypes.entityCutoutCull(
		Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "textures/block/rail_track.png"));
	private static final ClientRail RAIL = new ClientRail();
	private static final Map<Integer, RailSpline> SPLINES = new HashMap<>();
	private static final Map<Key, Mesh> MESHES = new HashMap<>();
	private static final Map<Key, Vec3d> CENTRES = new HashMap<>();
	private static long seenVersion = -1;

	private record Key(int edgeId, int window, long bucket) {
	}

	private record Mesh(RailTrackMesh.Built built, Vec3d origin, AABB bounds, List<BlockPos> sampleBlocks) {
		static Mesh create(RailSpline spline, double from, double to, Vec3d origin) {
			RailTrackMesh.Built built = RailTrackMesh.buildWindow(spline, from, to, origin);
			AABB bounds = new AABB(built.min().x(), built.min().y() + GROUND_OFFSET, built.min().z(),
				built.max().x(), built.max().y() + GROUND_OFFSET, built.max().z());
			List<BlockPos> blocks = built.slices().stream()
				.map(s -> BlockPos.containing(s.samplePos().x(), s.samplePos().y(), s.samplePos().z()))
				.toList();
			return new Mesh(built, origin, bounds, blocks);
		}
	}

	private RailTrackRenderer() {
	}

	public static void register() {
		LevelGround.clientRails = RAIL::track;
		ClientPlayNetworking.registerGlobalReceiver(RailSyncPayload.TYPE, (payload, context) -> RAIL.apply(payload));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> RAIL.clear());
		LevelRenderEvents.COLLECT_SUBMITS.register(RailTrackRenderer::collect);
	}

	private static void refresh() {
		if (seenVersion == RAIL.version()) {
			return;
		}
		seenVersion = RAIL.version();
		Map<Integer, EdgeView> views = new HashMap<>();
		RAIL.edges().forEach(e -> views.put(e.id(), e));
		SPLINES.keySet().removeIf(id -> !views.containsKey(id));
		views.values().forEach(e -> SPLINES.put(e.id(), new RailSpline(e.segments())));
		MESHES.keySet().removeIf(k -> isOld(views, k));
		CENTRES.keySet().removeIf(k -> isOld(views, k));
	}

	private static boolean isOld(Map<Integer, EdgeView> views, Key key) {
		EdgeView edge = views.get(key.edgeId());
		return edge == null || !key(edge, key.window()).equals(key);
	}

	private static Key key(EdgeView edge, int window) {
		boolean full = (window + 1) * RailTrackMesh.WINDOW <= edge.builtDistance();
		long bucket = full ? -1 : (long) Math.floor(edge.builtDistance() / 16);
		return new Key(edge.id(), window, bucket);
	}

	private static void collect(LevelRenderContext context) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.level == null) {
			return;
		}
		refresh();
		Vec3 camera = context.levelState().cameraRenderState.pos;
		Frustum frustum = context.levelState().cameraRenderState.cullFrustum;
		double reach = minecraft.options.getEffectiveRenderDistance() * 16.0 + RailTrackMesh.WINDOW;
		for (EdgeView edge : RAIL.edges()) {
			RailSpline spline = SPLINES.get(edge.id());
			double built = Math.min(edge.builtDistance(), spline.length());
			int windows = (int) Math.ceil(built / RailTrackMesh.WINDOW);
			for (int window = 0; window < windows; window++) {
				double from = window * RailTrackMesh.WINDOW;
				double to = Math.min(from + RailTrackMesh.WINDOW, built);
				Key key = key(edge, window);
				Vec3d centre = CENTRES.computeIfAbsent(key, k -> spline.sampleAt((from + to) / 2));
				double dx = centre.x() - camera.x;
				double dz = centre.z() - camera.z;
				if (dx * dx + dz * dz > reach * reach) {
					continue;
				}
				Mesh mesh = MESHES.computeIfAbsent(key, k -> Mesh.create(spline, from, to, centre));
				if (mesh.built().slices().isEmpty() || frustum != null && !frustum.isVisible(mesh.bounds())) {
					continue;
				}
				int[] lights = sliceLights(minecraft.level, mesh.sampleBlocks());
				draw(context, camera, mesh, lights);
			}
		}
	}

	private static int[] sliceLights(ClientLevel level, List<BlockPos> sampleBlocks) {
		int[] lights = new int[sampleBlocks.size()];
		BlockPos previousPos = null;
		int previousLight = 0;
		for (int i = 0; i < sampleBlocks.size(); i++) {
			BlockPos pos = sampleBlocks.get(i);
			if (!pos.equals(previousPos)) {
				previousLight = LightCoordsUtil.getLightCoords(level, pos);
				previousPos = pos;
			}
			lights[i] = previousLight;
		}
		return lights;
	}

	private static void draw(LevelRenderContext context, Vec3 camera, Mesh mesh, int[] lights) {
		PoseStack pose = context.poseStack();
		pose.pushPose();
		pose.translate(mesh.origin().x() - camera.x, mesh.origin().y() + GROUND_OFFSET - camera.y,
			mesh.origin().z() - camera.z);
		context.submitNodeCollector().submitCustomGeometry(pose, TRACK,
			(p, consumer) -> vertices(p, consumer, mesh.built(), lights));
		pose.popPose();
	}

	private static void vertices(PoseStack.Pose pose, VertexConsumer consumer, RailTrackMesh.Built built, int[] lights) {
		float[] v = built.vertices();
		List<RailTrackMesh.Slice> slices = built.slices();
		for (int s = 0; s < slices.size(); s++) {
			RailTrackMesh.Slice slice = slices.get(s);
			int light = lights[s];
			int end = (slice.vertexStart() + slice.vertexCount()) * RailTrackMesh.FLOATS_PER_VERTEX;
			for (int i = slice.vertexStart() * RailTrackMesh.FLOATS_PER_VERTEX; i < end; i += RailTrackMesh.FLOATS_PER_VERTEX) {
				consumer.addVertex(pose, v[i], v[i + 1], v[i + 2])
					.setColor(WHITE)
					.setUv(v[i + 3], v[i + 4])
					.setOverlay(OverlayTexture.NO_OVERLAY)
					.setLight(light)
					.setNormal(pose, v[i + 5], v[i + 6], v[i + 7]);
			}
		}
	}
}
