package io.github.suhass3106.civilizations.client.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.client.input.CivKeys;
import io.github.suhass3106.civilizations.military.craft.CraftBody;
import io.github.suhass3106.civilizations.sim.military.craft.DroneLink;
import java.util.Optional;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

final class DroneHud {
	private static final int GREEN = 0xFF7CFC8A;
	private static final int AMBER = 0xFFFFAA00;
	private static final int RED = 0xFFFF5544;
	private static final int WHITE = 0xFFFFFFFF;
	private static final int DARK = 0x90000000;
	private static final int TICKS_PER_SECOND = 20;
	private static final int KEYS_DURATION_TICKS = 100;
	private static final int FLASH_PERIOD = 10;
	private static final int MARGIN = 10;
	private static final int ROW = 12;
	private static final int GAP = 5;
	private static final int ARM = 8;
	private static final int RING_WIDTH = 44;
	private static final int RING_HEIGHT = 4;
	private static final int RING_OFFSET_Y = 18;
	private static final int SIDE_OFFSET = 90;
	private static final int NOISE_STRIPS = 24;

	private DroneHud() {
	}

	static void register() {
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "drone"), DroneHud::draw);
	}

	private static void draw(GuiGraphicsExtractor graphics, DeltaTracker tracker) {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null || client.level == null) {
			return;
		}
		if (RemoteCamera.signalLostTicks() > 0) {
			drawSignalLost(graphics, client);
			return;
		}
		Optional<CraftBody> found = DroneSeat.active();
		if (found.isEmpty()) {
			return;
		}
		CraftBody body = found.get();
		int width = graphics.guiWidth();
		int height = graphics.guiHeight();
		int centre = width / 2;
		int middle = height / 2;
		double distance = client.player.position().distanceTo(body.position());
		double signal = DroneLink.signal(distance);
		float noise = SignalNoise.strength(signal);
		if (noise > 0.0F) {
			drawNoise(graphics, width, height, noise, client.level.getGameTime());
		}
		drawCross(graphics, centre, middle);
		float hold = HoldRing.share(DroneSeat.holdTicks());
		if (hold > 0.0F) {
			int left = centre - RING_WIDTH / 2;
			int top = middle + RING_OFFSET_Y;
			graphics.fill(left, top, left + RING_WIDTH, top + RING_HEIGHT, DARK);
			graphics.fill(left, top, left + Math.round(RING_WIDTH * hold), top + RING_HEIGHT, RED);
		}
		long altitude = Math.max(0, Math.round(body.getY() - body.ground().height(body.getX(), body.getZ())));
		long speed = Math.round(body.motion().speed() * TICKS_PER_SECOND);
		Component leftTop = Component.translatable("civilizations.drone.height", altitude);
		Component leftBottom = Component.translatable("civilizations.drone.speed", speed);
		graphics.text(client.font, leftTop, Math.max(MARGIN, centre - SIDE_OFFSET - client.font.width(leftTop)),
			middle - ROW, GREEN);
		graphics.text(client.font, leftBottom, Math.max(MARGIN, centre - SIDE_OFFSET - client.font.width(leftBottom)),
			middle + 2, GREEN);
		Component right = Component.translatable("civilizations.drone.distance", Math.round(distance));
		graphics.text(client.font, right, Math.min(width - MARGIN - client.font.width(right), centre + SIDE_OFFSET),
			middle - ROW / 2, GREEN);
		int signalPct = (int) Math.round(signal * 100);
		boolean flashRed = DroneLink.isWeak(signal) && (client.level.getGameTime() / FLASH_PERIOD) % 2 == 0;
		int signalColor = DroneLink.isWeak(signal) ? (flashRed ? RED : AMBER) : GREEN;
		Component signalText = Component.translatable("civilizations.drone.signal", signalPct);
		graphics.text(client.font, signalText, width - MARGIN - client.font.width(signalText), MARGIN, signalColor);
		int chargePct = (int) Math.round(DroneSeat.charge() * 100.0 / DroneLink.FULL);
		int chargeColor = DroneLink.isLow(DroneSeat.charge()) ? RED : GREEN;
		Component chargeText = Component.translatable("civilizations.drone.charge", chargePct);
		graphics.text(client.font, chargeText, width - MARGIN - client.font.width(chargeText), MARGIN + ROW,
			chargeColor);
		if (DroneSeat.isReturning()) {
			Component back = Component.translatable("civilizations.drone.returning");
			graphics.text(client.font, back, width - MARGIN - client.font.width(back), MARGIN + ROW * 2, AMBER);
		}
		Component ammo = Component.translatable("civilizations.drone.cartridges", DroneSeat.cartridges());
		graphics.centeredText(client.font, ammo, centre, height - MARGIN - ROW, GREEN);
		if (DroneSeat.ticksActive() <= KEYS_DURATION_TICKS) {
			Component keys = Component.translatable("civilizations.drone.keys",
				CivKeys.LEAVE_AIRCRAFT.getTranslatedKeyMessage());
			graphics.centeredText(client.font, keys, centre, height - MARGIN - ROW * 2 - 2, WHITE);
		}
	}

	private static void drawCross(GuiGraphicsExtractor graphics, int centre, int middle) {
		graphics.fill(centre - GAP - ARM, middle, centre - GAP, middle + 1, GREEN);
		graphics.fill(centre + GAP + 1, middle, centre + GAP + ARM + 1, middle + 1, GREEN);
		graphics.fill(centre, middle - GAP - ARM, centre + 1, middle - GAP, GREEN);
		graphics.fill(centre, middle + GAP + 1, centre + 1, middle + GAP + ARM + 1, GREEN);
	}

	private static void drawSignalLost(GuiGraphicsExtractor graphics, Minecraft client) {
		int width = graphics.guiWidth();
		int height = graphics.guiHeight();
		graphics.fill(0, 0, width, height, 0xCC101010);
		drawNoise(graphics, width, height, 1.0F, client.level.getGameTime());
		Component lost = Component.translatable("civilizations.drone.signal_lost");
		graphics.centeredText(client.font, lost, width / 2, height / 2 - 4, RED);
	}

	static void drawNoise(GuiGraphicsExtractor graphics, int width, int height, float strength, long tick) {
		int alpha = Math.min(180, Math.round(strength * 140));
		int color = (alpha << 24) | 0xCCCCCC;
		int stripHeight = Math.max(2, height / NOISE_STRIPS);
		for (int i = 0; i < NOISE_STRIPS; i++) {
			long seed = (tick * 31L + i * 17L) & 0xFFFFL;
			if ((seed % 3) != 0) {
				continue;
			}
			int y = i * stripHeight;
			int x0 = (int) ((seed * 37L) % Math.max(1, width / 2));
			int w = (int) (width * (0.25 + 0.5 * strength));
			graphics.fill(x0, y, Math.min(width, x0 + w), Math.min(height, y + stripHeight / 2), color);
		}
	}
}
