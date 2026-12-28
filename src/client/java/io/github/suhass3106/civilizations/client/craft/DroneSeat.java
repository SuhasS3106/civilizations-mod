package io.github.suhass3106.civilizations.client.craft;

import io.github.suhass3106.civilizations.military.craft.CraftBody;
import io.github.suhass3106.civilizations.military.craft.DroneControl;
import io.github.suhass3106.civilizations.network.CraftPayloads.CraftFire;
import io.github.suhass3106.civilizations.network.CraftPayloads.CraftMove;
import io.github.suhass3106.civilizations.network.RemotePayloads.DroneExplode;
import io.github.suhass3106.civilizations.network.RemotePayloads.DroneReturn;
import io.github.suhass3106.civilizations.network.RemotePayloads.DroneState;
import io.github.suhass3106.civilizations.sim.military.craft.Attitude;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.DroneLink;
import io.github.suhass3106.civilizations.sim.military.craft.PilotMovement.Flight;
import io.github.suhass3106.civilizations.sim.military.craft.RotorMovement;
import io.github.suhass3106.civilizations.sim.military.craft.RotorStick;
import io.github.suhass3106.civilizations.sim.military.craft.Trigger;
import java.util.Optional;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;

public final class DroneSeat {
	public static final int EXPLODE_HOLD_TICKS = 20;
	private static final int NO_DRONE = -1;
	private static final double TILT_DEGREES = 20.0;
	private static final double MOST_TURN = 15.0;
	private static final double MOST_NOD = 10.0;
	private static final int FIRE_HOLD_INTERVAL = 4;

	private static int droneId = NO_DRONE;
	private static Flight flight;
	private static int charge = DroneLink.FULL;
	private static boolean returning;
	private static int cartridges;
	private static int holdTicks;
	private static int ticksActive;
	private static boolean shiftWasDown;
	private static int fireCooldown;

	private DroneSeat() {
	}

	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(DroneState.TYPE, (payload, context) -> {
			droneId = payload.craft();
			charge = payload.charge();
			returning = payload.returning();
			cartridges = payload.cartridges();
		});
		ClientTickEvents.END_CLIENT_TICK.register(DroneSeat::tick);
	}

	static void forget() {
		droneId = NO_DRONE;
		flight = null;
		charge = DroneLink.FULL;
		returning = false;
		cartridges = 0;
		holdTicks = 0;
		ticksActive = 0;
		shiftWasDown = false;
		fireCooldown = 0;
	}

	public static Optional<CraftBody> active() {
		return RemoteCamera.entity()
			.filter(e -> e instanceof CraftBody body && DroneControl.isDrone(body))
			.map(e -> (CraftBody) e);
	}

	public static int charge() {
		return charge;
	}

	public static boolean isReturning() {
		return returning;
	}

	public static int cartridges() {
		return cartridges;
	}

	public static int holdTicks() {
		return holdTicks;
	}

	public static int ticksActive() {
		return ticksActive;
	}

	static void put(CraftMotion motion) {
		if (flight != null && motion != null) {
			flight = Flight.of(motion);
		}
	}

	private static void tick(Minecraft client) {
		Optional<CraftBody> found = active();
		if (found.isEmpty() || client.player == null) {
			if (droneId != NO_DRONE || ticksActive > 0) {
				forget();
			}
			return;
		}
		CraftBody body = found.get();
		LocalPlayer player = client.player;
		if (body.getId() != droneId || flight == null) {
			droneId = body.getId();
			flight = Flight.of(body.motion());
			ticksActive = 0;
			holdTicks = 0;
			player.setYRot((float) body.motion().yaw());
			player.setXRot((float) body.motion().pitch());
		}
		ticksActive++;
		boolean shiftDown = client.options.keyShift.isDown();
		if (shiftDown && !shiftWasDown && ClientPlayNetworking.canSend(DroneReturn.TYPE)) {
			ClientPlayNetworking.send(new DroneReturn());
		}
		shiftWasDown = shiftDown;
		if (client.options.keyUse.isDown()) {
			holdTicks++;
			if (holdTicks == EXPLODE_HOLD_TICKS && ClientPlayNetworking.canSend(DroneExplode.TYPE)) {
				ClientPlayNetworking.send(new DroneExplode());
			}
		} else {
			holdTicks = 0;
		}
		if (fireCooldown > 0) {
			fireCooldown--;
		}
		if (client.options.keyAttack.isDown() && fireCooldown == 0 && ClientPlayNetworking.canSend(CraftFire.TYPE)) {
			ClientPlayNetworking.send(new CraftFire(body.getId(), Trigger.HOLD));
			fireCooldown = FIRE_HOLD_INTERVAL;
		}
		if (returning) {
			flight = Flight.of(body.motion());
			return;
		}
		double forward = (client.options.keyUp.isDown() ? 1 : 0) - (client.options.keyDown.isDown() ? 1 : 0);
		double aside = (client.options.keyRight.isDown() ? 1 : 0) - (client.options.keyLeft.isDown() ? 1 : 0);
		double lift = (client.options.keyJump.isDown() ? 1 : 0) - (client.options.keySprint.isDown() ? 1 : 0);
		Nose nose = Nose.of(body.motion()).towards(player.getYRot(), player.getXRot());
		Attitude tilt = Attitude.of(nose.yaw(), forward * TILT_DEGREES, aside * TILT_DEGREES);
		flight = RotorMovement.step(flight, tilt, lift, body.pilotLimits(), body.ground());
		CraftMotion moved = new CraftMotion(flight.position(), nose.yaw(), nose.pitch(), 0, flight.speed());
		body.moveTo(moved);
		if (ClientPlayNetworking.canSend(CraftMove.TYPE)) {
			ClientPlayNetworking.send(new CraftMove(body.getId(), moved, false));
		}
	}

	static boolean isParked() {
		return flight != null && active().filter(body -> !body.isInTheAir()).isPresent()
			&& flight.speed() < PilotSeat.PARKED_SPEED;
	}

	record Nose(double yaw, double pitch) {
		static Nose of(CraftMotion motion) {
			return new Nose(motion.yaw(), motion.pitch());
		}

		Nose towards(double lookYaw, double lookPitch) {
			double turn = Math.clamp(Mth.wrapDegrees(lookYaw - yaw), -MOST_TURN, MOST_TURN);
			double wanted = Math.clamp(lookPitch, -RotorStick.STEEPEST, RotorStick.STEEPEST);
			return new Nose(Mth.wrapDegrees(yaw + turn), pitch + Math.clamp(wanted - pitch, -MOST_NOD, MOST_NOD));
		}
	}
}
