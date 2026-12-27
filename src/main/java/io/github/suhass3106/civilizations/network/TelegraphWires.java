package io.github.suhass3106.civilizations.network;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.military.news.WireSpan;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record TelegraphWires(List<WireSpan> spans) implements CustomPacketPayload {
	public static final TelegraphWires NONE = new TelegraphWires(List.of());
	public static final Type<TelegraphWires> TYPE =
		new Type<>(Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "telegraph_wires"));
	private static final StreamCodec<RegistryFriendlyByteBuf, WireSpan> SPAN = StreamCodec.composite(
		BlockPos.STREAM_CODEC, WireSpan::from,
		BlockPos.STREAM_CODEC, WireSpan::to,
		ByteBufCodecs.BOOL, WireSpan::armsAlongX,
		WireSpan::new);
	public static final StreamCodec<RegistryFriendlyByteBuf, TelegraphWires> CODEC = StreamCodec.of(
		(buf, wires) -> RealmPartCodec.writeList(buf, wires.spans(), (b, span) -> SPAN.encode(buf, span)),
		buf -> new TelegraphWires(RealmPartCodec.readList(buf, b -> SPAN.decode(buf))));

	@Override
	public Type<TelegraphWires> type() {
		return TYPE;
	}
}
