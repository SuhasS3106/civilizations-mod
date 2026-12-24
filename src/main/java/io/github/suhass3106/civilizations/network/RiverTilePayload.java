package io.github.suhass3106.civilizations.network;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.river.RiverTile;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record RiverTilePayload(long key, RiverTile tile) implements CustomPacketPayload {
	public static final Type<RiverTilePayload> TYPE =
		new Type<>(Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "river_tile"));
	private static final int CELLS = RiverTile.CELLS * RiverTile.CELLS;
	private static final StreamCodec<RegistryFriendlyByteBuf, RiverTile> TILE_CODEC = StreamCodec.of(
		(buf, tile) -> {
			buf.writeVarInt(tile.seaLevel());
			buf.writeBytes(tile.angles());
		},
		buf -> {
			int seaLevel = buf.readVarInt();
			byte[] angles = new byte[CELLS];
			buf.readBytes(angles);
			return new RiverTile(seaLevel, angles);
		});
	public static final StreamCodec<RegistryFriendlyByteBuf, RiverTilePayload> CODEC = StreamCodec.composite(
		ByteBufCodecs.LONG, RiverTilePayload::key,
		TILE_CODEC, RiverTilePayload::tile,
		RiverTilePayload::new);

	@Override
	public Type<RiverTilePayload> type() {
		return TYPE;
	}
}
