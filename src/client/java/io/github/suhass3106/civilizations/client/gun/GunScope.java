package io.github.suhass3106.civilizations.client.gun;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.client.hud.ScopeOverlay;
import io.github.suhass3106.civilizations.military.gun.GunItem;
import io.github.suhass3106.civilizations.military.gun.GunParts;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

public final class GunScope {
	private GunScope() {
	}

	static void register() {
		HudElementRegistry.attachElementBefore(VanillaHudElements.CROSSHAIR,
			Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "gun_scope"), ScopeOverlay.when(GunScope::isShown));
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
}
