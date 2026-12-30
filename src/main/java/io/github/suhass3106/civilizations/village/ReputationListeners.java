package io.github.suhass3106.civilizations.village;

import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.military.body.SoldierBody;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.Members;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Roles;
import io.github.suhass3106.civilizations.sim.military.Sides;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.reputation.Reputation;
import io.github.suhass3106.civilizations.sim.reputation.ReputationEvent;
import io.github.suhass3106.civilizations.sim.reputation.Standing;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import io.github.suhass3106.civilizations.world.TerritoryService;
import java.util.Optional;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

public final class ReputationListeners {
	private static final double RULER_HURT_APPROVAL = -15;
	private static final double RULER_KILL_APPROVAL = -40;

	private ReputationListeners() {
	}

	public static void register() {
		ServerLivingEntityEvents.AFTER_DEATH.register(ReputationListeners::afterDeath);
		ServerLivingEntityEvents.AFTER_DAMAGE.register(ReputationListeners::afterDamage);
		ContainerWatcher.register();
	}

	public static void record(ServerLevel level, ServerPlayer player, BlockPos where, ReputationEvent event) {
		record(level, player, where, event, Optional.empty());
	}

	public static void record(ServerLevel level, ServerPlayer player, BlockPos where, ReputationEvent event,
			Optional<Village> knownVillage) {
		record(level, player, where, event, knownVillage, 1);
	}

	public static void record(ServerLevel level, ServerPlayer player, BlockPos where, ReputationEvent event,
			Optional<Village> knownVillage, int times) {
		if (level.dimension() != Level.OVERWORLD) {
			return;
		}
		CivServer civ = CivServer.get(level.getServer());
		CivWorldState state = civ.state();
		Optional<Village> village = knownVillage.or(() -> Villages.containing(state, Positions.toPos(where)));
		Optional<Kingdom> kingdom = village.flatMap(v -> Kingdoms.of(state, v.id))
			.or(() -> TerritoryService.holderAt(level, where)
				.flatMap(h -> h.kingdomId() == null ? Optional.empty() : Kingdoms.byId(state, h.kingdomId())));
		if (kingdom.isEmpty()) {
			return;
		}
		Kingdom target = kingdom.get();
		PlayerRef ref = new PlayerRef(player.getUUID());
		if (Members.isMember(state, target.id, ref)) {
			if (village.isPresent()) {
				if (event == ReputationEvent.HURT_VILLAGER) {
					village.get().approval.addEvent("ruler_violence", RULER_HURT_APPROVAL, civ.config());
					civ.markDirty();
				} else if (event == ReputationEvent.KILL_VILLAGER) {
					village.get().approval.addEvent("ruler_violence", RULER_KILL_APPROVAL, civ.config());
					civ.markDirty();
				}
			}
			return;
		}
		if (event == ReputationEvent.TAKE_FROM_CONTAINER && isEnemy(state, ref, target)) {
			return;
		}
		Standing before = Standing.of(target.reputation.getOrDefault(ref, 0), civ.kingdomSettings());
		long day = state.lastTick / Simulation.DAY_TICKS;
		Reputation.apply(target, ref, civ.reputationAmounts().amount(event) * times, day);
		Standing after = Standing.of(target.reputation.getOrDefault(ref, 0), civ.kingdomSettings());
		notifyStanding(player, target, before, after);
		civ.markDirty();
	}

	private static boolean isEnemy(CivWorldState state, PlayerRef player, Kingdom owner) {
		return Roles.kingdomOf(state, player).filter(own -> Wars.atWar(state, own.id, owner.id)).isPresent();
	}

	public static void notifyStanding(ServerPlayer player, Kingdom kingdom, Standing before, Standing after) {
		if (before == after || player.connection == null) {
			return;
		}
		if (after == Standing.HOSTILE) {
			player.sendSystemMessage(Component.translatable("civilizations.standing.hostile", kingdom.name));
		} else if (after == Standing.WARNED) {
			player.sendSystemMessage(Component.translatable("civilizations.standing.warned", kingdom.name));
		} else if (before == Standing.WARNED || before == Standing.HOSTILE) {
			player.sendSystemMessage(Component.translatable("civilizations.standing.peace", kingdom.name));
		}
	}

	public static void onTrade(AbstractVillager trader) {
		if (trader instanceof Villager
			&& trader.getTradingPlayer() instanceof ServerPlayer player
			&& trader.level() instanceof ServerLevel level) {
			Optional<Village> village = trader instanceof CitizenEntity citizen ? citizen.village() : Optional.empty();
			record(level, player, trader.blockPosition(), ReputationEvent.TRADE, village);
		}
	}

	public static void onGolemRepaired(ServerPlayer player, IronGolem golem) {
		if (golem.level() instanceof ServerLevel level) {
			record(level, player, golem.blockPosition(), ReputationEvent.GOLEM_REPAIR);
		}
	}

	private static void afterDeath(LivingEntity victim, DamageSource source) {
		if (victim.level() instanceof ServerLevel level) {
			attacker(source).filter(player -> costsReputation(level, player, victim))
				.ifPresent(player -> killEvent(level, victim).ifPresent(event -> {
				record(level, player, victim.blockPosition(), event, homeOf(level, victim));
			}));
		}
	}

	private static Optional<Village> homeOf(ServerLevel level, LivingEntity victim) {
		if (victim instanceof SoldierBody soldier) {
			return soldier.soldierId()
				.flatMap(id -> Villages.byId(CivServer.get(level.getServer()).state(), id.villageId()));
		}
		return victim instanceof CitizenEntity citizen ? citizen.village() : Optional.empty();
	}

	private static boolean costsReputation(ServerLevel level, ServerPlayer player, LivingEntity victim) {
		CivWorldState state = CivServer.get(level.getServer()).state();
		Optional<Citizen> citizen = victim instanceof CitizenEntity body ? body.record()
			: victim instanceof SoldierBody soldier ? soldier.soldierId().flatMap(id -> Armies.citizen(state, id))
			: Optional.empty();
		Optional<Kingdom> kingdom = homeOf(level, victim).flatMap(v -> Kingdoms.of(state, v.id));
		return citizen.isEmpty() || kingdom.isEmpty() || Sides.hurtingCostsReputation(state,
			new PlayerRef(player.getUUID()), kingdom.get().id, citizen.get());
	}

	private static boolean isPerson(LivingEntity victim) {
		return victim instanceof Villager
			|| victim instanceof SoldierBody soldier && soldier.soldierId().isPresent();
	}

	private static Optional<ReputationEvent> killEvent(ServerLevel level, LivingEntity victim) {
		if (isPerson(victim)) {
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
			&& isPerson(victim)
			&& victim.level() instanceof ServerLevel level) {
			attacker(source).filter(player -> costsReputation(level, player, victim)).ifPresent(player ->
				record(level, player, victim.blockPosition(), ReputationEvent.HURT_VILLAGER, homeOf(level, victim)));
		}
	}

	private static Optional<ServerPlayer> attacker(DamageSource source) {
		return playerOf(source.getEntity()).or(() -> playerOf(source.getDirectEntity()));
	}

	private static Optional<ServerPlayer> playerOf(Entity entity) {
		if (entity instanceof ServerPlayer player) {
			return Optional.of(player);
		}
		if (entity instanceof OwnableEntity ownable && ownable.getRootOwner() instanceof ServerPlayer player) {
			return Optional.of(player);
		}
		if (entity instanceof TraceableEntity traceable && traceable.getOwner() instanceof ServerPlayer player) {
			return Optional.of(player);
		}
		return Optional.empty();
	}
}
