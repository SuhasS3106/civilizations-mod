package io.github.suhass3106.civilizations.network;

import io.github.suhass3106.civilizations.CivilizationsMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record BattleBenchPayload(int soldiers) implements CustomPacketPayload {
	public static final BattleBenchPayload STOP = new BattleBenchPayload(0);
	public static final Type<BattleBenchPayload> TYPE =
		new Type<>(Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "battle_bench"));
	public static final StreamCodec<RegistryFriendlyByteBuf, BattleBenchPayload> CODEC =
		StreamCodec.composite(ByteBufCodecs.VAR_INT, BattleBenchPayload::soldiers, BattleBenchPayload::new);

	@Override
	public Type<BattleBenchPayload> type() {
		return TYPE;
	}
}
