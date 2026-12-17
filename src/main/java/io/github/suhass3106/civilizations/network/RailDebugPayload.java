package io.github.suhass3106.civilizations.network;

import io.github.suhass3106.civilizations.CivilizationsMod;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record RailDebugPayload(boolean enabled, List<Label> labels) implements CustomPacketPayload {
	public static final Type<RailDebugPayload> TYPE =
		new Type<>(Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "rail_debug"));

	public record Label(double x, double y, double z, String text, int colour) {
		static final StreamCodec<RegistryFriendlyByteBuf, Label> CODEC = StreamCodec.composite(
			ByteBufCodecs.DOUBLE, Label::x,
			ByteBufCodecs.DOUBLE, Label::y,
			ByteBufCodecs.DOUBLE, Label::z,
			ByteBufCodecs.STRING_UTF8, Label::text,
			ByteBufCodecs.INT, Label::colour,
			Label::new);
	}

	public static final StreamCodec<RegistryFriendlyByteBuf, RailDebugPayload> CODEC = StreamCodec.composite(
		ByteBufCodecs.BOOL, RailDebugPayload::enabled,
		Label.CODEC.apply(ByteBufCodecs.list()), RailDebugPayload::labels,
		RailDebugPayload::new);

	public static RailDebugPayload off() {
		return new RailDebugPayload(false, List.of());
	}

	@Override
	public Type<RailDebugPayload> type() {
		return TYPE;
	}
}
