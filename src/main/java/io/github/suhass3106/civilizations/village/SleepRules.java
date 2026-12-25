package io.github.suhass3106.civilizations.village;

import io.github.suhass3106.civilizations.network.TiredStage;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.military.Fatigue;
import io.github.suhass3106.civilizations.sim.military.news.KnownAttacks;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.stats.Stats;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.player.Player.BedSleepingProblem;

public final class SleepRules {
	public static final int REST_TICKS = 1200;
	private static final int INTERVAL = 20;
	private static final int DAMAGE_INTERVAL = 200;
	private static final int EFFECT_TICKS = 60;
	private static final double REST_DISTANCE = 3;
	private static final Map<UUID, Rest> RESTS = new HashMap<>();
	private static final Map<ServerGamePacketListenerImpl, Integer> SHOWN = new WeakHashMap<>();

	private record Rest(BlockPos bed, long start) {
	}

	private SleepRules() {
	}

	public static void register() {
		EntitySleepEvents.ALLOW_SLEEPING.register((player, bed) -> {
			if (!(player instanceof ServerPlayer sleeper)) {
				return null;
			}
			Optional<Component> refusal = refusal(sleeper);
			refusal.ifPresent(reason -> rest(sleeper, bed));
			return refusal.map(BedSleepingProblem::new).orElse(null);
		});
		ServerTickEvents.END_SERVER_TICK.register(SleepRules::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> RESTS.clear());
	}

	public static Optional<Component> refusal(ServerPlayer player) {
		return CivServer.find(player.level().getServer())
			.flatMap(civ -> KnownAttacks.on(civ.state(), new PlayerRef(player.getUUID())))
			.map(village -> Component.translatable("civilizations.message.no_sleep", village.name));
	}

	private static void rest(ServerPlayer player, BlockPos bed) {
		RESTS.putIfAbsent(player.getUUID(), new Rest(bed.immutable(), player.level().getServer().getTickCount()));
	}

	public static int stage(ServerPlayer player) {
		if (player.isCreative() || player.isSpectator()) {
			return 0;
		}
		return Fatigue.stage(player.getStats().getValue(Stats.CUSTOM.get(Stats.TIME_SINCE_REST)));
	}

	private static void tick(MinecraftServer server) {
		int now = server.getTickCount();
		if (now % INTERVAL != 0) {
			return;
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			continueTheRest(player, now);
			int stage = stage(player);
			apply(player, stage, now);
			show(player, stage);
		}
	}

	private static void show(ServerPlayer player, int stage) {
		if (SHOWN.getOrDefault(player.connection, 0) != stage && ServerPlayNetworking.canSend(player, TiredStage.TYPE)) {
			SHOWN.put(player.connection, stage);
			ServerPlayNetworking.send(player, new TiredStage(stage));
		}
	}

	private static void continueTheRest(ServerPlayer player, long now) {
		Rest rest = RESTS.get(player.getUUID());
		if (rest == null) {
			return;
		}
		if (!player.blockPosition().closerThan(rest.bed(), REST_DISTANCE)) {
			RESTS.remove(player.getUUID());
			player.sendOverlayMessage(Component.translatable("civilizations.message.rest_stopped"));
		} else if (now - rest.start() >= REST_TICKS) {
			RESTS.remove(player.getUUID());
			player.resetStat(Stats.CUSTOM.get(Stats.TIME_SINCE_REST));
			player.sendOverlayMessage(Component.translatable("civilizations.message.rested"));
		}
	}

	public static void apply(ServerPlayer player, int stage, long now) {
		if (stage >= Fatigue.SLOW) {
			give(player, MobEffects.SLOWNESS);
		}
		if (stage >= Fatigue.WEAK) {
			give(player, MobEffects.WEAKNESS);
		}
		float damage = Fatigue.damage(stage, player.getHealth());
		if (damage > 0 && now % DAMAGE_INTERVAL == 0) {
			player.hurtServer(player.level(), player.damageSources().starve(), damage);
		}
	}

	private static void give(ServerPlayer player, Holder<MobEffect> effect) {
		player.addEffect(new MobEffectInstance(effect, EFFECT_TICKS, 0, true, false, true));
	}

	public static void wake(ServerPlayer player) {
		if (player.isSleeping() && refusal(player).isPresent()) {
			player.stopSleepInBed(true, true);
		}
	}
}
