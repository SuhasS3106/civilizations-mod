package io.github.suhass3106.civilizations.client.gun;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.military.gun.GunItem;
import io.github.suhass3106.civilizations.military.gun.GunParts;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

public final class GunScope {
	private static final Identifier VIEW =
		Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "textures/gui/gun_scope.png");
	private static final int BLACK = 0xFF000000;

	private GunScope() {
	}

	static void register() {
		HudElementRegistry.attachElementBefore(VanillaHudElements.CROSSHAIR,
			Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "gun_scope"), GunScope::draw);
		HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, crosshair -> (graphics, tracker) -> {
			if (!isShown(Minecraft.getInstance())) {
				crosshair.extractRenderState(graphics, tracker);
			}
		});
	}

	public static boolean isShown(Minecraft client) {
		return GunControls.active(client) && client.player.isAlive() && client.gui.screen() == null
			&& client.options.getCameraType().isFirstPerson() && client.getCameraEntity() == client.player
			&& GunItem.isReadyToAim(client.player) && GunParts.feel(client.player.getUseItem()).scope();
	}

	public static float view(Minecraft client) {
		return GunParts.feel(client.player.getUseItem()).view();
	}

	public static double slower(double turn) {
		Minecraft client = Minecraft.getInstance();
		return isShown(client) ? turn * view(client) : turn;
	}

	private static void draw(GuiGraphicsExtractor graphics, DeltaTracker tracker) {
		if (!isShown(Minecraft.getInstance())) {
			return;
		}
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
