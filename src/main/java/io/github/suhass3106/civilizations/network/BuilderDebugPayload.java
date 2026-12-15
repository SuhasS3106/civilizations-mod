package io.github.suhass3106.civilizations.network;

import io.github.suhass3106.civilizations.CivilizationsMod;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record BuilderDebugPayload(boolean enabled, List<Marker> builders, List<BlockPos> scaffolding)
		implements CustomPacketPayload {
	public static final Type<BuilderDebugPayload> TYPE =
		new Type<>(Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "builder_debug"));

	public record Marker(int entityId, int colour, Optional<BlockPos> target) {
		static final StreamCodec<RegistryFriendlyByteBuf, Marker> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, Marker::entityId,
			ByteBufCodecs.INT, Marker::colour,
			ByteBufCodecs.optional(BlockPos.STREAM_CODEC), Marker::target,
			Marker::new);
	}

	public static final StreamCodec<RegistryFriendlyByteBuf, BuilderDebugPayload> CODEC = StreamCodec.composite(
		ByteBufCodecs.BOOL, BuilderDebugPayload::enabled,
		Marker.CODEC.apply(ByteBufCodecs.list()), BuilderDebugPayload::builders,
		BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list()), BuilderDebugPayload::scaffolding,
		BuilderDebugPayload::new);

	public static BuilderDebugPayload off() {
		return new BuilderDebugPayload(false, List.of(), List.of());
	}

	@Override
	public Type<BuilderDebugPayload> type() {
		return TYPE;
	}
}
