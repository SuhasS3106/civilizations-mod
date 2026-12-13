package io.github.suhass3106.civilizations.network;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public final class RealmPayloads {
	public record RealmOpen() implements CustomPacketPayload {
		public static final Type<RealmOpen> TYPE = typeOf("realm_open");
		public static final StreamCodec<RegistryFriendlyByteBuf, RealmOpen> CODEC = StreamCodec.unit(new RealmOpen());

		@Override
		public Type<RealmOpen> type() {
			return TYPE;
		}
	}

	public record RealmClose() implements CustomPacketPayload {
		public static final Type<RealmClose> TYPE = typeOf("realm_close");
		public static final StreamCodec<RegistryFriendlyByteBuf, RealmClose> CODEC = StreamCodec.unit(new RealmClose());

		@Override
		public Type<RealmClose> type() {
			return TYPE;
		}
	}

	public record RealmDelta(boolean full, List<ViewPart> parts) implements CustomPacketPayload {
		public static final Type<RealmDelta> TYPE = typeOf("realm_delta");
		public static final StreamCodec<RegistryFriendlyByteBuf, RealmDelta> CODEC = StreamCodec.of(
			(buf, delta) -> {
				buf.writeBoolean(delta.full());
				RealmPartCodec.writeAll(buf, delta.parts());
			},
			buf -> new RealmDelta(buf.readBoolean(), RealmPartCodec.readAll(buf)));

		@Override
		public Type<RealmDelta> type() {
			return TYPE;
		}
	}

	public record ReputationView(Optional<String> village, int reputation, int threshold, boolean hero,
			boolean eligible, Map<String, Integer> amounts) implements CustomPacketPayload {
		public static final Type<ReputationView> TYPE = typeOf("reputation_view");
		public static final StreamCodec<RegistryFriendlyByteBuf, ReputationView> CODEC = StreamCodec.of(
			(buf, view) -> {
				buf.writeBoolean(view.village().isPresent());
				view.village().ifPresent(buf::writeUtf);
				buf.writeVarInt(view.reputation());
				buf.writeVarInt(view.threshold());
				buf.writeBoolean(view.hero());
				buf.writeBoolean(view.eligible());
				RealmPartCodec.writeList(buf, List.copyOf(view.amounts().entrySet()), (b, e) -> {
					b.writeUtf(e.getKey());
					b.writeVarInt(e.getValue());
				});
			},
			buf -> {
				Optional<String> village = buf.readBoolean() ? Optional.of(buf.readUtf()) : Optional.empty();
				int reputation = buf.readVarInt();
				int threshold = buf.readVarInt();
				boolean hero = buf.readBoolean();
				boolean eligible = buf.readBoolean();
				Map<String, Integer> amounts = new LinkedHashMap<>();
				RealmPartCodec.readList(buf, b -> Map.entry(b.readUtf(), b.readVarInt()))
					.forEach(e -> amounts.put(e.getKey(), e.getValue()));
				return new ReputationView(village, reputation, threshold, hero, eligible, amounts);
			});

		@Override
		public Type<ReputationView> type() {
			return TYPE;
		}
	}

	public record ActionResult(boolean ok, String messageKey, List<String> args) implements CustomPacketPayload {
		public static final Type<ActionResult> TYPE = typeOf("action_result");
		public static final StreamCodec<RegistryFriendlyByteBuf, ActionResult> CODEC = StreamCodec.of(
			(buf, result) -> {
				buf.writeBoolean(result.ok());
				buf.writeUtf(result.messageKey());
				RealmPartCodec.writeList(buf, result.args(), FriendlyByteBuf::writeUtf);
			},
			buf -> new ActionResult(buf.readBoolean(), buf.readUtf(),
				RealmPartCodec.readList(buf, FriendlyByteBuf::readUtf)));

		@Override
		public Type<ActionResult> type() {
			return TYPE;
		}
	}

	private RealmPayloads() {
	}

	private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> typeOf(String name) {
		return new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, name));
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(RealmDelta.TYPE, RealmDelta.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(ReputationView.TYPE, ReputationView.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(ActionResult.TYPE, ActionResult.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(RealmOpen.TYPE, RealmOpen.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(RealmClose.TYPE, RealmClose.CODEC);
	}
}
