package io.github.suhass3106.civilizations.client.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.network.CraftPayloads.Load;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

final class GunnerHud {
	private static final int GREEN = 0xFF7CFC8A;
	private static final int AMBER = 0xFFFFAA00;
	private static final int RED = 0xFFFF5544;
	private static final int DARK = 0x90000000;
	private static final int BAR_WIDTH = 80;
	private static final int BAR_HEIGHT = 4;
	private static final int BAR_BELOW_TEXT = 10;
	private static final int ROW = 18;
	private static final int MARGIN = 10;
	private static final int ABOVE_THE_HOTBAR = 60;
	private static final int MARK = 4;
	private static final int TEXT_BESIDE = 8;
	private static final double TICKS_PER_SECOND = 20;

	private GunnerHud() {
	}

	static void register() {
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "gunner"), GunnerHud::draw);
	}

	private static void draw(GuiGraphicsExtractor graphics, DeltaTracker tracker) {
		List<Load> loads = GunnerView.loads();
		int top = graphics.guiHeight() - ABOVE_THE_HOTBAR - ROW * loads.size();
		for (Load load : loads) {
			drawLoad(graphics, load, graphics.guiWidth() - MARGIN - BAR_WIDTH, top);
			top += ROW;
		}
		ImpactMarker.place(tracker.getGameTimeDeltaPartialTick(true)).ifPresent(place -> drawMark(graphics, place));
	}

	static double loaded(Load load) {
		return load.interval() <= 0 ? 1 : Math.clamp(1 - (double) load.ticksLeft() / load.interval(), 0, 1);
	}

	static Component text(Load load) {
		Component name = Component.translatable("civilizations.weapon." + load.weapon().replaceFirst("^.*:", ""));
		if (load.shots() <= 0) {
			return Component.translatable("civilizations.gunner.empty", name);
		}
		return load.ticksLeft() > TICKS_PER_SECOND
			? Component.translatable("civilizations.gunner.loading", name,
				(int) Math.ceil(load.ticksLeft() / TICKS_PER_SECOND))
			: Component.translatable("civilizations.gunner.ready", name, load.shots());
	}

	private static void drawLoad(GuiGraphicsExtractor graphics, Load load, int left, int top) {
		Component text = text(load);
		int colour = load.shots() <= 0 ? RED : load.ticksLeft() > 0 ? AMBER : GREEN;
		Minecraft client = Minecraft.getInstance();
		graphics.text(client.font, text, left + BAR_WIDTH - client.font.width(text), top, colour);
		int bar = top + BAR_BELOW_TEXT;
		graphics.fill(left, bar, left + BAR_WIDTH, bar + BAR_HEIGHT, DARK);
		graphics.fill(left, bar, left + (int) Math.round(BAR_WIDTH * loaded(load)), bar + BAR_HEIGHT, colour);
	}

	private static void drawMark(GuiGraphicsExtractor graphics, Vec3 place) {
		Minecraft client = Minecraft.getInstance();
		Vec3 onScreen = client.gameRenderer.projectPointToScreen(place);
		if (Math.abs(onScreen.x) > 1 || Math.abs(onScreen.y) > 1 || onScreen.z > 1) {
			return;
		}
		int x = (int) Math.round((onScreen.x + 1) / 2 * graphics.guiWidth());
		int y = (int) Math.round((1 - onScreen.y) / 2 * graphics.guiHeight());
		graphics.fill(x - MARK, y - MARK, x + MARK + 1, y - MARK + 1, AMBER);
		graphics.fill(x - MARK, y + MARK, x + MARK + 1, y + MARK + 1, AMBER);
		graphics.fill(x - MARK, y - MARK, x - MARK + 1, y + MARK, AMBER);
		graphics.fill(x + MARK, y - MARK, x + MARK + 1, y + MARK, AMBER);
		graphics.text(client.font, Component.translatable("civilizations.gunner.distance",
			Math.round(place.distanceTo(client.player.position()))), x + TEXT_BESIDE, y - MARK, AMBER);
	}
}
