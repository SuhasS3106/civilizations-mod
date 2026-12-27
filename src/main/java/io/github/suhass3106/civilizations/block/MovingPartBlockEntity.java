package io.github.suhass3106.civilizations.block;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.show.Activity;
import io.github.suhass3106.civilizations.sim.show.BuildingShow;
import io.github.suhass3106.civilizations.sim.show.PartClock;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class MovingPartBlockEntity extends BlockEntity {
	public static final BlockEntityType<MovingPartBlockEntity> TYPE = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "moving_part"),
		new BlockEntityType<>(MovingPartBlockEntity::new, Set.of(CivBlocks.MOVING_PART)));

	private final PartClock clock = new PartClock();
	private BuildingShow show = BuildingShow.IDLE;

	public MovingPartBlockEntity(BlockPos pos, BlockState state) {
		super(TYPE, pos, state);
	}

	public static void register() {
	}

	public MovingPart part() {
		return getBlockState().getValue(MovingPartBlock.PART);
	}

	public BuildingShow buildingShow() {
		return show;
	}

	public PartClock clock() {
		return clock;
	}

	public void show(BuildingShow newShow) {
		if (show.equals(newShow)) {
			return;
		}
		show = newShow;
		setChanged();
		if (level != null) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	void animate(long gameTime) {
		clock.tick(part().move(), show, gameTime);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		Activity[] all = Activity.values();
		show = new BuildingShow(all[Math.clamp(input.getIntOr("activity", 0), 0, all.length - 1)],
			input.getIntOr("pace", 0), input.getIntOr("pose", 0));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt("activity", show.activity().ordinal());
		output.putInt("pace", show.pace());
		output.putInt("pose", show.pose());
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		return saveCustomOnly(registries);
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}
}
