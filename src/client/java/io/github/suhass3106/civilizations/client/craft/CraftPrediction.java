package io.github.suhass3106.civilizations.client.craft;

import io.github.suhass3106.civilizations.military.craft.CraftBody;
import io.github.suhass3106.civilizations.military.craft.CraftCollision;
import io.github.suhass3106.civilizations.military.craft.DeckAnchor;
import io.github.suhass3106.civilizations.network.CraftPayloads.CraftCorrect;
import io.github.suhass3106.civilizations.network.CraftPayloads.CraftFire;
import io.github.suhass3106.civilizations.network.CraftPayloads.CraftMove;
import io.github.suhass3106.civilizations.network.CraftPayloads.CraftSight;
import io.github.suhass3106.civilizations.sim.Time;
import io.github.suhass3106.civilizations.sim.military.craft.CraftControl;
import io.github.suhass3106.civilizations.sim.military.craft.CraftKind;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.DeckSpot;
import io.github.suhass3106.civilizations.sim.military.craft.Lever;
import io.github.suhass3106.civilizations.sim.military.craft.MotionGround;
import io.github.suhass3106.civilizations.sim.military.craft.MovementProfile;
import io.github.suhass3106.civilizations.sim.military.craft.SignalBrake;
import io.github.suhass3106.civilizations.sim.military.craft.TetherMovement;
import io.github.suhass3106.civilizations.sim.military.craft.Trigger;
import java.util.Locale;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

public final class CraftPrediction {
	private static final int NO_CRAFT = -1;
	private static final double DECK_RESET_DISTANCE = 1;
	private static final int HOLD_INTERVAL = 2;

	private static int craft = NO_CRAFT;
	private static CraftMotion motion;
	private static CraftInput input = new CraftInput();
	private static SignalBrake signalBrake = new SignalBrake();
	private static DeckAnchor deck;
	private static DeckSpot deckSpot;

	private CraftPrediction() {
	}

	public static void register() {
		CraftBody.drivenHere = CraftPrediction::isDrivenHere;
		ChaseView.register();
		PilotHud.register();
		GunnerHud.register();
		SeatHud.register();
		CraftHealthHud.register();
		RemoteCamera.register();
		DroneSeat.register();
		DroneHud.register();
		MissileSeat.register();
		MissileHud.register();
		Binoculars.register();
		ImpactMarker.register();
		CraftVoices.register();
		FlashParticle.register();
		ClientPlayNetworking.registerGlobalReceiver(CraftSight.TYPE, (payload, context) -> GunnerView.receive(payload));
		CraftBody.clientTick = CraftPrediction::tick;
		DeckAnchor.clientTick = CraftPrediction::walk;
		ClientPlayNetworking.registerGlobalReceiver(CraftCorrect.TYPE, (payload, context) -> correct(payload));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> forget());
	}

	private static boolean isDrivenHere(CraftBody body) {
		LocalPlayer player = Minecraft.getInstance().player;
		return player != null && body.isDriver(player);
	}

	private static void forget() {
		craft = NO_CRAFT;
		motion = null;
		PilotSeat.leave();
		GunnerView.forget();
		SeatHud.forget();
		deck = null;
		deckSpot = null;
	}

	private static void correct(CraftCorrect payload) {
		if (payload.craft() == craft) {
			motion = payload.motion();
			PilotSeat.put(motion);
			DroneSeat.put(motion);
		}
	}

	private static void tick(CraftBody body) {
		if (!isDrivenHere(body)) {
			if (body.getId() == craft) {
				forget();
			}
			return;
		}
		if (body.getId() != craft) {
			craft = body.getId();
			motion = body.motion();
			input = new CraftInput();
			signalBrake = new SignalBrake();
		}
		LocalPlayer player = Minecraft.getInstance().player;
		CraftKind kind = body.kind();
		if (kind.hasAPilot()) {
			PilotSeat.tick(body, player);
			return;
		}
		MovementProfile profile = body.profile();
		MotionGround ground = body.ground();
		CraftControl control = signalBrake.control(
			RemoteCamera.isOn() ? input.withoutHands(body) : input.read(body, player), motion, body.signals());
		motion = CraftCollision.apart(body, motion, body.movement().step(motion, control, profile, ground));
		body.moveTo(motion);
		ClientPlayNetworking.send(new CraftMove(craft, motion, false));
		player.sendOverlayMessage(message(kind, ground));
	}

	public static boolean isPilot(Minecraft client) {
		return client.player != null && client.player.getVehicle() instanceof CraftBody body
			&& isDrivenHere(body) && body.kind().hasAPilot();
	}

	public static void fire(Minecraft client) {
		if (client.player == null || !(client.player.getVehicle() instanceof CraftBody body)) {
			return;
		}
		boolean clicked = client.options.keyAttack.consumeClick();
		if (clicked) {
			pull(body, Trigger.CLICK);
		}
		if (!body.kind().hasAPilot() && !body.kind().isOnLand()) {
			if (GunnerView.hasAMissile() && !Binoculars.isShown(client) && client.options.keyUse.consumeClick()) {
				pull(body, Trigger.SECOND);
			}
			return;
		}
		boolean repeats = client.player.tickCount % HOLD_INTERVAL == 0;
		if (clicked || client.options.keyAttack.isDown() && repeats) {
			pull(body, Trigger.HOLD);
		}
		if (GunnerView.canZoom() || Binoculars.isShown(client)) {
			return;
		}
		boolean secondHeld = body.kind().isOnLand() && client.options.keyUse.isDown() && repeats;
		if (client.options.keyUse.consumeClick() || secondHeld) {
			pull(body, Trigger.SECOND);
		}
	}

	private static void pull(CraftBody body, Trigger trigger) {
		ClientPlayNetworking.send(new CraftFire(body.getId(), trigger));
	}

	private static Component message(CraftKind kind, MotionGround ground) {
		String speed = String.format(Locale.ROOT, "%.0f", Math.abs(motion.speed()) * Time.SECOND);
		return switch (kind) {
			case TRACK, RAIL -> Component.translatable(
				signalBrake.holds() ? "civilizations.craft.red_signal" : "civilizations.craft.tank", speed);
			case HULL -> Component.translatable("civilizations.craft.ship",
				Component.translatable("civilizations.craft.engine." + Lever.nearestStep(input.power())), speed);
			case TETHER -> Component.translatable("civilizations.craft.balloon",
				Math.round(motion.position().y() - ground.height(motion.position().x(), motion.position().z())),
				Math.round(TetherMovement.ROPE));
			case WING, HOVER -> Component.empty();
		};
	}

	private static void walk(DeckAnchor anchor, CraftBody body) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null || anchor.getFirstPassenger() != player) {
			anchor.stand(body, anchor.spot());
			return;
		}
		if (deck != anchor || deckSpot.distance(anchor.spot()) > DECK_RESET_DISTANCE) {
			deck = anchor;
			deckSpot = anchor.spot();
		}
		deckSpot = DeckAnchor.walk(deckSpot, body, player.getYRot(), player.input.keyPresses);
		anchor.stand(body, deckSpot);
	}
}
