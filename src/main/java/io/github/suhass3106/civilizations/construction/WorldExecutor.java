package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.citizen.SpawnSpots;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.WorkApplication;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.sim.construction.WorkKind;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public final class WorldExecutor {
	private static final int SET_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_NEIGHBORS;

	private WorldExecutor() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(WorldExecutor::tick);
	}

	public static void tick(MinecraftServer server) {
		CivServer civ = CivServer.get(server);
		ServerLevel level = server.overworld();
		int sharedBudget = civ.executionSettings().catchUpPerTick();
		List<Village> villages = civ.state().villages.stream()
			.filter(v -> v.status == Village.Status.RULED && (!v.backlog.isEmpty() || !v.scaffolding.isEmpty()))
			.sorted(Comparator.comparingInt(v -> v.id))
			.toList();
		for (Village village : villages) {
			if (village.backlog.isEmpty()) {
				sharedBudget = teardownRemote(level, civ, village, sharedBudget);
				continue;
			}
			WorkItem next = village.backlog.get(0);
			if (!isLoaded(level, next.pos())) {
				continue;
			}
			boolean near = nearPlayer(level, next.pos(), civ.visibleRadius());
			boolean dispatched = near && BuilderDispatch.hasBuilderBodies(civ, village);
			int items;
			if (dispatched) {
				items = BuilderDispatch.itemsToApply(level, civ, village, level.getGameTime(),
					civ.executionSettings());
			} else {
				BuilderDispatch.reset(civ, village);
				long builders = village.citizens.stream()
					.filter(c -> c.livingAdult() && c.job == Job.BUILDER && !c.striking)
					.count();
				items = NearPacer.items(village.backlog.size(), near, (int) builders, level.getGameTime(),
					civ.executionSettings());
			}
			if (!near) {
				items = Math.min(items, sharedBudget);
			}
			int applied = applyFront(level, village, items, near);
			if (dispatched) {
				BuilderDispatch.applied(civ, village, applied);
			}
			if (!near) {
				sharedBudget -= applied;
			}
			if (applied > 0) {
				civ.markDirty();
			}
		}
	}

	private static int applyFront(ServerLevel level, Village village, int count, boolean near) {
		int applied = 0;
		while (applied < count && applied < village.backlog.size()) {
			WorkItem item = village.backlog.get(applied);
			if (!isLoaded(level, item.pos())) {
				break;
			}
			apply(level, village, item, near);
			applied++;
		}
		village.backlog.subList(0, applied).clear();
		return applied;
	}

	private static int teardownRemote(ServerLevel level, CivServer civ, Village village, int sharedBudget) {
		if (village.scaffolding.isEmpty() || sharedBudget <= 0) {
			return sharedBudget;
		}
		Pos sample = village.scaffolding.iterator().next();
		if (!isLoaded(level, sample)) {
			return sharedBudget;
		}
		boolean near = nearPlayer(level, sample, civ.visibleRadius());
		if (near && BuilderDispatch.hasBuilderBodies(civ, village)) {
			return sharedBudget;
		}
		BuilderDispatch.reset(civ, village);
		int removed = 0;
		for (Pos pos : ScaffoldingSupport.sortedForTeardown(level, village.scaffolding)) {
			if (removed >= sharedBudget) {
				break;
			}
			if (ScaffoldingSupport.removeScaffolding(level, village, pos, false)) {
				removed++;
			}
		}
		if (removed > 0) {
			civ.markDirty();
		}
		return sharedBudget - removed;
	}

	private static boolean isLoaded(ServerLevel level, Pos pos) {
		return level.getChunkSource().getChunkNow(pos.x() >> 4, pos.z() >> 4) != null;
	}

	private static boolean nearPlayer(ServerLevel level, Pos pos, int radius) {
		for (ServerPlayer player : level.players()) {
			double dx = player.getX() - pos.x();
			double dz = player.getZ() - pos.z();
			if (dx * dx + dz * dz <= (double) radius * radius) {
				return true;
			}
		}
		return false;
	}

	private static void apply(ServerLevel level, Village village, WorkItem item, boolean near) {
		BlockPos pos = Positions.toBlockPos(item.pos());
		BlockState before = level.getBlockState(pos);
		boolean trackedScaffolding = village.scaffolding.contains(item.pos()) && before.is(Blocks.SCAFFOLDING);
		WorkApplication.Action action = WorkApplication.decide(item, BlockStrings.of(before), trackedScaffolding);
		Optional<BlockState> target = BlockStrings.parse(item.targetBlock());
		if (action.kind() == WorkApplication.Kind.SKIP || target.isEmpty()) {
			if (!before.is(Blocks.SCAFFOLDING)) {
				village.scaffolding.remove(item.pos());
			}
			return;
		}
		BlockEntity entity = level.getBlockEntity(pos);
		if (entity instanceof Container container) {
			Containers.dropContents(level, pos, container);
		}
		if (!target.get().getCollisionShape(level, pos).isEmpty()) {
			moveCitizensOut(level, pos);
		}
		BlockState placed = Block.updateFromNeighbourShapes(target.get(), level, pos);
		level.setBlock(pos, placed, SET_FLAGS);
		village.scaffolding.remove(item.pos());
		if (action.kind() == WorkApplication.Kind.SET_AND_CREDIT) {
			credit(village, action.credit());
		}
		if (near) {
			boolean placing = item.kind() == WorkKind.PLACE || !target.get().isAir();
			NearPacer.show(level, pos, placing ? target.get() : before, placing);
		}
	}

	private static void moveCitizensOut(ServerLevel level, BlockPos pos) {
		for (CitizenEntity body : level.getEntitiesOfClass(CitizenEntity.class, new AABB(pos))) {
			BlockPos spot = SpawnSpots.besideAtFeet(level, body.blockPosition(), body.getType(), pos)
				.orElseGet(() -> fallbackSpot(level, pos, body));
			body.teleportTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
		}
	}

	private static BlockPos fallbackSpot(ServerLevel level, BlockPos pos, CitizenEntity body) {
		BlockPos top = SpawnSpots.near(level, pos, body.getType(), pos);
		if (top.getX() == pos.getX() && top.getZ() == pos.getZ()) {
			return pos.above();
		}
		return top;
	}

	private static void credit(Village village, String blockId) {
		BlockStrings.parse(blockId).ifPresent(state -> {
			Item item = state.getBlock().asItem();
			if (item != Items.AIR) {
				village.stockpile.add(BuiltInRegistries.ITEM.getKey(item).toString(), 1);
			}
		});
	}
}
