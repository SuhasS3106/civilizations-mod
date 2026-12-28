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

	public record DroneReturn() implements CustomPacketPayload {
		public static final Type<DroneReturn> TYPE = typeOf("drone_return");
		public static final StreamCodec<RegistryFriendlyByteBuf, DroneReturn> CODEC = StreamCodec.unit(new DroneReturn());

		@Override
		public Type<DroneReturn> type() {
			return TYPE;
		}
	}

	public record DroneExplode() implements CustomPacketPayload {
		public static final Type<DroneExplode> TYPE = typeOf("drone_explode");
		public static final StreamCodec<RegistryFriendlyByteBuf, DroneExplode> CODEC = StreamCodec.unit(new DroneExplode());

		@Override
		public Type<DroneExplode> type() {
			return TYPE;
		}
	}

	public record DroneState(int craft, int charge, boolean returning, int cartridges) implements CustomPacketPayload {
		public static final Type<DroneState> TYPE = typeOf("drone_state");
		public static final StreamCodec<RegistryFriendlyByteBuf, DroneState> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, DroneState::craft,
			ByteBufCodecs.VAR_INT, DroneState::charge,
			ByteBufCodecs.BOOL, DroneState::returning,
			ByteBufCodecs.VAR_INT, DroneState::cartridges,
			DroneState::new);

		@Override
		public Type<DroneState> type() {
			return TYPE;
		}
	}


	public record MissileSteer(float yaw, float pitch, byte lever) implements CustomPacketPayload {
		public static final Type<MissileSteer> TYPE = typeOf("missile_steer");
		public static final StreamCodec<RegistryFriendlyByteBuf, MissileSteer> CODEC = StreamCodec.composite(
			ByteBufCodecs.FLOAT, MissileSteer::yaw,
			ByteBufCodecs.FLOAT, MissileSteer::pitch,
			ByteBufCodecs.BYTE, MissileSteer::lever,
			MissileSteer::new);

		@Override
		public Type<MissileSteer> type() {
			return TYPE;
		}
	}

	public record MissileState(int entity, float fuel, float speed) implements CustomPacketPayload {
		public static final Type<MissileState> TYPE = typeOf("missile_state");
		public static final StreamCodec<RegistryFriendlyByteBuf, MissileState> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, MissileState::entity,
			ByteBufCodecs.FLOAT, MissileState::fuel,
			ByteBufCodecs.FLOAT, MissileState::speed,
			MissileState::new);

		@Override
		public Type<MissileState> type() {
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
		PayloadTypeRegistry.clientboundPlay().register(DroneState.TYPE, DroneState.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(MissileState.TYPE, MissileState.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(RemoteLeave.TYPE, RemoteLeave.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(DroneReturn.TYPE, DroneReturn.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(DroneExplode.TYPE, DroneExplode.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(MissileSteer.TYPE, MissileSteer.CODEC);
	}
}
