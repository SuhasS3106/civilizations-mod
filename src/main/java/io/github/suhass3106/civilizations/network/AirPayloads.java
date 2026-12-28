package io.github.suhass3106.civilizations.network;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ByIdMap;

public final class AirPayloads {
	public enum Order {
		RETURN,
		STRIKE,
		PATROL,
		ESCORT
	}

	private static final StreamCodec<ByteBuf, Order> ORDER = ByteBufCodecs.idMapper(
		ByIdMap.continuous(Order::ordinal, Order.values(), ByIdMap.OutOfBoundsStrategy.ZERO), Order::ordinal);
	private static final StreamCodec<ByteBuf, Vec3d> PLACE = StreamCodec.composite(
		ByteBufCodecs.DOUBLE, Vec3d::x,
		ByteBufCodecs.DOUBLE, Vec3d::y,
		ByteBufCodecs.DOUBLE, Vec3d::z,
		Vec3d::new);

	public record AirOrder(int craftId, Order order, Optional<Vec3d> target) implements CustomPacketPayload {
		public static final Type<AirOrder> TYPE = typeOf("air_order");
		public static final StreamCodec<RegistryFriendlyByteBuf, AirOrder> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, AirOrder::craftId,
			ORDER, AirOrder::order,
			ByteBufCodecs.optional(PLACE), AirOrder::target,
			AirOrder::new);

		@Override
		public Type<AirOrder> type() {
			return TYPE;
		}
	}

	public record BringUp(int craftId) implements CustomPacketPayload {
		public static final Type<BringUp> TYPE = typeOf("bring_up");
		public static final StreamCodec<RegistryFriendlyByteBuf, BringUp> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, BringUp::craftId,
			BringUp::new);

		@Override
		public Type<BringUp> type() {
			return TYPE;
		}
	}

	private AirPayloads() {
	}

	private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> typeOf(String name) {
		return new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, name));
	}

	static void register() {
		PayloadTypeRegistry.serverboundPlay().register(AirOrder.TYPE, AirOrder.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(BringUp.TYPE, BringUp.CODEC);
	}
}
