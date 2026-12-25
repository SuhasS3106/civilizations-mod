package io.github.suhass3106.civilizations.client.hud;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.network.TiredStage;
import io.github.suhass3106.civilizations.sim.military.Fatigue;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public final class TiredEdges {
	private static final int LARGEST_ALPHA = 200;
	private static final int BANDS = 24;
	private static final double WIDTH = 0.25;

	private static int stage;

	private TiredEdges() {
	}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(TiredStage.TYPE, (payload, context) -> stage = payload.stage());
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> stage = 0);
		HudElementRegistry.addFirst(Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "tired_edges"),
			TiredEdges::draw);
	}

	private static void draw(GuiGraphicsExtractor graphics, DeltaTracker tracker) {
		if (stage <= 0) {
			return;
		}
		int width = graphics.guiWidth();
		int height = graphics.guiHeight();
		double depth = Math.min(width, height) * WIDTH;
		for (int band = 0; band < BANDS; band++) {
			int inner = (int) (depth * (band + 1) / BANDS);
			int outer = (int) (depth * band / BANDS);
			frame(graphics, width, height, outer, inner, colour(band));
		}
	}

	private static int colour(int band) {
		double fade = 1 - (double) band / BANDS;
		int alpha = (int) (LARGEST_ALPHA * Math.min(stage, Fatigue.HURT) / Fatigue.HURT * fade * fade);
		return alpha << 24;
	}

	private static void frame(GuiGraphicsExtractor graphics, int width, int height, int outer, int inner, int colour) {
		graphics.fill(outer, outer, width - outer, inner, colour);
		graphics.fill(outer, height - inner, width - outer, height - outer, colour);
		graphics.fill(outer, inner, inner, height - inner, colour);
		graphics.fill(width - inner, inner, width - outer, height - inner, colour);
	}
}
