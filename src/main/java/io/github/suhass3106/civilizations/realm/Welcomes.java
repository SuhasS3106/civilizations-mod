package io.github.suhass3106.civilizations.realm;

import io.github.suhass3106.civilizations.network.RealmPayloads.Welcome;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.military.Roles;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.worldgen.WorldPlan;
import java.util.Optional;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class Welcomes {
	static final String SEEN_ID = "welcome";

	private Welcomes() {
	}

	public static void register() {
		ServerPlayConnectionEvents.JOIN.register((handler, packets, server) -> {
			ServerPlayer player = handler.getPlayer();
			if (ServerPlayNetworking.canSend(player, Welcome.TYPE)) {
				next(player).ifPresent(welcome -> ServerPlayNetworking.send(player, welcome));
			}
		});
	}

	static Optional<Welcome> next(ServerPlayer player) {
		if (HintsSeen.of(player).contains(SEEN_ID)) {
			return Optional.empty();
		}
		HintsSeen.add(player, SEEN_ID);
		return servesAKingdom(player) ? Optional.empty() : Optional.of(new Welcome(isNearASettlement(player)));
	}

	private static boolean servesAKingdom(ServerPlayer player) {
		return Roles.kingdomOf(CivServer.get(player.level().getServer()).state(), new PlayerRef(player.getUUID()))
			.isPresent();
	}

	private static boolean isNearASettlement(ServerPlayer player) {
		ServerLevel overworld = player.level().getServer().overworld();
		return player.level() == overworld
			&& WorldPlan.of(overworld).filter(world -> world.isNearASettlement(player.blockPosition())).isPresent();
	}
}
