package io.github.suhass3106.civilizations.network;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ByIdMap;

public final class SeatPayloads {
	public enum Kind {
		EMPTY,
		NPC,
		PLAYER
	}

	private static final StreamCodec<ByteBuf, Kind> KIND = ByteBufCodecs.idMapper(
		ByIdMap.continuous(Kind::ordinal, Kind.values(), ByIdMap.OutOfBoundsStrategy.ZERO), Kind::ordinal);

	public record SeatRow(String role, String name, Kind kind) {
		static final StreamCodec<ByteBuf, SeatRow> CODEC = StreamCodec.composite(
			ByteBufCodecs.STRING_UTF8, SeatRow::role,
			ByteBufCodecs.STRING_UTF8, SeatRow::name,
			KIND, SeatRow::kind,
			SeatRow::new);
	}

	public record SeatMove(int craft, int seat) implements CustomPacketPayload {
		public static final int NEXT = -1;
		public static final Type<SeatMove> TYPE = typeOf("seat_move");
		public static final StreamCodec<RegistryFriendlyByteBuf, SeatMove> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, SeatMove::craft,
			ByteBufCodecs.VAR_INT, SeatMove::seat,
			SeatMove::new);

		@Override
		public Type<SeatMove> type() {
			return TYPE;
		}
	}

	public record SeatAnswer(boolean yes) implements CustomPacketPayload {
		public static final Type<SeatAnswer> TYPE = typeOf("seat_answer");
		public static final StreamCodec<RegistryFriendlyByteBuf, SeatAnswer> CODEC = StreamCodec.composite(
			ByteBufCodecs.BOOL, SeatAnswer::yes,
			SeatAnswer::new);

		@Override
		public Type<SeatAnswer> type() {
			return TYPE;
		}
	}

	public record SeatList(int craft, List<SeatRow> rows, int own) implements CustomPacketPayload {
		public static final Type<SeatList> TYPE = typeOf("seat_list");
		public static final StreamCodec<RegistryFriendlyByteBuf, SeatList> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, SeatList::craft,
			SeatRow.CODEC.apply(ByteBufCodecs.list()), SeatList::rows,
			ByteBufCodecs.VAR_INT, SeatList::own,
			SeatList::new);

		@Override
		public Type<SeatList> type() {
			return TYPE;
		}
	}

	public record SeatAsk(String player, String role, int ticks) implements CustomPacketPayload {
		public static final Type<SeatAsk> TYPE = typeOf("seat_ask");
		public static final StreamCodec<RegistryFriendlyByteBuf, SeatAsk> CODEC = StreamCodec.composite(
			ByteBufCodecs.STRING_UTF8, SeatAsk::player,
			ByteBufCodecs.STRING_UTF8, SeatAsk::role,
			ByteBufCodecs.VAR_INT, SeatAsk::ticks,
			SeatAsk::new);

		@Override
		public Type<SeatAsk> type() {
			return TYPE;
		}
	}

	private SeatPayloads() {
	}

	private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> typeOf(String name) {
		return new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, name));
	}

	static void register() {
		PayloadTypeRegistry.serverboundPlay().register(SeatMove.TYPE, SeatMove.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SeatAnswer.TYPE, SeatAnswer.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(SeatList.TYPE, SeatList.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(SeatAsk.TYPE, SeatAsk.CODEC);
	}
}
