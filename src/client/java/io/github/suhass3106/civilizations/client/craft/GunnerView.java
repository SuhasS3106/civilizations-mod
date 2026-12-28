package io.github.suhass3106.civilizations.client.craft;

import io.github.suhass3106.civilizations.military.craft.CraftBody;
import io.github.suhass3106.civilizations.military.craft.CraftSound;
import io.github.suhass3106.civilizations.military.craft.GunSight;
import io.github.suhass3106.civilizations.network.CraftPayloads.CraftSight;
import io.github.suhass3106.civilizations.network.CraftPayloads.Load;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class GunnerView {
	private static final float ZOOM = 1 / 3F;
	private static final double OFF_THE_WALL = 0.2;
	private static final int TICKS_OF_A_SIGHT = 10;

	record Sight(CraftSight now, Optional<Vec3> before, long at) {
	}

	private static Sight sight;

	private GunnerView() {
	}

	static void receive(CraftSight payload) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player != null) {
			Optional<Vec3> before = sight == null ? Optional.empty() : sight.now().impact();
			if (sight != null && sight.now().craft() == payload.craft() && becomesReady(sight.now(), payload)) {
				player.playSound(CraftSound.READY.event(), 1, 1);
			}
			sight = new Sight(payload, before, player.level().getGameTime());
		}
	}

	private static boolean becomesReady(CraftSight before, CraftSight now) {
		return now.loads().stream().anyMatch(load -> before.loads().stream().anyMatch(load::isReadyAfter));
	}

	static void forget() {
		sight = null;
	}

	static Optional<CraftBody> craft() {
		LocalPlayer player = Minecraft.getInstance().player;
		return player != null && player.getVehicle() instanceof CraftBody body
			? Optional.of(body) : Optional.empty();
	}

	static Optional<String> seat() {
		LocalPlayer player = Minecraft.getInstance().player;
		return player == null ? Optional.empty() : craft().flatMap(body -> body.seats().seatOf(player));
	}

	static Optional<Sight> sight() {
		return craft().filter(body -> sight != null && sight.now().craft() == body.getId()
			&& body.level().getGameTime() - sight.at() <= TICKS_OF_A_SIGHT).map(body -> sight);
	}

	static List<Load> loads() {
		return sight().map(seen -> seen.now().loads()).orElse(List.of());
	}

	static boolean hasAMissile() {
		return loads().stream().anyMatch(Load::guided);
	}

	static boolean canZoom() {
		return !hasAMissile() && craft().filter(body -> !body.kind().hasAPilot()
			&& !(body.kind().isOnLand() && loads().size() > 1)).isPresent() && !loads().isEmpty();
	}

	public static float zoom() {
		Minecraft client = Minecraft.getInstance();
		if (Binoculars.isShown(client)) {
			return Binoculars.ZOOM;
		}
		return canZoom() && client.options.keyUse.isDown() ? ZOOM : 1;
	}

	public static Optional<Vec3> eye(Entity viewer, float partialTick) {
		Minecraft client = Minecraft.getInstance();
		if (viewer != client.player || !client.options.getCameraType().isFirstPerson()) {
			return Optional.empty();
		}
		return craft().flatMap(body -> GunSight.eye(body, body.getPosition(partialTick), body.getYRot(partialTick),
			viewer.getViewYRot(partialTick), viewer.getViewXRot(partialTick)))
			.map(eye -> inFrontOfTheWall(viewer, viewer.getEyePosition(partialTick), eye));
	}

	private static Vec3 inFrontOfTheWall(Entity viewer, Vec3 from, Vec3 to) {
		HitResult wall = viewer.level().clip(new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE,
			viewer));
		return wall.getType() == HitResult.Type.MISS ? to
			: wall.getLocation().add(from.subtract(to).normalize().scale(OFF_THE_WALL));
	}
}
