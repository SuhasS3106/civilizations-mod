package io.github.suhass3106.civilizations.client.gun;

import io.github.suhass3106.civilizations.client.input.CivKeys;
import io.github.suhass3106.civilizations.client.placement.PlacementSession;
import io.github.suhass3106.civilizations.military.gun.GunItem;
import io.github.suhass3106.civilizations.network.GunPayloads.GunFire;
import io.github.suhass3106.civilizations.network.GunPayloads.GunReload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

public final class GunControls {
	private GunControls() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(GunControls::reload);
		ClientTickEvents.END_CLIENT_TICK.register(GunAim::tick);
		BulletTrails.register();
		GunScope.register();
		GunHud.register();
	}

	public static boolean active(Minecraft client) {
		return client.player != null && !client.player.isSpectator() && GunItem.isHeldBy(client.player);
	}

	public static void fire(Minecraft client) {
		if (clicked(client.options.keyAttack)) {
			ClientPlayNetworking.send(new GunFire(GunItem.isAimedBy(client.player)));
		}
	}

	private static void reload(Minecraft client) {
		if (clicked(CivKeys.RELOAD) && active(client) && !PlacementSession.get().active()) {
			ClientPlayNetworking.send(new GunReload());
		}
	}

	private static boolean clicked(KeyMapping key) {
		boolean clicked = false;
		while (key.consumeClick()) {
			clicked = true;
		}
		return clicked;
	}
}
