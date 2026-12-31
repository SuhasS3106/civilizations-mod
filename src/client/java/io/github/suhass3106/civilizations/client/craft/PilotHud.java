package io.github.suhass3106.civilizations.client.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.client.craft.PilotSeat.Instruments;
import io.github.suhass3106.civilizations.client.hud.HudColours;
import io.github.suhass3106.civilizations.client.input.CivKeys;
import io.github.suhass3106.civilizations.sim.Time;
import java.util.Optional;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

final class PilotHud {
	private static final double MARKER_BLOCKS = 200;
	private static final int BESIDE_THE_MIDDLE = 90;
	private static final int MARGIN = 10;
	private static final int ROW = 22;
	private static final int BAR_WIDTH = 70;
	private static final int BAR_HEIGHT = 4;
	private static final int BAR_BELOW_TEXT = 10;
	private static final int GAP = 4;
	private static final int ARM = 6;
	private static final double LOW_FUEL = 0.2;

	private PilotHud() {
	}

	static void register() {
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "pilot"), PilotHud::draw);
	}

	private static void draw(GuiGraphicsExtractor graphics, DeltaTracker tracker) {
		if (!PilotSeat.isTaken()) {
			return;
		}
		Minecraft client = Minecraft.getInstance();
		Instruments shown = PilotSeat.instruments();
		drawMarker(graphics, client.gameRenderer.projectPointToScreen(
			PilotSeat.aheadOfTheNose(MARKER_BLOCKS, tracker.getGameTimeDeltaPartialTick(true))));
		int centre = graphics.guiWidth() / 2;
		int middle = graphics.guiHeight() / 2;
		Component speed = Component.translatable("civilizations.pilot.speed", Math.round(shown.speed() * Time.SECOND));
		graphics.text(client.font, speed, centre - BESIDE_THE_MIDDLE - client.font.width(speed), middle,
			shown.boosts() ? HudColours.AMBER : HudColours.GREEN);
		graphics.text(client.font, Component.translatable("civilizations.pilot.height", Math.round(shown.height())),
			centre + BESIDE_THE_MIDDLE, middle, HudColours.GREEN);
		int bottom = graphics.guiHeight() - MARGIN - ROW;
		drawBar(graphics, client.font, "civilizations.pilot.fuel", shown.fuel(), bottom,
			shown.fuel() < LOW_FUEL ? HudColours.RED : HudColours.GREEN);
		if (shown.hovers()) {
			graphics.centeredText(client.font, rotorKeys(client.options), centre, bottom, HudColours.GREEN);
		} else {
			drawBar(graphics, client.font, shown.boosts() ? "civilizations.pilot.booster" : "civilizations.pilot.throttle",
				shown.throttle(), bottom - ROW, shown.boosts() ? HudColours.AMBER : HudColours.GREEN);
		}
		Component leave = Component.translatable(
			shown.parked() ? "civilizations.pilot.leave_parked" : "civilizations.pilot.leave_moving",
			CivKeys.LEAVE_AIRCRAFT.getTranslatedKeyMessage());
		graphics.text(client.font, leave, graphics.guiWidth() - MARGIN - client.font.width(leave), bottom, HudColours.GREEN);
		advice(shown).ifPresent(key ->
			graphics.centeredText(client.font, Component.translatable(key), centre, middle / 2, HudColours.AMBER));
	}

	private static Component rotorKeys(Options options) {
		return Component.translatable("civilizations.pilot.rotor_keys", options.keyJump.getTranslatedKeyMessage(),
			options.keyShift.getTranslatedKeyMessage(), options.keyUp.getTranslatedKeyMessage(),
			options.keyDown.getTranslatedKeyMessage());
	}

	static Optional<String> advice(Instruments shown) {
		if (shown.fuel() <= 0) {
			return Optional.of("civilizations.pilot.no_fuel");
		}
		if (shown.hovers()) {
			return Optional.empty();
		}
		if (shown.waits()) {
			return Optional.of("civilizations.craft.waiting");
		}
		if (shown.grounded()) {
			if (shown.catapultReady()) {
				return Optional.of("civilizations.pilot.catapult_ready");
			}
			return shown.fastEnough() ? Optional.of("civilizations.pilot.lift_off")
				: shown.throttle() <= 0 ? Optional.of("civilizations.pilot.more_power") : Optional.empty();
		}
		return shown.fastEnough() ? Optional.empty() : Optional.of("civilizations.pilot.too_slow");
	}

	private static void drawMarker(GuiGraphicsExtractor graphics, Vec3 place) {
		if (Math.abs(place.x) > 1 || Math.abs(place.y) > 1 || place.z > 1) {
			return;
		}
		int x = (int) Math.round((place.x + 1) / 2 * graphics.guiWidth());
		int y = (int) Math.round((1 - place.y) / 2 * graphics.guiHeight());
		graphics.fill(x - GAP - ARM, y, x - GAP, y + 1, HudColours.GREEN);
		graphics.fill(x + GAP + 1, y, x + GAP + ARM + 1, y + 1, HudColours.GREEN);
		graphics.fill(x, y - GAP - ARM, x + 1, y - GAP, HudColours.GREEN);
		graphics.fill(x, y + GAP + 1, x + 1, y + GAP + ARM + 1, HudColours.GREEN);
		graphics.fill(x, y, x + 1, y + 1, HudColours.GREEN);
	}

	private static void drawBar(GuiGraphicsExtractor graphics, Font font, String key, double part, int top, int colour) {
		graphics.text(font, Component.translatable(key, Math.round(part * 100)), MARGIN, top, colour);
		int bar = top + BAR_BELOW_TEXT;
		graphics.fill(MARGIN, bar, MARGIN + BAR_WIDTH, bar + BAR_HEIGHT, HudColours.DARK);
		graphics.fill(MARGIN, bar, MARGIN + (int) Math.round(BAR_WIDTH * part), bar + BAR_HEIGHT, colour);
	}
}
