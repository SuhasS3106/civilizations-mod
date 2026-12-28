package io.github.suhass3106.civilizations.client.craft;

import io.github.suhass3106.civilizations.military.craft.MissileProjectile;
import io.github.suhass3106.civilizations.military.craft.RemoteView;
import io.github.suhass3106.civilizations.network.RemotePayloads.MissileState;
import io.github.suhass3106.civilizations.network.RemotePayloads.MissileSteer;
import java.util.Optional;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;

public final class MissileSeat {
	public static final float MAX_OFFSET_DEGREES = 30.0F;
	private static final int NO_MISSILE = -1;
	private static final int IMPACT_NOISE_DURATION = 20;

	public record Aim(float yaw, float pitch) {
	}

	private static int missileId = NO_MISSILE;
	private static int steeredId = NO_MISSILE;
	private static Aim lookBefore;
	private static float wantedYaw;
	private static float wantedPitch;
	private static float fuel = 1.0F;
	private static float speed = 4.25F;
	private static int impactNoiseTicks;

	private MissileSeat() {
	}

	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(MissileState.TYPE, (payload, context) -> {
			missileId = payload.entity();
			fuel = payload.fuel();
			speed = payload.speed();
		});
		ClientTickEvents.END_CLIENT_TICK.register(MissileSeat::tick);
	}

	static void forget() {
		missileId = NO_MISSILE;
		steeredId = NO_MISSILE;
		lookBefore = null;
		fuel = 1.0F;
		speed = 4.25F;
		impactNoiseTicks = 0;
	}

	static void onRemoteEnd(RemoteView.End why) {
		if (missileId != NO_MISSILE && (why == RemoteView.End.DESTROYED || why == RemoteView.End.SIGNAL)) {
			impactNoiseTicks = IMPACT_NOISE_DURATION;
		}
		missileId = NO_MISSILE;
	}

	public static Optional<MissileProjectile> active() {
		return RemoteCamera.entity()
			.filter(e -> e instanceof MissileProjectile)
			.map(e -> (MissileProjectile) e);
	}

	public static float fuel() {
		return fuel;
	}

	public static float speed() {
		return speed;
	}

	public static float wantedYaw() {
		return wantedYaw;
	}

	public static float wantedPitch() {
		return wantedPitch;
	}

	public static int impactNoiseTicks() {
		return impactNoiseTicks;
	}

	public static byte lever(boolean forward, boolean backward) {
		return (byte) ((forward ? 1 : 0) - (backward ? 1 : 0));
	}

	public static Aim steerAim(float noseYaw, float nosePitch, float currentYaw, float currentPitch,
			float deltaYaw, float deltaPitch) {
		float nextYaw = Mth.wrapDegrees(currentYaw + deltaYaw);
		float nextPitch = Math.clamp(currentPitch + deltaPitch, -89.0F, 89.0F);
		float dy = Mth.wrapDegrees(nextYaw - noseYaw);
		float dp = nextPitch - nosePitch;
		float dist = (float) Math.hypot(dy, dp);
		if (dist > MAX_OFFSET_DEGREES && dist > 1.0E-5F) {
			float scale = MAX_OFFSET_DEGREES / dist;
			dy *= scale;
			dp *= scale;
		}
		return new Aim(Mth.wrapDegrees(noseYaw + dy), Math.clamp(nosePitch + dp, -89.0F, 89.0F));
	}

	private static void look(LocalPlayer player, Aim aim) {
		player.setYRot(aim.yaw());
		player.setXRot(aim.pitch());
	}

	private static void lookAsBefore(LocalPlayer player) {
		if (player != null && lookBefore != null) {
			look(player, lookBefore);
		}
		lookBefore = null;
		steeredId = NO_MISSILE;
	}

	private static void tick(Minecraft client) {
		if (impactNoiseTicks > 0) {
			impactNoiseTicks--;
		}
		Optional<MissileProjectile> found = active();
		if (found.isEmpty() || client.player == null) {
			missileId = NO_MISSILE;
			lookAsBefore(client.player);
			return;
		}
		MissileProjectile missile = found.get();
		if (missile.getId() != steeredId) {
			lookAsBefore(client.player);
			steeredId = missile.getId();
			lookBefore = new Aim(client.player.getYRot(), client.player.getXRot());
			wantedYaw = missile.noseYaw();
			wantedPitch = missile.nosePitch();
			look(client.player, new Aim(wantedYaw, wantedPitch));
		}
		float dy = Mth.wrapDegrees(client.player.getYRot() - wantedYaw);
		float dp = client.player.getXRot() - wantedPitch;
		Aim aim = steerAim(missile.noseYaw(), missile.nosePitch(), wantedYaw, wantedPitch, dy, dp);
		wantedYaw = aim.yaw();
		wantedPitch = aim.pitch();
		look(client.player, aim);
		byte throttle = lever(client.options.keyUp.isDown(), client.options.keyDown.isDown());
		if (ClientPlayNetworking.canSend(MissileSteer.TYPE)) {
			ClientPlayNetworking.send(new MissileSteer(wantedYaw, wantedPitch, throttle));
		}
	}
}
