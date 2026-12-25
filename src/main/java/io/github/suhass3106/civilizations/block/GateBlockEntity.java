package io.github.suhass3106.civilizations.block;

import io.github.suhass3106.civilizations.CivilizationsMod;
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
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class GateBlockEntity extends BlockEntity {
	public static final BlockEntityType<GateBlockEntity> TYPE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
		Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "gate"),
		new BlockEntityType<>(GateBlockEntity::new, Set.of(CivBlocks.GATE)));
	private static final int LONG_AGO = 100;

	public final AnimationState opening = new AnimationState();
	public final AnimationState closing = new AnimationState();
	private int width = 1;
	private int height = 1;
	private int age;
	private Boolean shownOpen;

	public GateBlockEntity(BlockPos pos, BlockState state) {
		super(TYPE, pos, state);
	}

	public static void register() {
	}

	public int width() {
		return width;
	}

	public int height() {
		return height;
	}

	public int age() {
		return age;
	}

	public void resize(int newWidth, int newHeight) {
		if (width == newWidth && height == newHeight) {
			return;
		}
		width = newWidth;
		height = newHeight;
		setChanged();
		if (level != null) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	void animate(BlockState state) {
		age++;
		boolean open = state.getValue(GateBlock.OPEN);
		if (shownOpen != null && shownOpen == open) {
			return;
		}
		int start = shownOpen == null ? age - LONG_AGO : age;
		shownOpen = open;
		(open ? opening : closing).start(start);
		(open ? closing : opening).stop();
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		width = input.getIntOr("width", 1);
		height = input.getIntOr("height", 1);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt("width", width);
		output.putInt("height", height);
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
