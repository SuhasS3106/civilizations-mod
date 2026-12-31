package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.citizen.CivEntities;
import io.github.suhass3106.civilizations.network.CraftPayloads.CraftCorrect;
import io.github.suhass3106.civilizations.network.CraftPayloads.CraftFire;
import io.github.suhass3106.civilizations.network.CraftPayloads.CraftLeave;
import io.github.suhass3106.civilizations.network.CraftPayloads.CraftMove;
import io.github.suhass3106.civilizations.network.PayloadGuard;
import io.github.suhass3106.civilizations.sim.military.craft.CraftKind;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.DeckSpot;
import io.github.suhass3106.civilizations.sim.military.craft.HullBoxes;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

public final class CraftDriving {
	private static final int SEARCH_RADIUS = 16;
	private static final int SEARCH_STEP = 2;
	private static final int MOVES_PER_SECOND = 40;
	private static final PayloadGuard GUARD = new PayloadGuard(MOVES_PER_SECOND);
	private static final PayloadGuard FIRE_GUARD = new PayloadGuard();
	private static final PayloadGuard LEAVE_GUARD = new PayloadGuard();

	private CraftDriving() {
	}

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(CraftMove.TYPE,
			(payload, context) -> move(context.player(), payload.craft(), payload.motion(), payload.boosts()));
		ServerPlayNetworking.registerGlobalReceiver(CraftLeave.TYPE, (payload, context) -> {
			if (LEAVE_GUARD.allowRate(context.player().getUUID(), System.currentTimeMillis())) {
				leave(context.player(), payload.craft());
			}
		});
		ServerPlayNetworking.registerGlobalReceiver(CraftFire.TYPE, (payload, context) -> {
			if (FIRE_GUARD.allowRate(context.player().getUUID(), System.currentTimeMillis())) {
				CraftGuns.fire(context.player(), payload.craft(), payload.trigger());
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> leaveSafely(handler.getPlayer()));
		ServerLifecycleEvents.SERVER_STOPPING.register(server ->
			server.getPlayerList().getPlayers().forEach(CraftDriving::leaveSafely));
		SeatChanges.register();
	}

	public static InteractionResult board(ServerPlayer player, CraftBody body) {
		if (player.getVehicle() == body) {
			return InteractionResult.PASS;
		}
		if (!CraftBodies.mayBoard(player, body)) {
			player.sendOverlayMessage(Component.translatable("civilizations.craft.not_yours"));
			return InteractionResult.FAIL;
		}
		if (body.seats().enter(player)) {
			SeatChanges.sync(player.level(), CivServer.get(player.level().getServer()), body);
			return InteractionResult.SUCCESS;
		}
		return body.kind() == CraftKind.HULL && !(player.getVehicle() instanceof DeckAnchor)
			? standOnDeck(player, body)
			: InteractionResult.FAIL;
	}

	private static InteractionResult standOnDeck(ServerPlayer player, CraftBody body) {
		ServerLevel level = player.level();
		DeckAnchor anchor = CivEntities.DECK_ANCHOR.create(level, EntitySpawnReason.EVENT);
		if (anchor == null) {
			return InteractionResult.FAIL;
		}
		Vec3d place = new Vec3d(player.getX(), player.getY(), player.getZ());
		Vec3d hull = new Vec3d(body.getX(), body.getY(), body.getZ());
		anchor.bind(body, HullBoxes.freeSpot(body.shape(), DeckSpot.at(place, hull, body.getYRot())));
		level.addFreshEntity(anchor);
		if (player.startRiding(anchor, true, true)) {
			return InteractionResult.SUCCESS;
		}
		anchor.discard();
		return InteractionResult.FAIL;
	}

	static boolean leave(ServerPlayer player, int craft) {
		if (!(player.getVehicle() instanceof CraftBody body) || body.getId() != craft || !body.kind().hasAPilot()) {
			return false;
		}
		player.stopRiding();
		return true;
	}

	public static boolean move(ServerPlayer player, int craft, CraftMotion next) {
		return move(player, craft, next, false);
	}

	static boolean move(ServerPlayer player, int craft, CraftMotion next, boolean boosts) {
		long now = System.currentTimeMillis();
		if (!GUARD.allowRate(player.getUUID(), now)) {
			return false;
		}
		if (next == null || next.position() == null
				|| !PayloadGuard.isFinite(next.position().x())
				|| !PayloadGuard.isFinite(next.position().y())
				|| !PayloadGuard.isFinite(next.position().z())
				|| !PayloadGuard.isFinite(next.yaw())
				|| !PayloadGuard.isFinite(next.pitch())
				|| !PayloadGuard.isFinite(next.roll())
				|| !PayloadGuard.isFinite(next.speed())) {
			GUARD.logThrottled(player.getUUID(), "non-finite craft motion", now);
			return false;
		}
		CraftBody body = player.getVehicle() instanceof CraftBody ridden && ridden.getId() == craft
				&& ridden.isDriver(player)
			? ridden
			: DroneControl.bodyOf(player).filter(drone -> drone.getId() == craft && !DroneControl.isReturning(player))
				.orElse(null);
		if (body == null) {
			return false;
		}
		if (body.accept(next, boosts)) {
			return true;
		}
		if (ServerPlayNetworking.canSend(player, CraftCorrect.TYPE)) {
			ServerPlayNetworking.send(player, new CraftCorrect(craft, body.motion()));
		}
		return false;
	}

	public static void leaveSafely(ServerPlayer player) {
		Entity vehicle = player.getVehicle();
		if (!(vehicle instanceof CraftBody) && !(vehicle instanceof DeckAnchor)) {
			return;
		}
		Vec3 safe = safeGround(player.level(), vehicle.blockPosition());
		player.stopRiding();
		player.snapTo(safe.x, safe.y, safe.z, player.getYRot(), player.getXRot());
		player.resetFallDistance();
	}

	private static Vec3 safeGround(ServerLevel level, BlockPos centre) {
		for (int radius = 0; radius <= SEARCH_RADIUS; radius += SEARCH_STEP) {
			for (int x = -radius; x <= radius; x += SEARCH_STEP) {
				for (int z = -radius; z <= radius; z += SEARCH_STEP) {
					BlockPos column = centre.offset(x, 0, z);
					if (Mth.absMax(x, z) == radius && isDry(level, column)) {
						return surface(level, column);
					}
				}
			}
		}
		return surface(level, centre);
	}

	private static boolean isDry(ServerLevel level, BlockPos column) {
		return level.hasChunk(SectionPos.blockToSectionCoord(column.getX()), SectionPos.blockToSectionCoord(column.getZ()))
			&& level.getFluidState(BlockPos.containing(surface(level, column)).below()).isEmpty();
	}

	private static Vec3 surface(ServerLevel level, BlockPos column) {
		int height = level.getHeight(Heightmap.Types.MOTION_BLOCKING, column.getX(), column.getZ());
		return Vec3.atBottomCenterOf(column.atY(height));
	}
}
