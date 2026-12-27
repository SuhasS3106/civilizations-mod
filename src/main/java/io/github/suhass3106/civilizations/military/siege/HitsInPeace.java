package io.github.suhass3106.civilizations.military.siege;

import io.github.suhass3106.civilizations.military.Attackers;
import io.github.suhass3106.civilizations.military.craft.CraftBody;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.Members;
import io.github.suhass3106.civilizations.sim.kingdom.Relations;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.reputation.Reputation;
import io.github.suhass3106.civilizations.sim.reputation.Standing;
import io.github.suhass3106.civilizations.village.ReputationListeners;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

public final class HitsInPeace {
	private static final String SHELLING = "shelling";
	private static final int RELATION = -2;
	private static final int MOST_POINTS = 10;
	private static final long TICKS_BETWEEN_MESSAGES = 200;

	public record Broken(Village village, Entity shooter, int blocks, boolean isAShot) {
	}

	private record MessageKey(UUID player, int villageId) {
	}

	private static final Map<MessageKey, Long> LAST_MESSAGE = new HashMap<>();

	private HitsInPeace() {
	}

	static int points(int blocks) {
		return Math.clamp(blocks, 1, MOST_POINTS);
	}

	static void clear() {
		LAST_MESSAGE.clear();
	}

	public static void report(ServerLevel level, CivServer civ, Broken broken) {
		Optional<Kingdom> owner = Kingdoms.of(civ.state(), broken.village().id);
		Optional<ServerPlayer> player = player(broken.shooter());
		if (owner.isPresent() && player.isPresent()) {
			report(level, civ, broken, owner.get(), player.get());
		}
	}

	private static void report(ServerLevel level, CivServer civ, Broken broken, Kingdom owner, ServerPlayer player) {
		CivWorldState state = civ.state();
		PlayerRef ref = new PlayerRef(player.getUUID());
		OptionalInt attacker = Attackers.kingdom(state, player);
		if (Members.isMember(state, owner.id, ref)
			|| attacker.isPresent() && Wars.atWar(state, owner.id, attacker.getAsInt())) {
			return;
		}
		Standing before = Standing.of(owner.reputation.getOrDefault(ref, 0), civ.kingdomSettings());
		Reputation.apply(owner, ref, -points(broken.blocks()), state.lastTick / Simulation.DAY_TICKS);
		int now = owner.reputation.get(ref);
		if (broken.isAShot()) {
			attacker.ifPresent(kingdomId -> Relations.event(owner, kingdomId, SHELLING, RELATION));
		}
		tell(level, broken.village(), player, now);
		ReputationListeners.notifyStanding(player, owner, before, Standing.of(now, civ.kingdomSettings()));
		civ.markDirty();
	}

	private static void tell(ServerLevel level, Village village, ServerPlayer player, int reputation) {
		long now = level.getGameTime();
		LAST_MESSAGE.values().removeIf(tick -> now - tick >= TICKS_BETWEEN_MESSAGES);
		if (player.connection != null && LAST_MESSAGE.putIfAbsent(new MessageKey(player.getUUID(), village.id), now) == null) {
			player.sendSystemMessage(Component.translatable("civilizations.siege.hit_in_peace", village.name, reputation));
		}
	}

	private static Optional<ServerPlayer> player(Entity shooter) {
		return switch (shooter) {
			case ServerPlayer player -> Optional.of(player);
			case CraftBody body -> body.driver();
			case null, default -> Optional.empty();
		};
	}
}
