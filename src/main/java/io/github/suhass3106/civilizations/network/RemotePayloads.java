package io.github.suhass3106.civilizations.network;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.military.craft.RemoteView;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public final class RemotePayloads {
	public record RemoteStart(int entity) implements CustomPacketPayload {
		public static final Type<RemoteStart> TYPE = typeOf("remote_start");
		public static final StreamCodec<RegistryFriendlyByteBuf, RemoteStart> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, RemoteStart::entity,
			RemoteStart::new);

		@Override
		public Type<RemoteStart> type() {
			return TYPE;
		}
	}

	public record RemoteEnd(RemoteView.End why) implements CustomPacketPayload {
		public static final Type<RemoteEnd> TYPE = typeOf("remote_end");
		private static final RemoteView.End[] ENDS = RemoteView.End.values();
		public static final StreamCodec<RegistryFriendlyByteBuf, RemoteEnd> CODEC = StreamCodec.of(
			(buf, payload) -> buf.writeVarInt(payload.why().ordinal()),
			buf -> new RemoteEnd(ENDS[Math.clamp(buf.readVarInt(), 0, ENDS.length - 1)]));

		@Override
		public Type<RemoteEnd> type() {
			return TYPE;
		}
	}

	public record RemoteLeave() implements CustomPacketPayload {
		public static final Type<RemoteLeave> TYPE = typeOf("remote_leave");
		public static final StreamCodec<RegistryFriendlyByteBuf, RemoteLeave> CODEC = StreamCodec.unit(new RemoteLeave());

		@Override
		public Type<RemoteLeave> type() {
			return TYPE;
		}
	}

	private RemotePayloads() {
	}

	private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> typeOf(String name) {
		return new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, name));
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(RemoteStart.TYPE, RemoteStart.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(RemoteEnd.TYPE, RemoteEnd.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(RemoteLeave.TYPE, RemoteLeave.CODEC);
	}
}
