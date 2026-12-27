package io.github.suhass3106.civilizations.military.siege;

import io.github.suhass3106.civilizations.block.CivBlocks;
import io.github.suhass3106.civilizations.block.GateBlock;
import io.github.suhass3106.civilizations.block.GateBlockEntity;
import io.github.suhass3106.civilizations.economy.CivItems;
import io.github.suhass3106.civilizations.military.Attackers;
import io.github.suhass3106.civilizations.show.StructureSound;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.Right;
import io.github.suhass3106.civilizations.sim.kingdom.Rights;
import io.github.suhass3106.civilizations.sim.military.Roles;
import io.github.suhass3106.civilizations.sim.military.Alarm;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.siege.Gate;
import io.github.suhass3106.civilizations.sim.military.siege.GateOpening;
import io.github.suhass3106.civilizations.sim.military.siege.Gates;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public final class GateKeeper {
	public static final String NOT_YOUR_TOWN = "civilizations.gate.not_your_town";
	public static final String NOT_YOUR_GATE = "civilizations.gate.not_yours";
	public static final String BROKEN = "civilizations.gate.broken";
	public static final double DAMAGE_OF_A_DIGGER = 10;
	private static final int INTERVAL = 5;
	private static final int HELD_TICKS = 100;
	private static final int OUTSIDE_THE_TOWN = 24;
	private static final double FRIEND_NEAR = 4;
	private static final double ENEMY_NEAR = 16;
	private static final int SET_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
	private static final Map<Integer, Long> HELD_UNTIL = new HashMap<>();

	private GateKeeper() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % INTERVAL == 0) {
				tick(server);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> HELD_UNTIL.clear());
		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, entity) ->
			!(state.getBlock() instanceof GateBlock) || !(player instanceof ServerPlayer digger) || mayBreak(digger, pos));
	}

	public static void tick(MinecraftServer server) {
		CivServer civ = CivServer.get(server);
		List.copyOf(civ.state().military.records.siegeDamage.gates.values())
			.forEach(gate -> keep(server.overworld(), civ, gate));
	}

	public static boolean place(ServerPlayer player, BlockPos start) {
		CivServer civ = CivServer.get(player.level().getServer());
		Optional<Village> town = player.level().dimension() == Level.OVERWORLD
			? ownTown(civ.state(), player, start) : Optional.empty();
		if (town.isEmpty()) {
			return refuse(player, NOT_YOUR_TOWN);
		}
		int kingdomId = Kingdoms.of(civ.state(), town.get().id).orElseThrow().id;
		if (!Rights.has(civ.state(), kingdomId, new PlayerRef(player.getUUID()), Right.BUILD)) {
			player.sendOverlayMessage(Component.translatable("civilizations.message.no_right",
				Component.translatable("civilizations.right.build")));
			return false;
		}
		boolean alongX = player.getDirection().getAxis() == Direction.Axis.Z;
		ServerLevel level = player.level();
		return switch (GateOpening.find(pos -> isFree(level, pos), Positions.toPos(start), alongX)) {
			case GateOpening.Refused refused -> refuse(player, refused.reasonKey());
			case GateOpening.Found found -> {
				Gates.place(civ.state(), town.get().id, found.corner(), alongX, found.width(), found.height())
					.ifPresent(gate -> show(level, gate));
				civ.markDirty();
				yield true;
			}
		};
	}

	public static boolean use(ServerPlayer player, BlockPos pos) {
		CivServer civ = CivServer.get(player.level().getServer());
		Optional<Gate> gate = Gates.at(civ.state(), Positions.toPos(pos));
		if (gate.isEmpty() || !isFriend(civ.state(), gate.get(), player)) {
			return refuse(player, NOT_YOUR_GATE);
		}
		if (gate.get().broken()) {
			return refuse(player, BROKEN);
		}
		HELD_UNTIL.put(gate.get().id(), player.level().getGameTime() + HELD_TICKS);
		keep(player.level(), civ, gate.get());
		return true;
	}

	private static boolean refuse(ServerPlayer player, String reasonKey) {
		player.sendOverlayMessage(Component.translatable(reasonKey));
		return false;
	}

	private static Optional<Village> ownTown(CivWorldState state, ServerPlayer player, BlockPos place) {
		Optional<Kingdom> kingdom = Roles.kingdomOf(state, new PlayerRef(player.getUUID()));
		Pos at = Positions.toPos(place);
		return kingdom.stream().flatMap(own -> own.villageIds.stream()).flatMap(id -> Villages.byId(state, id).stream())
			.filter(village -> village.centre.horizontalDistance(at) <= village.buildRadius + OUTSIDE_THE_TOWN)
			.min(Comparator.comparingDouble(village -> village.centre.horizontalDistance(at)));
	}

	private static boolean isFree(ServerLevel level, Pos pos) {
		return level.getBlockState(Positions.toBlockPos(pos)).canBeReplaced();
	}

	private static boolean mayBreak(ServerPlayer digger, BlockPos pos) {
		CivServer civ = CivServer.get(digger.level().getServer());
		CivWorldState state = civ.state();
		Optional<Gate> gate = digger.level().dimension() == Level.OVERWORLD
			? Gates.at(state, Positions.toPos(pos)) : Optional.empty();
		if (gate.isEmpty()) {
			return true;
		}
		int owner = Kingdoms.of(state, gate.get().villageId()).map(kingdom -> kingdom.id).orElse(-1);
		OptionalInt own = Attackers.kingdom(state, digger);
		if (digger.hasInfiniteMaterials() || own.isPresent() && own.getAsInt() == owner) {
			takeAway(digger, civ, gate.get(), pos);
		} else if (own.isPresent() && Wars.atWar(state, own.getAsInt(), owner)) {
			Gates.damage(state, gate.get().id(), DAMAGE_OF_A_DIGGER);
			civ.markDirty();
		} else {
			refuse(digger, NOT_YOUR_GATE);
		}
		return false;
	}

	private static void takeAway(ServerPlayer digger, CivServer civ, Gate gate, BlockPos pos) {
		Gates.remove(civ.state(), gate.id());
		HELD_UNTIL.remove(gate.id());
		clear(digger.level(), gate);
		if (!digger.hasInfiniteMaterials()) {
			Block.popResource(digger.level(), pos, new ItemStack(CivItems.GATE));
		}
		civ.markDirty();
	}

	private static void keep(ServerLevel level, CivServer civ, Gate gate) {
		Pos far = gate.blocks().getLast();
		if (!level.isLoaded(Positions.toBlockPos(gate.corner())) || !level.isLoaded(Positions.toBlockPos(far))) {
			return;
		}
		if (gate.broken()) {
			clear(level, gate);
			return;
		}
		boolean wantsOpen = wantsOpen(level, civ.state(), gate);
		boolean open = wantsOpen || gate.open() && isSomebodyIn(level, gate);
		if (open != gate.open()) {
			Gates.set(civ.state(), gate.id(), open);
			civ.markDirty();
			SoundEvent sound = (open ? StructureSound.GATE_OPEN : StructureSound.GATE_CLOSE).event();
			level.playSound(null, gate.middle().x(), gate.middle().y(), gate.middle().z(), sound, SoundSource.BLOCKS, 1.5F, 1);
		}
		Gates.at(civ.state(), gate.corner()).ifPresent(now -> show(level, now));
	}

	private static boolean wantsOpen(ServerLevel level, CivWorldState state, Gate gate) {
		if (HELD_UNTIL.getOrDefault(gate.id(), Long.MIN_VALUE) > level.getGameTime() || isPowered(level, gate)) {
			return true;
		}
		return !Alarm.active(state, gate.villageId())
			&& !level.getEntities((Entity) null, box(gate).inflate(FRIEND_NEAR), one -> isFriend(state, gate, one)).isEmpty()
			&& level.getEntities((Entity) null, box(gate).inflate(ENEMY_NEAR), one -> isEnemy(state, gate, one)).isEmpty();
	}

	private static boolean isPowered(ServerLevel level, Gate gate) {
		return gate.blocks().stream().anyMatch(pos -> level.hasNeighborSignal(Positions.toBlockPos(pos)));
	}

	private static boolean isFriend(CivWorldState state, Gate gate, Entity one) {
		OptionalInt kingdom = Attackers.kingdom(state, one);
		return kingdom.isPresent() && Gates.isFriend(state, gate, kingdom.getAsInt());
	}

	private static boolean isEnemy(CivWorldState state, Gate gate, Entity one) {
		OptionalInt kingdom = Attackers.kingdom(state, one);
		return kingdom.isPresent() && Kingdoms.of(state, gate.villageId())
			.filter(owner -> Wars.atWar(state, owner.id, kingdom.getAsInt())).isPresent();
	}

	private static boolean isSomebodyIn(ServerLevel level, Gate gate) {
		return !level.getEntities((Entity) null, box(gate), one -> !one.isSpectator()).isEmpty();
	}

	private static AABB box(Gate gate) {
		Pos far = gate.blocks().getLast();
		return new AABB(gate.corner().x(), gate.corner().y(), gate.corner().z(), far.x() + 1, far.y() + 1, far.z() + 1);
	}

	private static void show(ServerLevel level, Gate gate) {
		for (Pos pos : gate.blocks()) {
			BlockPos place = Positions.toBlockPos(pos);
			BlockState now = level.getBlockState(place);
			BlockState wanted = state(gate, pos);
			if (now != wanted && (now.getBlock() instanceof GateBlock || now.canBeReplaced())) {
				level.setBlock(place, wanted, SET_FLAGS);
			}
		}
		if (level.getBlockEntity(Positions.toBlockPos(gate.corner())) instanceof GateBlockEntity entity) {
			entity.resize(gate.width(), gate.height());
		}
	}

	private static BlockState state(Gate gate, Pos pos) {
		return CivBlocks.GATE.defaultBlockState()
			.setValue(GateBlock.AXIS, gate.alongX() ? Direction.Axis.X : Direction.Axis.Z)
			.setValue(GateBlock.OPEN, gate.open())
			.setValue(GateBlock.CORNER, pos.equals(gate.corner()))
			.setValue(GateBlock.LOW, pos.y() == gate.corner().y());
	}

	private static void clear(ServerLevel level, Gate gate) {
		for (Pos pos : gate.blocks()) {
			BlockPos place = Positions.toBlockPos(pos);
			if (level.getBlockState(place).getBlock() instanceof GateBlock) {
				level.setBlock(place, Blocks.AIR.defaultBlockState(), SET_FLAGS);
			}
		}
	}
}
