package io.github.suhass3106.civilizations.client.hud;

import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class HudCross {
	private static final int GAP = 5;
	private static final int ARM = 8;

	private HudCross() {
	}

	public static void draw(GuiGraphicsExtractor graphics, int centre, int middle) {
		graphics.fill(centre - GAP - ARM, middle, centre - GAP, middle + 1, HudColours.GREEN);
		graphics.fill(centre + GAP + 1, middle, centre + GAP + ARM + 1, middle + 1, HudColours.GREEN);
		graphics.fill(centre, middle - GAP - ARM, centre + 1, middle - GAP, HudColours.GREEN);
		graphics.fill(centre, middle + GAP + 1, centre + 1, middle + GAP + ARM + 1, HudColours.GREEN);
	}
}
