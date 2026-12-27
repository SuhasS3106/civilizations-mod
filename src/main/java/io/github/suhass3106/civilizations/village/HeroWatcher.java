package io.github.suhass3106.civilizations.village;

import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.reputation.Crowning;
import io.github.suhass3106.civilizations.sim.reputation.Standing;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import io.github.suhass3106.civilizations.world.TickSlot;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;

public final class HeroWatcher {
	private static final int INTERVAL_TICKS = 100;
	private static final Map<UUID, Integer> HERO_DURATIONS = new HashMap<>();

	private HeroWatcher() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(HeroWatcher::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> HERO_DURATIONS.clear());
	}

	public static void tick(MinecraftServer server) {
		if (!TickSlot.HEROES.isDue(server.getTickCount(), INTERVAL_TICKS)) {
			return;
		}
		CivServer civ = CivServer.get(server);
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			markIfHero(civ, player);
		}
	}

	public static void onRaidVictory(CivServer civ, ServerLevel level) {
		for (ServerPlayer player : level.players()) {
			markIfHero(civ, player);
		}
	}

	static void markIfHero(CivServer civ, ServerPlayer player) {
		MobEffectInstance effect = player.level().dimension() == Level.OVERWORLD
			? player.getEffect(MobEffects.HERO_OF_THE_VILLAGE)
			: null;
		if (effect == null) {
			HERO_DURATIONS.remove(player.getUUID());
			return;
		}
		int duration = effect.getDuration();
		Integer previous = HERO_DURATIONS.get(player.getUUID());
		if (previous != null && duration <= previous) {
			HERO_DURATIONS.put(player.getUUID(), duration);
			return;
		}
		markHero(civ, player, duration);
	}

	private static void markHero(CivServer civ, ServerPlayer player, int duration) {
		Optional<Village> found = Villages.containing(
			civ.state(), Positions.toPos(player.blockPosition()));
		Optional<Kingdom> kingdom = found.flatMap(v -> Kingdoms.of(civ.state(), v.id));
		if (kingdom.isEmpty()) {
			return;
		}
		HERO_DURATIONS.put(player.getUUID(), duration);
		Kingdom target = kingdom.get();
		PlayerRef ref = new PlayerRef(player.getUUID());
		Standing before = Standing.of(target.reputation.getOrDefault(ref, 0), civ.kingdomSettings());
		long day = civ.state().lastTick / Simulation.DAY_TICKS;
		if (Crowning.grantHero(civ.state(), target, ref, civ.kingdomSettings(), day)) {
			Standing after = Standing.of(target.reputation.getOrDefault(ref, 0), civ.kingdomSettings());
			ReputationListeners.notifyStanding(player, target, before, after);
			civ.markDirty();
		}
	}
}
