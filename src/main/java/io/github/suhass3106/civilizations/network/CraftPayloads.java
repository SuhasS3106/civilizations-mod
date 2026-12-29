package io.github.suhass3106.civilizations.network;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.Trigger;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ByIdMap;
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
	private static final StreamCodec<ByteBuf, Trigger> TRIGGER = ByteBufCodecs.idMapper(
		ByIdMap.continuous(Trigger::ordinal, Trigger.values(), ByIdMap.OutOfBoundsStrategy.ZERO), Trigger::ordinal);

	public record CraftMove(int craft, CraftMotion motion, boolean boosts) implements CustomPacketPayload {
		public static final Type<CraftMove> TYPE = typeOf("craft_move");
		public static final StreamCodec<RegistryFriendlyByteBuf, CraftMove> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, CraftMove::craft,
			MOTION, CraftMove::motion,
			ByteBufCodecs.BOOL, CraftMove::boosts,
			CraftMove::new);

		@Override
		public Type<CraftMove> type() {
			return TYPE;
		}
	}

	public record CraftLeave(int craft) implements CustomPacketPayload {
		public static final Type<CraftLeave> TYPE = typeOf("craft_leave");
		public static final StreamCodec<RegistryFriendlyByteBuf, CraftLeave> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, CraftLeave::craft,
			CraftLeave::new);

		@Override
		public Type<CraftLeave> type() {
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

	public record CraftFire(int craft, Trigger trigger) implements CustomPacketPayload {
		public static final Type<CraftFire> TYPE = typeOf("craft_fire");
		public static final StreamCodec<RegistryFriendlyByteBuf, CraftFire> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, CraftFire::craft,
			TRIGGER, CraftFire::trigger,
			CraftFire::new);

		@Override
		public Type<CraftFire> type() {
			return TYPE;
		}
	}

	public record Load(String weapon, int ticksLeft, int interval, int shots, boolean guided) {
		static final StreamCodec<ByteBuf, Load> CODEC = StreamCodec.composite(
			ByteBufCodecs.STRING_UTF8, Load::weapon,
			ByteBufCodecs.VAR_INT, Load::ticksLeft,
			ByteBufCodecs.VAR_INT, Load::interval,
			ByteBufCodecs.VAR_INT, Load::shots,
			ByteBufCodecs.BOOL, Load::guided,
			Load::new);
		private static final int SLOW_RELOAD = 40;

		public boolean isReadyAfter(Load before) {
			return weapon.equals(before.weapon) && before.ticksLeft > 0 && ticksLeft == 0 && shots > 0
				&& interval >= SLOW_RELOAD;
		}
	}

	public record CraftSight(int craft, Optional<Vec3> impact, float radius, List<Load> loads)
			implements CustomPacketPayload {
		public static final Type<CraftSight> TYPE = typeOf("craft_sight");
		public static final StreamCodec<RegistryFriendlyByteBuf, CraftSight> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, CraftSight::craft,
			ByteBufCodecs.optional(Vec3.STREAM_CODEC), CraftSight::impact,
			ByteBufCodecs.FLOAT, CraftSight::radius,
			Load.CODEC.apply(ByteBufCodecs.list()), CraftSight::loads,
			CraftSight::new);

		@Override
		public Type<CraftSight> type() {
			return TYPE;
		}
	}

	private CraftPayloads() {
	}

	private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> typeOf(String name) {
		return new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, name));
	}

	public record CraftHit(int craft, boolean isDestroyed) implements CustomPacketPayload {
		public static final Type<CraftHit> TYPE = typeOf("craft_hit");
		public static final StreamCodec<RegistryFriendlyByteBuf, CraftHit> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, CraftHit::craft,
			ByteBufCodecs.BOOL, CraftHit::isDestroyed,
			CraftHit::new);

		@Override
		public Type<CraftHit> type() {
			return TYPE;
		}
	}

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(CraftHit.TYPE, CraftHit.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(CraftMove.TYPE, CraftMove.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(CraftLeave.TYPE, CraftLeave.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(CraftFire.TYPE, CraftFire.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(CraftCorrect.TYPE, CraftCorrect.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(CraftSight.TYPE, CraftSight.CODEC);
	}
}
