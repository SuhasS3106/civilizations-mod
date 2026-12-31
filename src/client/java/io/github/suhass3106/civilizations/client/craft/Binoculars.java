package io.github.suhass3106.civilizations.client.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.client.hud.ScopeOverlay;
import io.github.suhass3106.civilizations.sim.military.craft.SeatWork;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

public final class Binoculars {
	static final float ZOOM = 1 / 8F;

	private Binoculars() {
	}

	static void register() {
		HudElementRegistry.attachElementBefore(VanillaHudElements.CROSSHAIR,
			Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "binoculars"), ScopeOverlay.when(Binoculars::isShown));
	}

	public static boolean isShown(Minecraft client) {
		return client.player != null && client.player.isAlive() && client.gui.screen() == null
			&& client.options.getCameraType().isFirstPerson() && client.getCameraEntity() == client.player
			&& client.options.keyUse.isDown()
			&& GunnerView.seat().filter(SeatWork::looksFar).isPresent();
	}

	public static double slower(double turn) {
		return isShown(Minecraft.getInstance()) ? turn * ZOOM : turn;
	}
}
