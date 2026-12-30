package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.reputation.ReputationEvent;
import io.github.suhass3106.civilizations.village.ReputationListeners;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.level.block.state.BlockState;

final class SmashedContainers {
	private static final int LARGEST_REACH = 64;

	private record Contents(BlockPos pos, Village owner, int stacks) {
	}

	private static final Map<UUID, Contents> BEFORE_THE_BREAK = new HashMap<>();

	private SmashedContainers() {
	}

	static void clear() {
		BEFORE_THE_BREAK.clear();
	}

	static void remember(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState state) {
		BEFORE_THE_BREAK.remove(player.getUUID());
		if (level != level.getServer().overworld() || !ContainerLoot.isStorage(BlockStrings.of(state))
				|| !(level.getBlockEntity(pos) instanceof Container container)) {
			return;
		}
		owner(CivServer.get(level.getServer()), Positions.toPos(pos)).ifPresent(village -> {
			int stacks = stacks(container);
			if (stacks > 0) {
				BEFORE_THE_BREAK.put(player.getUUID(), new Contents(pos.immutable(), village, stacks));
			}
		});
	}

	static boolean charge(ServerLevel level, ServerPlayer player, BlockPos pos) {
		Contents contents = BEFORE_THE_BREAK.remove(player.getUUID());
		if (contents == null || !contents.pos().equals(pos)) {
			return false;
		}
		ReputationListeners.record(level, player, pos, ReputationEvent.TAKE_FROM_CONTAINER,
			Optional.of(contents.owner()), contents.stacks());
		return true;
	}

	static int stacks(Container container) {
		SimpleContainer merged = new SimpleContainer(container.getContainerSize());
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			merged.addItem(container.getItem(slot).copy());
		}
		int stacks = 0;
		for (int slot = 0; slot < merged.getContainerSize(); slot++) {
			stacks += merged.getItem(slot).isEmpty() ? 0 : 1;
		}
		return stacks;
	}

	private static Optional<Village> owner(CivServer civ, Pos pos) {
		return civ.state().villages.stream()
			.filter(village -> village.buildings.stream().anyMatch(building -> holds(civ, building, pos)))
			.findFirst();
	}

	private static boolean holds(CivServer civ, Building building, Pos pos) {
		Pos origin = building.origin();
		return Math.abs(pos.x() - origin.x()) <= LARGEST_REACH && Math.abs(pos.z() - origin.z()) <= LARGEST_REACH
			&& BuildingModels.recorded(civ, building)
				.map(template -> template.blocks().get(pos.offset(-origin.x(), -origin.y(), -origin.z())))
				.filter(ContainerLoot::isStorage).isPresent();
	}
}
