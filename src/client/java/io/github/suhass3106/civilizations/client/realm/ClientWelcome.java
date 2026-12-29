package io.github.suhass3106.civilizations.client.realm;

import io.github.suhass3106.civilizations.client.screen.WelcomeScreen;
import io.github.suhass3106.civilizations.network.RealmPayloads.Welcome;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;

public final class ClientWelcome {
	private static Welcome waiting;

	private ClientWelcome() {
	}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(Welcome.TYPE,
			(payload, context) -> context.client().execute(() -> waiting = payload));
		ClientTickEvents.END_CLIENT_TICK.register(ClientWelcome::showWhenTheWorldIsVisible);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> waiting = null));
	}

	private static void showWhenTheWorldIsVisible(Minecraft client) {
		if (waiting != null && client.player != null && client.gui.screen() == null) {
			client.gui.setScreen(new WelcomeScreen(waiting));
			waiting = null;
		}
	}
}
