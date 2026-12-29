package io.github.suhass3106.civilizations.client.realm;

import io.github.suhass3106.civilizations.client.input.CivKeys;
import io.github.suhass3106.civilizations.client.map.ForecastTiles;
import io.github.suhass3106.civilizations.client.screen.CoronationScreen;
import io.github.suhass3106.civilizations.client.screen.MembersScreen;
import io.github.suhass3106.civilizations.client.screen.PreCrownScreen;
import io.github.suhass3106.civilizations.client.screen.RoyalScreen;
import io.github.suhass3106.civilizations.client.toast.CivToast;
import io.github.suhass3106.civilizations.network.RealmPayloads.ActionResult;
import io.github.suhass3106.civilizations.network.RealmPayloads.BuildingToast;
import io.github.suhass3106.civilizations.network.RealmPayloads.CoronationOffer;
import io.github.suhass3106.civilizations.network.RealmPayloads.CoronationResult;
import io.github.suhass3106.civilizations.network.RealmPayloads.HintToast;
import io.github.suhass3106.civilizations.network.RealmPayloads.MapFocus;
import io.github.suhass3106.civilizations.network.RealmPayloads.RealmClose;
import io.github.suhass3106.civilizations.network.RealmPayloads.RealmDelta;
import io.github.suhass3106.civilizations.network.RealmPayloads.RealmOpen;
import io.github.suhass3106.civilizations.network.RealmPayloads.ReputationView;
import io.github.suhass3106.civilizations.network.RealmPayloads.TerrainTiles;
import io.github.suhass3106.civilizations.ui.view.RealmModel;
import io.github.suhass3106.civilizations.ui.view.RealmView;
import java.util.Optional;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;

public final class ClientRealm {
	private static final ClientRealm INSTANCE = new ClientRealm();

	private final RealmModel model = new RealmModel();
	private final ForecastTiles terrain = new ForecastTiles();
	private ActionResult lastResult;

	private ClientRealm() {
	}

	public static ClientRealm get() {
		return INSTANCE;
	}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(RealmDelta.TYPE,
			(payload, context) -> context.client().execute(() -> INSTANCE.onDelta(payload, context.client())));
		ClientPlayNetworking.registerGlobalReceiver(TerrainTiles.TYPE,
			(payload, context) -> context.client().execute(() -> INSTANCE.onTerrain(payload)));
		ClientPlayNetworking.registerGlobalReceiver(ReputationView.TYPE,
			(payload, context) -> context.client().execute(() -> context.client().gui.setScreen(
				ClientMembers.sheet().isPresent() ? new MembersScreen() : new PreCrownScreen(payload))));
		ClientPlayNetworking.registerGlobalReceiver(CoronationOffer.TYPE,
			(payload, context) -> context.client().execute(() -> context.client().gui.setScreen(new CoronationScreen(payload))));
		ClientPlayNetworking.registerGlobalReceiver(CoronationResult.TYPE,
			(payload, context) -> context.client().execute(() -> INSTANCE.onCoronationResult(payload, context.client())));
		ClientPlayNetworking.registerGlobalReceiver(ActionResult.TYPE,
			(payload, context) -> context.client().execute(() -> INSTANCE.onResult(payload, context.client())));
		ClientPlayNetworking.registerGlobalReceiver(BuildingToast.TYPE,
			(payload, context) -> context.client().execute(() ->
				context.client().gui.toastManager().addToast(CivToast.building(payload))));
		ClientPlayNetworking.registerGlobalReceiver(HintToast.TYPE,
			(payload, context) -> context.client().execute(() ->
				context.client().gui.toastManager().addToast(CivToast.hint(payload))));
		ClientTickEvents.END_CLIENT_TICK.register(INSTANCE::tick);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
				INSTANCE.model.close();
				INSTANCE.terrain.clear();
				INSTANCE.lastResult = null;
			});
	}

	public Optional<RealmView> view() {
		return model.view();
	}

	public Optional<ActionResult> lastResult() {
		return Optional.ofNullable(lastResult);
	}

	public ForecastTiles terrain() {
		return terrain;
	}

	public void focusMap(int chunkX, int chunkZ) {
		if (ClientPlayNetworking.canSend(MapFocus.TYPE)) {
			ClientPlayNetworking.send(new MapFocus(chunkX, chunkZ));
		}
	}

	private void onTerrain(TerrainTiles payload) {
		if (model.view().isPresent()) {
			terrain.accept(payload.tiles());
		}
	}

	public void closeScreen() {
		model.close();
		terrain.clear();
		lastResult = null;
		if (ClientPlayNetworking.canSend(RealmClose.TYPE)) {
			ClientPlayNetworking.send(new RealmClose());
		}
	}

	private void tick(Minecraft client) {
		while (CivKeys.ROYAL.consumeClick()) {
			if (client.gui.screen() == null && client.player != null) {
				requestScreen();
			}
		}
	}

	public static void requestScreen() {
		ClientPlayNetworking.send(new RealmOpen());
	}

	private void onDelta(RealmDelta delta, Minecraft client) {
		model.apply(delta.full(), delta.parts());
		if (client.gui.screen() instanceof RoyalScreen screen) {
			screen.onParts(delta.parts());
		} else if (delta.full() && model.view().isPresent()) {
			client.gui.setScreen(new RoyalScreen());
		}
	}

	private void onResult(ActionResult result, Minecraft client) {
		lastResult = result;
		if (client.gui.screen() instanceof RoyalScreen screen) {
			screen.onResult();
		} else if (client.gui.screen() instanceof MembersScreen screen) {
			screen.onResult(result);
		} else if (client.gui.screen() instanceof PreCrownScreen screen) {
			screen.onResult(result);
		}
	}

	private void onCoronationResult(CoronationResult result, Minecraft client) {
		if (client.gui.screen() instanceof CoronationScreen screen) {
			screen.onResult(result);
		}
	}
}
