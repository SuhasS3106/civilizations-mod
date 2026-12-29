package io.github.suhass3106.civilizations.client.craft;

import io.github.suhass3106.civilizations.client.input.CivKeys;
import io.github.suhass3106.civilizations.military.craft.CraftBody;
import io.github.suhass3106.civilizations.military.craft.CraftCollision;
import io.github.suhass3106.civilizations.military.craft.CraftRotation;
import io.github.suhass3106.civilizations.network.CraftPayloads.CraftLeave;
import io.github.suhass3106.civilizations.network.CraftPayloads.CraftMove;
import io.github.suhass3106.civilizations.sim.military.craft.Attitude;
import io.github.suhass3106.civilizations.sim.military.craft.CraftKind;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.Lever;
import io.github.suhass3106.civilizations.sim.military.craft.MotionGround;
import io.github.suhass3106.civilizations.sim.military.craft.PilotLimits;
import io.github.suhass3106.civilizations.sim.military.craft.PilotMovement;
import io.github.suhass3106.civilizations.sim.military.craft.PilotMovement.Flight;
import io.github.suhass3106.civilizations.sim.military.craft.PilotMovement.Levers;
import io.github.suhass3106.civilizations.sim.military.craft.PilotStick;
import io.github.suhass3106.civilizations.sim.military.craft.PilotStick.Situation;
import io.github.suhass3106.civilizations.sim.military.craft.RotorMovement;
import io.github.suhass3106.civilizations.sim.military.craft.RotorStick;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Optional;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

public final class PilotSeat {
	private static final double DEGREES_PER_MOUSE_STEP = 0.15;
	private static final double LONGEST_FRAME = 0.1;
	private static final double CAMERA_SECONDS = 0.12;
	private static final double LOOK_BACK_SECONDS = 0.15;
	private static final double MILLIS = 1000;
	private static final float HIGHEST_LOOK = 85;
	static final int TICKS_TO_LEAVE = 10;
	static final double PARKED_SPEED = 0.2;
	private static final double EYE_ABOVE = 1.2;
	private static final double EYE_AHEAD = 0.5;
	private static final float WIDEST_VIEW = 0.2F;

	public record View(Vec3 centre, Quaternionf rotation, float behind) {
	}

	private static CraftBody craft;
	private static PilotStick stick = new PilotStick();
	private static RotorStick rotor = new RotorStick();
	private static Flight flight;
	private static Attitude attitude;
	private static Situation situation;
	private static double throttle;
	private static boolean boosts;
	private static boolean waits;
	private static double lookYaw;
	private static double lookPitch;
	private static Quaternionf camera;
	private static long frameAt;
	private static int leaveTicks;

	private PilotSeat() {
	}

	static void tick(CraftBody body, LocalPlayer player) {
		if (craft != body) {
			sitDown(body, player);
		}
		Input keys = player.input.keyPresses;
		PilotLimits limits = body.pilotLimits();
		MotionGround ground = body.ground();
		Flight before = flight;
		if (hovers()) {
			flight = RotorMovement.step(flight, attitude, axis(keys.jump(), keys.shift()), limits, ground);
		} else {
			boosts = keys.shift() && limits.canBoost();
			throttle = boosts ? 1 : Lever.throttle(throttle, keys.forward(), keys.backward());
			Levers levers = new Levers(throttle, boosts, keys.jump(), keys.backward());
			flight = PilotMovement.step(flight, attitude, levers, limits, ground);
			body.showTheThrottle(throttle);
		}
		flight = CraftCollision.stopped(body, before, flight);
		situation = situation(ground);
		waits = !hovers() && !situation.grounded() && PilotMovement.waitsForLand(flight, ground);
		CraftMotion motion = flight.motion();
		body.moveTo(motion);
		ClientPlayNetworking.send(new CraftMove(body.getId(), motion, boosts));
		boolean tapped = CivKeys.LEAVE_AIRCRAFT.consumeClick();
		leaveTicks = CivKeys.LEAVE_AIRCRAFT.isDown() ? leaveTicks + 1 : 0;
		if (tapped && isParked() || leaveTicks >= TICKS_TO_LEAVE) {
			leaveTicks = 0;
			ClientPlayNetworking.send(new CraftLeave(body.getId()));
		}
	}

	private static boolean hovers() {
		return craft != null && craft.kind() == CraftKind.HOVER;
	}

	private static double axis(boolean more, boolean less) {
		return (more ? 1 : 0) - (less ? 1 : 0);
	}

	private static boolean isParked() {
		return situation.grounded() && Math.abs(situation.speed()) < PARKED_SPEED;
	}

	private static void sitDown(CraftBody body, LocalPlayer player) {
		craft = body;
		while (CivKeys.LEAVE_AIRCRAFT.consumeClick()) {
			leaveTicks = 0;
		}
		stick = new PilotStick();
		rotor = new RotorStick();
		boosts = false;
		leaveTicks = 0;
		lookYaw = 0;
		lookPitch = 0;
		frameAt = Util.getMillis();
		put(body.motion());
		camera = CraftRotation.of(attitude);
		situation = situation(body.ground());
		throttle = situation.grounded() ? 0 : 1;
		player.sendOverlayMessage(Component.translatable("civilizations.pilot.keys",
			CivKeys.LEAVE_AIRCRAFT.getTranslatedKeyMessage(), CivKeys.AIRCRAFT_VIEW.getTranslatedKeyMessage(),
			CivKeys.LOOK_AROUND.getTranslatedKeyMessage()));
	}

