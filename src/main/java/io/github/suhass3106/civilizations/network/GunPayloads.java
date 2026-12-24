package io.github.suhass3106.civilizations.network;

import io.github.suhass3106.civilizations.CivilizationsMod;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

public final class GunPayloads {
	public record GunFire(boolean aimed) implements CustomPacketPayload {
		public static final Type<GunFire> TYPE = typeOf("gun_fire");
		public static final StreamCodec<RegistryFriendlyByteBuf, GunFire> CODEC = StreamCodec.composite(
			ByteBufCodecs.BOOL, GunFire::aimed,
			GunFire::new);

		@Override
		public Type<GunFire> type() {
			return TYPE;
		}
	}

	public record GunReload() implements CustomPacketPayload {
		public static final Type<GunReload> TYPE = typeOf("gun_reload");
		public static final StreamCodec<RegistryFriendlyByteBuf, GunReload> CODEC = StreamCodec.unit(new GunReload());

		@Override
		public Type<GunReload> type() {
			return TYPE;
		}
	}

	public record BulletFired(Vec3 from, Vec3 velocity, float gravity, int life, int shooter, float recoil)
			implements CustomPacketPayload {
		public static final Type<BulletFired> TYPE = typeOf("bullet_fired");
		public static final StreamCodec<RegistryFriendlyByteBuf, BulletFired> CODEC = StreamCodec.composite(
			Vec3.STREAM_CODEC, BulletFired::from,
			Vec3.STREAM_CODEC, BulletFired::velocity,
			ByteBufCodecs.FLOAT, BulletFired::gravity,
			ByteBufCodecs.VAR_INT, BulletFired::life,
			ByteBufCodecs.VAR_INT, BulletFired::shooter,
			ByteBufCodecs.FLOAT, BulletFired::recoil,
			BulletFired::new);

		@Override
		public Type<BulletFired> type() {
			return TYPE;
		}
	}

	private GunPayloads() {
	}

	private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> typeOf(String name) {
		return new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, name));
	}

	static void register() {
		PayloadTypeRegistry.serverboundPlay().register(GunFire.TYPE, GunFire.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(GunReload.TYPE, GunReload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(BulletFired.TYPE, BulletFired.CODEC);
	}
}
