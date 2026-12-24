package io.github.suhass3106.civilizations.client.gun;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.client.input.CivKeys;
import io.github.suhass3106.civilizations.military.gun.GunState;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class GunHud {
	private static final int BELOW_CROSSHAIR = 14;
	private static final int BAR_WIDTH = 40;
	private static final int BAR_HEIGHT = 3;
	private static final int WHITE = 0xFFFFFFFF;
	private static final int AMBER = 0xFFFFAA00;
	private static final int DARK = 0x90000000;

	private static long seenEnd;
	private static long seenTicks = 1;

	private GunHud() {
	}

	static void register() {
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "gun"), GunHud::draw);
	}

	private static void draw(GuiGraphicsExtractor graphics, DeltaTracker tracker) {
		Minecraft client = Minecraft.getInstance();
		if (!GunControls.active(client)) {
			return;
		}
		GunState state = GunState.of(client.player.getMainHandItem());
		int centre = graphics.guiWidth() / 2;
		int top = graphics.guiHeight() / 2 + BELOW_CROSSHAIR;
		long left = state.reloadEnds() - client.level.getGameTime();
		if (left > 0) {
			drawReload(graphics, state, left, centre, top);
		} else if (state.loaded() == 0) {
			graphics.centeredText(client.font, Component.translatable("civilizations.gun.empty",
				CivKeys.RELOAD.getTranslatedKeyMessage()), centre, top, AMBER);
		}
	}

	private static void drawReload(GuiGraphicsExtractor graphics, GunState state, long left, int centre, int top) {
		if (seenEnd != state.reloadEnds()) {
			seenEnd = state.reloadEnds();
			seenTicks = left;
		}
		int start = centre - BAR_WIDTH / 2;
		int done = (int) (BAR_WIDTH * (seenTicks - left) / seenTicks);
		graphics.fill(start, top, start + BAR_WIDTH, top + BAR_HEIGHT, DARK);
		graphics.fill(start, top, start + done, top + BAR_HEIGHT, WHITE);
	}
}
