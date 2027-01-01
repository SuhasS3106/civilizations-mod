package io.github.suhass3106.civilizations.block;

import com.mojang.serialization.Codec;
import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.village.FlagPlanting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;

public final class FlagItem extends Item {
	public static final DataComponentType<Integer> FLAG_KINGDOM = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "flag_kingdom"),
		DataComponentType.<Integer>builder()
			.persistent(Codec.INT)
			.networkSynchronized(ByteBufCodecs.VAR_INT)
			.build());

	private final VillageKind kind;

	public FlagItem(Properties properties, VillageKind kind) {
		super(properties);
		this.kind = kind;
	}

	public VillageKind kind() {
		return kind;
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		return context.getPlayer() instanceof ServerPlayer player
			? FlagPlanting.use(player, new BlockPlaceContext(context), kind) : InteractionResult.SUCCESS;
	}

	public static ItemStack stack(Item flag, Integer kingdomId) {
		ItemStack stack = new ItemStack(flag);
		if (kingdomId != null) {
			stack.set(FLAG_KINGDOM, kingdomId);
		}
		return stack;
	}
}
