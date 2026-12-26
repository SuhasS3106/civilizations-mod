package io.github.suhass3106.civilizations.client.craft;

import io.github.suhass3106.civilizations.military.craft.CraftBody;
import io.github.suhass3106.civilizations.military.craft.DeckAnchor;
import io.github.suhass3106.civilizations.network.CraftPayloads.CraftCorrect;
import io.github.suhass3106.civilizations.network.CraftPayloads.CraftFire;
import io.github.suhass3106.civilizations.network.CraftPayloads.CraftMove;
import io.github.suhass3106.civilizations.sim.military.craft.CraftControl;
import io.github.suhass3106.civilizations.sim.military.craft.CraftKind;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.DeckSpot;
import io.github.suhass3106.civilizations.sim.military.craft.LandingHelp;
import io.github.suhass3106.civilizations.sim.military.craft.Lever;
import io.github.suhass3106.civilizations.sim.military.craft.MotionGround;
import io.github.suhass3106.civilizations.sim.military.craft.MovementProfile;
import io.github.suhass3106.civilizations.sim.military.craft.TetherMovement;
import io.github.suhass3106.civilizations.sim.military.craft.WingMovement;
import java.util.Locale;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

public final class CraftPrediction {
	private static final int NO_CRAFT = -1;
	private static final double DECK_RESET_DISTANCE = 1;
	private static final int TICKS_PER_SECOND = 20;

	private static int craft = NO_CRAFT;
	private static CraftMotion motion;
	private static CraftInput input = new CraftInput();
	private static DeckAnchor deck;
	private static DeckSpot deckSpot;

	private CraftPrediction() {
	}

	public static void register() {
		CraftBody.drivenHere = CraftPrediction::isDrivenHere;
		CraftBody.clientTick = CraftPrediction::tick;
		DeckAnchor.clientTick = CraftPrediction::walk;
		ClientPlayNetworking.registerGlobalReceiver(CraftCorrect.TYPE, (payload, context) -> correct(payload));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> forget());
	}

	private static boolean isDrivenHere(CraftBody body) {
		LocalPlayer player = Minecraft.getInstance().player;
		return player != null && body.getFirstPassenger() == player;
	}

	private static void forget() {
		craft = NO_CRAFT;
		motion = null;
		deck = null;
		deckSpot = null;
	}

	private static void correct(CraftCorrect payload) {
		if (payload.craft() == craft) {
			motion = payload.motion();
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
		}
		LocalPlayer player = Minecraft.getInstance().player;
		CraftKind kind = body.kind();
		MovementProfile profile = body.profile();
		MotionGround ground = body.ground();
		CraftControl control = input.read(kind, player);
		if (kind == CraftKind.WING) {
			control = LandingHelp.guide(motion, control, profile, ground);
		}
		motion = body.movement().step(motion, control, profile, ground);
		body.moveTo(motion);
		ClientPlayNetworking.send(new CraftMove(craft, motion));
		player.sendOverlayMessage(message(body, kind, control, profile, ground));
	}

	public static boolean fire(Minecraft client) {
		boolean drives = client.player != null && client.player.getVehicle() instanceof CraftBody body
			&& isDrivenHere(body) && body.craftId().isPresent();
		if (drives && client.options.keyAttack.consumeClick()) {
			ClientPlayNetworking.send(new CraftFire(craft));
		}
		return drives;
	}

	private static Component message(CraftBody body, CraftKind kind, CraftControl control, MovementProfile profile,
			MotionGround ground) {
		String speed = String.format(Locale.ROOT, "%.0f", Math.abs(motion.speed()) * TICKS_PER_SECOND);
		return switch (kind) {
			case TRACK -> Component.translatable("civilizations.craft.tank", speed);
			case HULL -> Component.translatable("civilizations.craft.ship",
				Component.translatable("civilizations.craft.engine." + Lever.nearestStep(input.power())), speed);
			case HOVER -> Component.translatable("civilizations.craft.helicopter", speed,
				Math.round(motion.position().y() - ground.height(motion.position().x(), motion.position().z())));
			case TETHER -> Component.translatable("civilizations.craft.balloon",
				Math.round(motion.position().y() - ground.height(motion.position().x(), motion.position().z())),
				Math.round(TetherMovement.ROPE));
			case WING -> WingMovement.waitsForLand(motion, control, profile, ground)
				? Component.translatable("civilizations.craft.waiting")
				: Component.translatable("civilizations.craft.aircraft", Math.round(input.power() * 100), speed,
					Math.round(motion.position().y() - ground.height(motion.position().x(), motion.position().z())),
					Math.round(body.fuelPercent() * 100));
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
