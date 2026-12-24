package io.github.suhass3106.civilizations.military.gun;

import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.kingdom.Protection;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

final class EnderRound {
	private static final double CLOSEST = 0.35;
	private static final double FARTHEST = 2.5;
	private static final double STEP = 0.2;
	private static final double OFF_THE_WALL = 0.05;
	private static final int SPARKS = 32;
	private static final Map<UUID, Long> READY_AT = new HashMap<>();

	private EnderRound() {
	}

	static void forgetAll() {
		READY_AT.clear();
	}

	static boolean isReady(Entity shooter) {
		return shooter instanceof ServerPlayer player
			&& player.level().getGameTime() >= READY_AT.getOrDefault(player.getUUID(), 0L);
	}

	static boolean carry(ServerLevel level, Entity shooter, Vec3 hit, Vec3 flight, int cooldown) {
		if (!(shooter instanceof ServerPlayer player) || !isReady(player) || !player.isAlive() || player.level() != level) {
			return false;
		}
		Optional<Vec3> place = place(level, player, hit, flight.normalize().scale(-1));
		if (place.isEmpty()) {
			return false;
		}
		if (isProtected(level, player, place.get())) {
			player.sendOverlayMessage(Component.translatable("civilizations.gun.ender_round_protected"));
			return false;
		}
		READY_AT.put(player.getUUID(), level.getGameTime() + cooldown);
		player.stopRiding();
		Vec3 to = place.get();
		player.teleportTo(to.x, to.y, to.z);
		player.resetFallDistance();
		level.sendParticles(ParticleTypes.PORTAL, to.x, to.y + 1, to.z, SPARKS, 0.3, 0.6, 0.3, 0.2);
		level.playSound(null, to.x, to.y, to.z, SoundEvents.PLAYER_TELEPORT, SoundSource.PLAYERS, 1, 1);
		return true;
	}

	private static boolean isProtected(ServerLevel level, ServerPlayer player, Vec3 place) {
		BlockPos pos = BlockPos.containing(place);
		return level.dimension() == Level.OVERWORLD && Protection.keepsOut(CivServer.get(level.getServer()).state(),
			new PlayerRef(player.getUUID()), new Pos(pos.getX(), pos.getY(), pos.getZ()));
	}

	private static Optional<Vec3> place(ServerLevel level, ServerPlayer player, Vec3 hit, Vec3 back) {
		double eye = player.getEyeHeight(Pose.STANDING);
		Vec3 start = hit.add(back.scale(OFF_THE_WALL));
		for (double away = CLOSEST; away <= FARTHEST; away += STEP) {
			Vec3 point = hit.add(back.scale(away));
			if (!isOpen(level, start, point)) {
				return Optional.empty();
			}
			for (double drop : new double[] {eye, 0}) {
				Vec3 feet = point.subtract(0, drop, 0);
				if (level.noCollision(player, player.getDimensions(Pose.STANDING).makeBoundingBox(feet))) {
					return Optional.of(feet);
				}
			}
		}
		return Optional.empty();
	}

	private static boolean isOpen(ServerLevel level, Vec3 from, Vec3 to) {
		return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
			CollisionContext.empty())).getType() == HitResult.Type.MISS;
	}
}
