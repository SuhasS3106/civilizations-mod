package io.github.suhass3106.civilizations.village;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.config.CivConfig;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.reputation.Reputation;
import io.github.suhass3106.civilizations.sim.reputation.ReputationEvent;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

public final class ReputationListeners {
	private static final Map<UUID, OpenedContainer> OPENED = new ConcurrentHashMap<>();

	private record OpenedContainer(BlockPos pos, int itemCount) {
	}

	private ReputationListeners() {
	}

	public static void register() {
		ServerLivingEntityEvents.AFTER_DEATH.register(ReputationListeners::afterDeath);
		ServerLivingEntityEvents.AFTER_DAMAGE.register(ReputationListeners::afterDamage);
		UseEntityCallback.EVENT.register(ReputationListeners::useEntity);
		UseBlockCallback.EVENT.register(ReputationListeners::useBlock);
	}

	public static Pos toPos(BlockPos pos) {
		return new Pos(pos.getX(), pos.getY(), pos.getZ());
	}

	public static void record(ServerLevel level, ServerPlayer player, BlockPos where, ReputationEvent event) {
		if (level.dimension() != Level.OVERWORLD) {
			return;
		}
		CivServer civ = CivServer.get(level.getServer());
		CivWorldState state = civ.state();
		int radius = CivilizationsMod.CONFIG.discoveryRadius();
		Optional<Village> village = Villages.containing(state, toPos(where), radius);
		if (village.isEmpty()) {
			village = discoverFromBell(level, state, where, radius);
		}
		village.ifPresent(found -> {
			Reputation.apply(found, new PlayerRef(player.getUUID()), amount(event));
			civ.markDirty();
		});
	}

	public static void onTrade(Villager villager) {
		if (villager.getTradingPlayer() instanceof ServerPlayer player && villager.level() instanceof ServerLevel level) {
			record(level, player, villager.blockPosition(), ReputationEvent.TRADE);
		}
	}

	public static void onContainerClosed(ServerPlayer player) {
		OpenedContainer opened = OPENED.remove(player.getUUID());
		if (opened == null || player.containerMenu == player.inventoryMenu) {
			return;
		}
		ServerLevel level = player.level();
		int now = itemCount(level, opened.pos());
		if (now >= 0 && now < opened.itemCount()) {
			record(level, player, opened.pos(), ReputationEvent.TAKE_FROM_CONTAINER);
		}
	}

	private static Optional<Village> discoverFromBell(ServerLevel level, CivWorldState state, BlockPos where, int radius) {
		return level.getPoiManager()
			.findClosest(holder -> holder.is(PoiTypes.MEETING), where, radius, PoiManager.Occupancy.ANY)
			.map(bell -> Villages.discover(state, toPos(bell), level.getSeed() ^ bell.asLong()));
	}

	private static int amount(ReputationEvent event) {
		CivConfig.Reputation reputation = CivilizationsMod.CONFIG.reputation;
		return switch (event) {
			case TRADE -> reputation.trade();
			case GOLEM_REPAIR -> reputation.golemRepair();
			case SURFACE_MOB_KILL -> reputation.surfaceMobKill();
			case HURT_VILLAGER -> reputation.hurtVillager();
			case KILL_VILLAGER -> reputation.killVillager();
			case KILL_GOLEM -> reputation.killGolem();
			case TAKE_FROM_CONTAINER -> reputation.takeFromContainer();
		};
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

	private static InteractionResult useEntity(
		Player player,
		Level level,
		InteractionHand hand,
		Entity target,
		EntityHitResult hit
	) {
		if (player instanceof ServerPlayer serverPlayer
			&& level instanceof ServerLevel serverLevel
			&& target instanceof IronGolem golem
			&& golem.getHealth() < golem.getMaxHealth()
			&& player.getItemInHand(hand).is(Items.IRON_INGOT)) {
			record(serverLevel, serverPlayer, golem.blockPosition(), ReputationEvent.GOLEM_REPAIR);
		}
		return InteractionResult.PASS;
	}

	private static InteractionResult useBlock(
		Player player,
		Level level,
		InteractionHand hand,
		BlockHitResult hit
	) {
		if (player instanceof ServerPlayer serverPlayer && !level.isClientSide()) {
			int count = itemCount(level, hit.getBlockPos());
			if (count >= 0) {
				OPENED.put(serverPlayer.getUUID(), new OpenedContainer(hit.getBlockPos(), count));
			}
		}
		return InteractionResult.PASS;
	}

	private static int itemCount(Level level, BlockPos pos) {
		Container container = containerAt(level, pos);
		if (container == null) {
			return -1;
		}
		int total = 0;
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			total += container.getItem(slot).getCount();
		}
		return total;
	}

	private static Container containerAt(Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.getBlock() instanceof ChestBlock chest) {
			return ChestBlock.getContainer(chest, state, level, pos, true);
		}
		return level.getBlockEntity(pos) instanceof Container container ? container : null;
	}
}
