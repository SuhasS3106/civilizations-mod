package io.github.suhass3106.civilizations.client.hud;

import io.github.suhass3106.civilizations.CivilizationsMod;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

public final class ScopeOverlay {
	private static final Identifier VIEW =
		Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "textures/gui/gun_scope.png");
	private static final int BLACK = 0xFF000000;

	private ScopeOverlay() {
	}

	public static HudElement when(Predicate<Minecraft> shown) {
		return (graphics, tracker) -> {
			if (shown.test(Minecraft.getInstance())) {
				draw(graphics);
			}
		};
	}

	private static void draw(GuiGraphicsExtractor graphics) {
		int width = graphics.guiWidth();
		int height = graphics.guiHeight();
		int size = Math.min(width, height);
		int left = (width - size) / 2;
		int top = (height - size) / 2;
		graphics.blit(RenderPipelines.GUI_TEXTURED, VIEW, left, top, 0, 0, size, size, size, size);
		graphics.fill(0, 0, width, top, BLACK);
		graphics.fill(0, top + size, width, height, BLACK);
		graphics.fill(0, top, left, top + size, BLACK);
		graphics.fill(left + size, top, width, top + size, BLACK);
	}
}
