package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.citizen.SpawnSpots;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.WorkApplication;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.sim.construction.WorkKind;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;

public final class BlockApplier {
	private static final int SET_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_NEIGHBORS;

	private BlockApplier() {
	}

	public static void apply(ServerLevel level, Optional<Village> village, WorkItem item, boolean near) {
		BlockPos pos = Positions.toBlockPos(item.pos());
		BlockState before = level.getBlockState(pos);
		boolean trackedScaffolding = village.map(v -> v.scaffolding.contains(item.pos())).orElse(false)
			&& before.is(Blocks.SCAFFOLDING);
		WorkApplication.Action action = WorkApplication.decide(item, BlockStrings.of(before), trackedScaffolding);
		Optional<BlockState> target = BlockStrings.parse(item.targetBlock());
		if (action.kind() == WorkApplication.Kind.SKIP || target.isEmpty()) {
			if (!before.is(Blocks.SCAFFOLDING)) {
				village.ifPresent(v -> v.scaffolding.remove(item.pos()));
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
		level.setBlock(pos, shaped(level, pos, target.get()), SET_FLAGS);
		completeUpperHalf(level, pos, target.get());
		village.ifPresent(v -> v.scaffolding.remove(item.pos()));
		if (action.kind() == WorkApplication.Kind.SET_AND_CREDIT) {
			village.ifPresent(v -> credit(v, action.credit()));
		}
		if (near) {
			boolean placing = item.kind() == WorkKind.PLACE || !target.get().isAir();
			NearPacer.show(level, pos, placing ? target.get() : before, placing);
		}
	}

	private static void completeUpperHalf(ServerLevel level, BlockPos pos, BlockState placed) {
		boolean lowerHalf = placed.getValueOrElse(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER)
			== DoubleBlockHalf.LOWER;
		if (lowerHalf && level.getBlockState(pos.above()).isAir()) {
			level.setBlock(pos.above(), placed.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER),
				SET_FLAGS);
		}
	}

	private static BlockState shaped(ServerLevel level, BlockPos pos, BlockState target) {
		BlockState shaped = Block.updateFromNeighbourShapes(target, level, pos);
		boolean partnerNotPlacedYet = shaped.isAir() && !target.isAir();
		return partnerNotPlacedYet ? target : shaped;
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
				village.stockpile.add(Goods.fromItem(BuiltInRegistries.ITEM.getKey(item).toString()), 1);
			}
		});
	}
}
