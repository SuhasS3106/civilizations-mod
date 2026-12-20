package io.github.suhass3106.civilizations.village;

import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.Optional;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;

public final class HeroWatcher {
	private static final int INTERVAL_TICKS = 100;

	private HeroWatcher() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(HeroWatcher::tick);
	}

	public static void tick(MinecraftServer server) {
		if (server.getTickCount() % INTERVAL_TICKS != 0) {
			return;
		}
		CivServer civ = CivServer.get(server);
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			markIfHero(civ, player);
		}
	}

	static void markIfHero(CivServer civ, ServerPlayer player) {
		if (player.level().dimension() == Level.OVERWORLD && player.hasEffect(MobEffects.HERO_OF_THE_VILLAGE)) {
			markHero(civ, player);
		}
	}

	private static void markHero(CivServer civ, ServerPlayer player) {
		Optional<Village> found = Villages.containing(
			civ.state(), Positions.toPos(player.blockPosition()));
		Optional<Kingdom> kingdom = found.flatMap(v -> Kingdoms.of(civ.state(), v.id));
		if (kingdom.isPresent() && kingdom.get().heroes.add(new PlayerRef(player.getUUID()))) {
			civ.markDirty();
		}
	}
}
