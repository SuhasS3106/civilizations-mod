package io.github.suhass3106.civilizations.village;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.reputation.Reputation;
import io.github.suhass3106.civilizations.sim.reputation.ReputationEvent;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.Optional;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

public final class ReputationListeners {
	private ReputationListeners() {
	}

	public static void register() {
		ServerLivingEntityEvents.AFTER_DEATH.register(ReputationListeners::afterDeath);
		ServerLivingEntityEvents.AFTER_DAMAGE.register(ReputationListeners::afterDamage);
		ContainerWatcher.register();
	}

	public static void record(ServerLevel level, ServerPlayer player, BlockPos where, ReputationEvent event) {
		if (level.dimension() != Level.OVERWORLD) {
			return;
		}
		CivServer civ = CivServer.get(level.getServer());
		CivWorldState state = civ.state();
		int radius = civ.discoveryRadius();
		villageAt(level, state, where, radius).ifPresent(found -> {
			long day = state.lastTick / Simulation.DAY_TICKS;
			Reputation.apply(found, new PlayerRef(player.getUUID()), civ.reputationAmounts().amount(event), day);
			civ.markDirty();
		});
	}

	public static void onTrade(AbstractVillager trader) {
		if (trader instanceof Villager
			&& trader.getTradingPlayer() instanceof ServerPlayer player
			&& trader.level() instanceof ServerLevel level) {
			record(level, player, trader.blockPosition(), ReputationEvent.TRADE);
		}
	}

	public static void onGolemRepaired(ServerPlayer player, IronGolem golem) {
		if (golem.level() instanceof ServerLevel level) {
			record(level, player, golem.blockPosition(), ReputationEvent.GOLEM_REPAIR);
		}
	}

	public static Optional<Village> villageAt(ServerLevel level, CivWorldState state, BlockPos where, int radius) {
		return Villages.containing(state, Positions.toPos(where), radius)
			.or(() -> discoverFromBell(level, state, where, radius));
	}

	private static Optional<Village> discoverFromBell(ServerLevel level, CivWorldState state, BlockPos where, int radius) {
		return level.getPoiManager()
			.findClosest(holder -> holder.is(PoiTypes.MEETING), where, radius, PoiManager.Occupancy.ANY)
			.map(bell -> Villages.discover(state, Positions.toPos(bell), level.getSeed() ^ bell.asLong(), radius));
	}

	private static void afterDeath(LivingEntity victim, DamageSource source) {
		if (source.getEntity() instanceof ServerPlayer player && victim.level() instanceof ServerLevel level) {
			killEvent(level, victim).ifPresent(event -> record(level, player, victim.blockPosition(), event));
		}
	}

	private static Optional<ReputationEvent> killEvent(ServerLevel level, LivingEntity victim) {
		if (victim instanceof Villager) {
			return Optional.of(ReputationEvent.KILL_VILLAGER);
		}
		if (victim instanceof IronGolem) {
			return Optional.of(ReputationEvent.KILL_GOLEM);
		}
		if (victim instanceof Enemy && isOnSurface(level, victim)) {
			return Optional.of(ReputationEvent.SURFACE_MOB_KILL);
		}
		return Optional.empty();
	}

	private static boolean isOnSurface(ServerLevel level, LivingEntity entity) {
		BlockPos pos = entity.blockPosition();
		int surfaceY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ());
		return ReputationRules.isSurface(pos.getY(), surfaceY);
	}

	private static void afterDamage(LivingEntity victim, DamageSource source, float baseDamage, float damage, boolean blocked) {
		if (victim.isAlive()
			&& victim instanceof Villager
			&& source.getEntity() instanceof ServerPlayer player
			&& victim.level() instanceof ServerLevel level) {
			record(level, player, victim.blockPosition(), ReputationEvent.HURT_VILLAGER);
		}
	}
}
