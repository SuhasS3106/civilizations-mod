package io.github.suhass3106.civilizations.client.river;

import io.github.suhass3106.civilizations.network.RiverTilePayload;
import io.github.suhass3106.civilizations.river.RiverCurrent;
import io.github.suhass3106.civilizations.river.RiverTile;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLevelEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class ClientRivers {
	private static final Map<Long, RiverTile> TILES = new HashMap<>();

	private ClientRivers() {
	}

	public static void register() {
		RiverCurrent.useClientTiles(key -> Optional.ofNullable(TILES.get(key)));
		ClientPlayNetworking.registerGlobalReceiver(RiverTilePayload.TYPE,
			(payload, context) -> TILES.put(payload.key(), payload.tile()));
		ClientLevelEvents.AFTER_CLIENT_LEVEL_CHANGE.register((client, level) -> TILES.clear());
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(TILES::clear));
		RiverRipples.register();
	}
}