	private static Situation situation(MotionGround ground) {
		return new Situation(flight.speed(), PilotMovement.isOnGround(flight.position(), ground),
			PilotMovement.mustTurnAway(flight, ground));
	}

	static void put(CraftMotion motion) {
		flight = hovers() ? Flight.of(motion).stopped() : Flight.of(motion);
		attitude = flight.attitude();
	}

	static void leave() {
		craft = null;
	}

	public static boolean isTaken() {
		LocalPlayer player = Minecraft.getInstance().player;
		return craft != null && player != null && player.getVehicle() == craft;
	}

	private static boolean looksAround() {
		return CivKeys.LOOK_AROUND.isDown()
			|| situation.grounded() && (hovers() || situation.speed() < craft.pilotLimits().minSpeed());
	}

	public static void moveMouse(double across, double down) {
		double right = across * DEGREES_PER_MOUSE_STEP;
		double lower = down * DEGREES_PER_MOUSE_STEP;
		if (looksAround()) {
			lookYaw = Mth.wrapDegrees(lookYaw + right);
			lookPitch = Math.clamp(lookPitch + lower, -HIGHEST_LOOK, HIGHEST_LOOK);
		} else if (hovers()) {
			rotor.push(-lower, right);
		} else {
			stick.push(-lower, right, craft.pilotLimits());
		}
	}

	public static Optional<View> frame(Entity viewer, float partialTick) {
		Minecraft client = Minecraft.getInstance();
		if (!isTaken() || viewer != client.player) {
			return Optional.empty();
		}
		long now = Util.getMillis();
		double seconds = Math.min(LONGEST_FRAME, (now - frameAt) / MILLIS);
		frameAt = now;
		if (!client.isPaused()) {
			fly(client.player, seconds);
		}
		return Optional.of(view(client.options.getCameraType(), partialTick));
	}

	private static void fly(LocalPlayer player, double seconds) {
		Input keys = player.input.keyPresses;
		double pedal = axis(keys.right(), keys.left());
		PilotLimits limits = craft.pilotLimits();
		attitude = hovers()
			? rotor.turn(attitude, pedal, axis(keys.forward(), keys.backward()), seconds, situation.grounded(),
				Math.min(1, flight.speed() / craft.shape().speed()))
			: stick.turn(attitude, pedal, seconds, situation, limits);
		camera.slerp(CraftRotation.of(attitude), (float) share(seconds, CAMERA_SECONDS));
		if (!looksAround()) {
			lookYaw -= lookYaw * share(seconds, LOOK_BACK_SECONDS);
			lookPitch -= lookPitch * share(seconds, LOOK_BACK_SECONDS);
		}
		player.setYRot((float) attitude.yaw());
		player.setXRot((float) attitude.pitch());
		player.setYHeadRot(player.getYRot());
	}

	private static double share(double seconds, double smooth) {
		return 1 - Math.exp(-seconds / smooth);
	}

	private static View view(CameraType type, float partialTick) {
		Quaternionf base = type.isFirstPerson() ? CraftRotation.of(attitude) : new Quaternionf(camera);
		double yaw = lookYaw + (type.isMirrored() ? 180 : 0);
		Quaternionf rotation = base.rotateY((float) Math.toRadians(-yaw)).rotateX((float) Math.toRadians(-lookPitch));
		Vec3 centre = centre(partialTick);
		return type.isFirstPerson()
			? new View(centre.add(toWorld(attitude.up().scale(EYE_ABOVE).add(attitude.nose().scale(EYE_AHEAD)))), rotation, 0)
			: new View(centre, rotation, ChaseView.distance(craft.length()));
	}

	private static Vec3 centre(float partialTick) {
		return craft.getPosition(partialTick).add(0, craft.shape().height(), 0);
	}

	private static Vec3 toWorld(Vec3d vector) {
		return new Vec3(vector.x(), vector.y(), vector.z());
	}

	static Vec3 aheadOfTheNose(double blocks, float partialTick) {
		return centre(partialTick).add(toWorld(attitude.nose().scale(blocks)));
	}

	static Quaternionf rotation(CraftBody body, float partialTick) {
		return isTaken() && body == craft ? CraftRotation.of(attitude) : body.rotation(partialTick);
	}

	static boolean isTheCockpitOf(CraftBody body) {
		return isTaken() && body == craft && Minecraft.getInstance().options.getCameraType().isFirstPerson();
	}

	public static float widerView(float strength) {
		if (!isTaken()) {
			return 1;
		}
		PilotLimits limits = craft.pilotLimits();
		double fastest = Math.max(limits.maxSpeed(), limits.boostSpeed());
		double range = fastest - limits.minSpeed();
		double part = range <= 0 ? 0 : Math.clamp((flight.speed() - limits.minSpeed()) / range, 0, 1);
		return 1 + (float) part * WIDEST_VIEW * strength;
	}

	static Instruments instruments() {
		PilotLimits limits = craft.pilotLimits();
		Vec3d at = flight.position();
		MotionGround ground = craft.ground();
		boolean catapultReady = !hovers() && PilotMovement.onCatapult(at, ground) && flight.speed() < limits.minSpeed();
		return new Instruments(flight.speed(), at.y() - ground.height(at.x(), at.z()), throttle,
			craft.fuelPercent(), boosts, situation.grounded(), flight.speed() >= limits.minSpeed(), waits,
			isParked(), hovers(), catapultReady);
	}

	record Instruments(double speed, double height, double throttle, double fuel, boolean boosts, boolean grounded,
			boolean fastEnough, boolean waits, boolean parked, boolean hovers, boolean catapultReady) {
	}
}
