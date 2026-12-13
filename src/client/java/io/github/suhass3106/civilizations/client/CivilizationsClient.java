package io.github.suhass3106.civilizations.client;

import io.github.suhass3106.civilizations.client.input.CivKeys;
import io.github.suhass3106.civilizations.client.placement.GhostRenderer;
import io.github.suhass3106.civilizations.client.realm.ClientRealm;
import io.github.suhass3106.civilizations.client.placement.PlacementHud;
import io.github.suhass3106.civilizations.client.placement.PlacementSession;
import io.github.suhass3106.civilizations.network.CivPayloads.PlacementEnd;
import io.github.suhass3106.civilizations.network.CivPayloads.PlacementStart;
import io.github.suhass3106.civilizations.network.CivPayloads.PlacementVerdict;
import io.github.suhass3106.civilizations.citizen.CivEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.entity.VillagerRenderer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class CivilizationsClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		CivKeys.load();
		ClientRealm.register();
		EntityRendererRegistry.register(CivEntities.CITIZEN, VillagerRenderer::new);
		PlacementSession session = PlacementSession.get();
		ClientPlayNetworking.registerGlobalReceiver(PlacementStart.TYPE,
			(payload, context) -> session.begin(payload, context.client()));
		ClientPlayNetworking.registerGlobalReceiver(PlacementVerdict.TYPE,
			(payload, context) -> session.onVerdict(payload));
		ClientPlayNetworking.registerGlobalReceiver(PlacementEnd.TYPE,
			(payload, context) -> session.onEnd(payload, context.client()));
		ClientTickEvents.END_CLIENT_TICK.register(session::tick);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> session.end());
		GhostRenderer.register();
		PlacementHud.register();
	}
}
