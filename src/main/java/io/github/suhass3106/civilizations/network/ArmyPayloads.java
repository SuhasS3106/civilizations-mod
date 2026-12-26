package io.github.suhass3106.civilizations.network;

import io.github.suhass3106.civilizations.CivilizationsMod;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public final class ArmyPayloads {
	public enum TargetKind {
		PLACE,
		SQUAD,
		CRAFT,
		SETTLEMENT,
		PLAYER
	}

	public record TargetWish(TargetKind kind, int id, double x, double y, double z) {
		public static final StreamCodec<RegistryFriendlyByteBuf, TargetWish> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT.map(i -> TargetKind.values()[Math.clamp(i, 0, TargetKind.values().length - 1)],
				Enum::ordinal), TargetWish::kind,
			ByteBufCodecs.VAR_INT, TargetWish::id,
			ByteBufCodecs.DOUBLE, TargetWish::x,
			ByteBufCodecs.DOUBLE, TargetWish::y,
			ByteBufCodecs.DOUBLE, TargetWish::z,
			TargetWish::new);
	}

	public record OrderSquads(List<Integer> squadIds, String orderId, TargetWish target)
			implements CustomPacketPayload {
		public static final Type<OrderSquads> TYPE =
			new Type<>(Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "order_squads"));
		public static final StreamCodec<RegistryFriendlyByteBuf, OrderSquads> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), OrderSquads::squadIds,
			ByteBufCodecs.STRING_UTF8, OrderSquads::orderId,
			TargetWish.CODEC, OrderSquads::target,
			OrderSquads::new);

		@Override
		public Type<OrderSquads> type() {
			return TYPE;
		}
	}

	private ArmyPayloads() {
	}
}
