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

	public record GunAssemble(String weaponId) implements CustomPacketPayload {
		public static final Type<GunAssemble> TYPE = typeOf("gun_assemble");
		public static final StreamCodec<RegistryFriendlyByteBuf, GunAssemble> CODEC = StreamCodec.composite(
			ByteBufCodecs.stringUtf8(LONGEST_ID), GunAssemble::weaponId,
			GunAssemble::new);

		@Override
		public Type<GunAssemble> type() {
			return TYPE;
		}
	}

	public record GunAttach(String slot, int inventorySlot) implements CustomPacketPayload {
		public static final Type<GunAttach> TYPE = typeOf("gun_attach");
		public static final StreamCodec<RegistryFriendlyByteBuf, GunAttach> CODEC = StreamCodec.composite(
			ByteBufCodecs.stringUtf8(LONGEST_ID), GunAttach::slot,
			ByteBufCodecs.VAR_INT, GunAttach::inventorySlot,
			GunAttach::new);

		@Override
		public Type<GunAttach> type() {
			return TYPE;
		}
	}

	public record GunDetach(String slot) implements CustomPacketPayload {
		public static final Type<GunDetach> TYPE = typeOf("gun_detach");
		public static final StreamCodec<RegistryFriendlyByteBuf, GunDetach> CODEC = StreamCodec.composite(
			ByteBufCodecs.stringUtf8(LONGEST_ID), GunDetach::slot,
			GunDetach::new);

		@Override
		public Type<GunDetach> type() {
			return TYPE;
		}
	}

	public record GunStyle(int colour, String name) implements CustomPacketPayload {
		public static final Type<GunStyle> TYPE = typeOf("gun_style");
		public static final StreamCodec<RegistryFriendlyByteBuf, GunStyle> CODEC = StreamCodec.composite(
			ByteBufCodecs.INT, GunStyle::colour,
			ByteBufCodecs.stringUtf8(LONGEST_ID), GunStyle::name,
			GunStyle::new);

		@Override
		public Type<GunStyle> type() {
			return TYPE;
		}
	}

	private static final int LONGEST_ID = 128;

	private GunPayloads() {
	}

	private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> typeOf(String name) {
		return new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, name));
	}

	static void register() {
		PayloadTypeRegistry.serverboundPlay().register(GunFire.TYPE, GunFire.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(GunReload.TYPE, GunReload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(GunAssemble.TYPE, GunAssemble.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(GunAttach.TYPE, GunAttach.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(GunDetach.TYPE, GunDetach.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(GunStyle.TYPE, GunStyle.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(BulletFired.TYPE, BulletFired.CODEC);
	}
}
