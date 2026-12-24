package io.github.suhass3106.civilizations.client.gun;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.suhass3106.civilizations.network.GunPayloads.BulletFired;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLevelEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

public final class BulletTrails {
	private static final double DEGREES_PER_TURN = 0.15;
	private static final double JOINS_REAL_PATH_AFTER = 18;
	private static final int FADE_TICKS = 6;
	private static final int BULLET_RGB = 0xFFF2B0;
	private static final int TAIL_RGB = 0xFFE08A;
	private static final int TAIL_ALPHA = 170;
	private static final float BULLET_WIDTH = 5;
	private static final float TAIL_WIDTH = 2;
	private static final double BULLET_SIZE = 0.08;
	private static final double SIZE_PER_BLOCK = 0.004;
	private static final double SHORTEST = 1.0E-4;

	private static final List<Trail> TRAILS = new ArrayList<>();
	private static final List<Segment> SEGMENTS = new ArrayList<>();

	private record Barrel(Vec3 offset, double start, double joins) {
		static final Barrel NONE = new Barrel(Vec3.ZERO, 0, 0);

		static Barrel at(Vec3 muzzle, Vec3 eye, Vec3 direction, double wall) {
			double start = Math.clamp(muzzle.subtract(eye).dot(direction), 0, wall);
			return new Barrel(muzzle.subtract(eye.add(direction.scale(start))), start, wall);
		}

		Vec3 seenAt(Vec3 real, double travelled) {
			if (travelled >= joins) {
				return real;
			}
			return real.add(offset.scale(1 - Math.max(0, travelled - start) / (joins - start)));
		}
	}

	private record Trail(Vec3 position, Vec3 velocity, float gravity, int life, double travelled, Barrel barrel) {
		Trail next() {
			return new Trail(position.add(velocity), velocity.subtract(0, gravity, 0), gravity, life - 1,
				travelled + velocity.length(), barrel);
		}
	}

	private record Segment(Vec3 from, Vec3 to, int age) {
		Segment older() {
			return new Segment(from, to, age + 1);
		}
	}

	private BulletTrails() {
	}

	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(BulletFired.TYPE,
			(payload, context) -> start(payload, context.client()));
		ClientTickEvents.END_CLIENT_TICK.register(client -> tick(client.level));
		ClientLevelEvents.AFTER_CLIENT_LEVEL_CHANGE.register((client, level) -> clear());
		LevelRenderEvents.COLLECT_SUBMITS.register(BulletTrails::collect);
	}

	private static void clear() {
		TRAILS.clear();
		SEGMENTS.clear();
	}

	private static void start(BulletFired shot, Minecraft client) {
		if (client.level == null) {
			return;
		}
		Barrel barrel = Barrel.NONE;
		if (client.level.getEntity(shot.shooter()) instanceof LivingEntity shooter) {
			GunPose.raise(shooter);
			Vec3 direction = shot.velocity().normalize();
			Vec3 farthest = shot.from().add(direction.scale(JOINS_REAL_PATH_AFTER));
			double wall = wallBetween(client.level, shot.from(), farthest).getLocation().distanceTo(shot.from());
			barrel = Barrel.at(GunPose.muzzle(shooter, client), shot.from(), direction, wall);
		}
		TRAILS.add(new Trail(shot.from(), shot.velocity(), shot.gravity(), shot.life(), 0, barrel));
		if (client.player != null && client.player.getId() == shot.shooter()) {
			client.player.turn(0, -shot.recoil() / DEGREES_PER_TURN);
		}
	}

	private static void tick(ClientLevel level) {
		GunPose.tick();
		if (level == null) {
			clear();
			return;
		}
		SEGMENTS.replaceAll(Segment::older);
		SEGMENTS.removeIf(segment -> segment.age() > FADE_TICKS);
		List<Trail> flying = new ArrayList<>();
		for (Trail trail : TRAILS) {
			if (fly(level, trail) && trail.life() > 0) {
				flying.add(trail.next());
			}
		}
		TRAILS.clear();
		TRAILS.addAll(flying);
	}

	private static boolean fly(ClientLevel level, Trail trail) {
		HitResult wall = wallBetween(level, trail.position(), trail.position().add(trail.velocity()));
		double length = wall.getLocation().distanceTo(trail.position());
		double inBarrel = trail.travelled() == 0 ? trail.barrel().start() : 0;
		if (length > inBarrel) {
			Vec3 first = trail.position().add(trail.velocity().normalize().scale(inBarrel));
			SEGMENTS.add(new Segment(trail.barrel().seenAt(first, trail.travelled() + inBarrel),
				trail.barrel().seenAt(wall.getLocation(), trail.travelled() + length), 0));
		}
		return wall.getType() == HitResult.Type.MISS;
	}

	private static HitResult wallBetween(ClientLevel level, Vec3 from, Vec3 to) {
		return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
			CollisionContext.empty()));
	}

	private static void collect(LevelRenderContext context) {
		if (SEGMENTS.isEmpty()) {
			return;
		}
		Vec3 camera = context.levelState().cameraRenderState.pos;
		float partialTick = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
		List<Segment> drawn = List.copyOf(SEGMENTS);
		context.submitNodeCollector().submitCustomGeometry(context.poseStack(), RenderTypes.lines(), (pose, consumer) ->
			drawn.forEach(segment -> draw(pose, consumer, segment, camera, partialTick)));
	}

	private static void draw(PoseStack.Pose pose, VertexConsumer consumer, Segment segment, Vec3 camera, float partialTick) {
		Vec3 from = segment.from().subtract(camera);
		Vec3 to = segment.to().subtract(camera);
		if (segment.age() == 0) {
			Vec3 bullet = from.lerp(to, partialTick);
			double size = BULLET_SIZE + SIZE_PER_BLOCK * bullet.length();
			line(pose, consumer, from, bullet, colour(TAIL_RGB, TAIL_ALPHA), TAIL_WIDTH);
			line(pose, consumer, bullet.subtract(0, size / 2, 0), bullet.add(0, size / 2, 0), colour(BULLET_RGB, 255), BULLET_WIDTH);
			return;
		}
		float left = Math.max(0, 1 - (segment.age() - 1 + partialTick) / FADE_TICKS);
		line(pose, consumer, from, to, colour(TAIL_RGB, (int) (TAIL_ALPHA * left)), TAIL_WIDTH);
	}

	private static int colour(int rgb, int alpha) {
		return alpha << 24 | rgb;
	}

	private static void line(PoseStack.Pose pose, VertexConsumer consumer, Vec3 from, Vec3 to, int colour, float width) {
		if (from.distanceTo(to) < SHORTEST) {
			return;
		}
		Vec3 along = to.subtract(from).normalize();
		for (Vec3 end : List.of(from, to)) {
			consumer.addVertex(pose, (float) end.x, (float) end.y, (float) end.z).setColor(colour)
				.setNormal(pose, (float) along.x, (float) along.y, (float) along.z).setLineWidth(width);
		}
	}
}
