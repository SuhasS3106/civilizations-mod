package io.github.suhass3106.civilizations.network;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

public final class CraftPayloads {
	private static final StreamCodec<RegistryFriendlyByteBuf, Vec3d> POSITION = StreamCodec.composite(
		Vec3.STREAM_CODEC, at -> new Vec3(at.x(), at.y(), at.z()),
		at -> new Vec3d(at.x, at.y, at.z));
	private static final StreamCodec<RegistryFriendlyByteBuf, CraftMotion> MOTION = StreamCodec.composite(
		POSITION, CraftMotion::position,
		ByteBufCodecs.DOUBLE, CraftMotion::yaw,
		ByteBufCodecs.DOUBLE, CraftMotion::pitch,
		ByteBufCodecs.DOUBLE, CraftMotion::roll,
		ByteBufCodecs.DOUBLE, CraftMotion::speed,
		CraftMotion::new);

	public record CraftMove(int craft, CraftMotion motion) implements CustomPacketPayload {
		public static final Type<CraftMove> TYPE = typeOf("craft_move");
		public static final StreamCodec<RegistryFriendlyByteBuf, CraftMove> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, CraftMove::craft,
			MOTION, CraftMove::motion,
			CraftMove::new);

		@Override
		public Type<CraftMove> type() {
			return TYPE;
		}
	}

	public record CraftCorrect(int craft, CraftMotion motion) implements CustomPacketPayload {
		public static final Type<CraftCorrect> TYPE = typeOf("craft_correct");
		public static final StreamCodec<RegistryFriendlyByteBuf, CraftCorrect> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, CraftCorrect::craft,
			MOTION, CraftCorrect::motion,
			CraftCorrect::new);

		@Override
		public Type<CraftCorrect> type() {
			return TYPE;
		}
	}

	public record CraftFire(int craft) implements CustomPacketPayload {
		public static final Type<CraftFire> TYPE = typeOf("craft_fire");
		public static final StreamCodec<RegistryFriendlyByteBuf, CraftFire> CODEC =
			ByteBufCodecs.VAR_INT.<RegistryFriendlyByteBuf>cast().map(CraftFire::new, CraftFire::craft);

		@Override
		public Type<CraftFire> type() {
			return TYPE;
		}
	}

	private CraftPayloads() {
	}

	private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> typeOf(String name) {
		return new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, name));
	}

	static void register() {
		PayloadTypeRegistry.serverboundPlay().register(CraftMove.TYPE, CraftMove.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(CraftFire.TYPE, CraftFire.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(CraftCorrect.TYPE, CraftCorrect.CODEC);
	}
}
