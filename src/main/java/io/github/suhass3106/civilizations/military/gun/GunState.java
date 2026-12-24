package io.github.suhass3106.civilizations.military.gun;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.suhass3106.civilizations.CivilizationsMod;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public record GunState(int loaded, long reloadEnds) {
	private static final long NO_RELOAD = 0;
	public static final GunState EMPTY = new GunState(0, NO_RELOAD);

	private static final Codec<GunState> CODEC = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.optionalFieldOf("loaded", 0).forGetter(GunState::loaded),
		Codec.LONG.optionalFieldOf("reload_ends", NO_RELOAD).forGetter(GunState::reloadEnds)
	).apply(i, GunState::new));

	private static final StreamCodec<RegistryFriendlyByteBuf, GunState> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT, GunState::loaded,
		ByteBufCodecs.VAR_LONG, GunState::reloadEnds,
		GunState::new);

	public static final DataComponentType<GunState> TYPE = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
		Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "gun"),
		DataComponentType.<GunState>builder().persistent(CODEC).networkSynchronized(STREAM_CODEC).build());

	public static GunState of(ItemStack stack) {
		return stack.getOrDefault(TYPE, EMPTY);
	}

	public void writeTo(ItemStack stack) {
		stack.set(TYPE, this);
	}

	public GunState withLoaded(int shots) {
		return new GunState(shots, NO_RELOAD);
	}

	public GunState reloadingUntil(long tick) {
		return new GunState(loaded, tick);
	}

	public GunState withoutReload() {
		return withLoaded(loaded);
	}
}
