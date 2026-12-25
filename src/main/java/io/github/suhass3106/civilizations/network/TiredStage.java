package io.github.suhass3106.civilizations.network;

import io.github.suhass3106.civilizations.CivilizationsMod;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record TiredStage(int stage) implements CustomPacketPayload {
	public static final Type<TiredStage> TYPE =
		new Type<>(Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "tired_stage"));
	public static final StreamCodec<RegistryFriendlyByteBuf, TiredStage> CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT, TiredStage::stage,
		TiredStage::new);

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
	}

	@Override
	public Type<TiredStage> type() {
		return TYPE;
	}
}
