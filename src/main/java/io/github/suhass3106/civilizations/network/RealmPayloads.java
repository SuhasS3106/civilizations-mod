package io.github.suhass3106.civilizations.network;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.rail.train.CarKind;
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

	public record SetJobTarget(Job job, int count) implements CustomPacketPayload {
		public static final Type<SetJobTarget> TYPE = typeOf("set_job_target");
		public static final StreamCodec<RegistryFriendlyByteBuf, SetJobTarget> CODEC = StreamCodec.of(
			(buf, p) -> {
				buf.writeEnum(p.job());
				buf.writeVarInt(p.count());
			},
			buf -> new SetJobTarget(buf.readEnum(Job.class), buf.readVarInt()));

		@Override
		public Type<SetJobTarget> type() {
			return TYPE;
		}
	}

	public record SetJobOverride(int citizenId, Optional<Job> job) implements CustomPacketPayload {
		public static final Type<SetJobOverride> TYPE = typeOf("set_job_override");
		public static final StreamCodec<RegistryFriendlyByteBuf, SetJobOverride> CODEC = StreamCodec.of(
			(buf, p) -> {
				buf.writeVarInt(p.citizenId());
				buf.writeBoolean(p.job().isPresent());
				p.job().ifPresent(buf::writeEnum);
			},
			buf -> new SetJobOverride(buf.readVarInt(),
				buf.readBoolean() ? Optional.of(buf.readEnum(Job.class)) : Optional.empty()));

		@Override
		public Type<SetJobOverride> type() {
			return TYPE;
		}
	}

	public record SetTaxRate(double rate) implements CustomPacketPayload {
		public static final Type<SetTaxRate> TYPE = typeOf("set_tax_rate");
		public static final StreamCodec<RegistryFriendlyByteBuf, SetTaxRate> CODEC = StreamCodec.of(
			(buf, p) -> buf.writeDouble(p.rate()),
			buf -> new SetTaxRate(buf.readDouble()));

		@Override
		public Type<SetTaxRate> type() {
			return TYPE;
		}
	}

	public record SetAutoGrowth(boolean on) implements CustomPacketPayload {
		public static final Type<SetAutoGrowth> TYPE = typeOf("set_auto_growth");
		public static final StreamCodec<RegistryFriendlyByteBuf, SetAutoGrowth> CODEC = StreamCodec.of(
			(buf, p) -> buf.writeBoolean(p.on()),
			buf -> new SetAutoGrowth(buf.readBoolean()));

		@Override
		public Type<SetAutoGrowth> type() {
			return TYPE;
		}
	}

	public record BuildRequest(String definitionId) implements CustomPacketPayload {
		public static final Type<BuildRequest> TYPE = typeOf("build_request");
		public static final StreamCodec<RegistryFriendlyByteBuf, BuildRequest> CODEC = StreamCodec.of(
			(buf, p) -> buf.writeUtf(p.definitionId()),
			buf -> new BuildRequest(buf.readUtf()));

		@Override
		public Type<BuildRequest> type() {
			return TYPE;
		}
	}

	public record UpgradeRequest(int buildingId) implements CustomPacketPayload {
		public static final Type<UpgradeRequest> TYPE = typeOf("upgrade_request");
		public static final StreamCodec<RegistryFriendlyByteBuf, UpgradeRequest> CODEC = StreamCodec.of(
			(buf, p) -> buf.writeVarInt(p.buildingId()),
			buf -> new UpgradeRequest(buf.readVarInt()));

		@Override
		public Type<UpgradeRequest> type() {
			return TYPE;
		}
	}

	public record DemolishRequest(int buildingId) implements CustomPacketPayload {
		public static final Type<DemolishRequest> TYPE = typeOf("demolish_request");
		public static final StreamCodec<RegistryFriendlyByteBuf, DemolishRequest> CODEC = StreamCodec.of(
			(buf, p) -> buf.writeVarInt(p.buildingId()),
			buf -> new DemolishRequest(buf.readVarInt()));

		@Override
		public Type<DemolishRequest> type() {
			return TYPE;
		}
	}

	public record OrderLine(int fromVillageId, int toVillageId) implements CustomPacketPayload {
		public static final Type<OrderLine> TYPE = typeOf("order_line");
		public static final StreamCodec<RegistryFriendlyByteBuf, OrderLine> CODEC = StreamCodec.of(
			(buf, p) -> {
				buf.writeVarInt(p.fromVillageId());
				buf.writeVarInt(p.toVillageId());
			},
			buf -> new OrderLine(buf.readVarInt(), buf.readVarInt()));

		@Override
		public Type<OrderLine> type() {
			return TYPE;
		}
	}

	public enum LineVerb {
		RESUME,
		CANCEL,
		BUILD
	}

	public record LineAction(int edgeId, LineVerb verb) implements CustomPacketPayload {
		public static final Type<LineAction> TYPE = typeOf("line_action");
		public static final StreamCodec<RegistryFriendlyByteBuf, LineAction> CODEC = StreamCodec.of(
			(buf, p) -> {
				buf.writeVarInt(p.edgeId());
				buf.writeEnum(p.verb());
			},
			buf -> new LineAction(buf.readVarInt(), buf.readEnum(LineVerb.class)));

		@Override
		public Type<LineAction> type() {
			return TYPE;
		}
	}

	public record BuyTrain(int edgeId, List<CarKind> cars) implements CustomPacketPayload {
		public static final Type<BuyTrain> TYPE = typeOf("buy_train");
		public static final StreamCodec<RegistryFriendlyByteBuf, BuyTrain> CODEC = StreamCodec.of(
			(buf, p) -> {
				buf.writeVarInt(p.edgeId());
				RealmPartCodec.writeList(buf, p.cars(), FriendlyByteBuf::writeEnum);
			},
			buf -> new BuyTrain(buf.readVarInt(), RealmPartCodec.readList(buf, b -> b.readEnum(CarKind.class))));

		@Override
		public Type<BuyTrain> type() {
			return TYPE;
		}
	}

	public record SetTrainOrder(int trainId, String item, long count) implements CustomPacketPayload {
		public static final Type<SetTrainOrder> TYPE = typeOf("set_train_order");
		public static final StreamCodec<RegistryFriendlyByteBuf, SetTrainOrder> CODEC = StreamCodec.of(
			(buf, p) -> {
				buf.writeVarInt(p.trainId());
				buf.writeUtf(p.item());
				buf.writeVarLong(p.count());
			},
			buf -> new SetTrainOrder(buf.readVarInt(), buf.readUtf(), buf.readVarLong()));

		@Override
		public Type<SetTrainOrder> type() {
			return TYPE;
		}
	}

	public record CoronationOffer(int villageId, String name, int settlements, int villagers, long grant)
			implements CustomPacketPayload {
		public static final Type<CoronationOffer> TYPE = typeOf("coronation_offer");
		public static final StreamCodec<RegistryFriendlyByteBuf, CoronationOffer> CODEC = StreamCodec.of(
			(buf, p) -> {
				buf.writeVarInt(p.villageId());
				buf.writeUtf(p.name());
				buf.writeVarInt(p.settlements());
				buf.writeVarInt(p.villagers());
				buf.writeVarLong(p.grant());
			},
			buf -> new CoronationOffer(buf.readVarInt(), buf.readUtf(), buf.readVarInt(), buf.readVarInt(),
				buf.readVarLong()));

		@Override
		public Type<CoronationOffer> type() {
			return TYPE;
		}
	}

	public record CoronationConfirm(int villageId) implements CustomPacketPayload {
		public static final Type<CoronationConfirm> TYPE = typeOf("coronation_confirm");
		public static final StreamCodec<RegistryFriendlyByteBuf, CoronationConfirm> CODEC = StreamCodec.of(
			(buf, p) -> buf.writeVarInt(p.villageId()),
			buf -> new CoronationConfirm(buf.readVarInt()));

		@Override
		public Type<CoronationConfirm> type() {
			return TYPE;
		}
	}

	public record CoronationResult(boolean ok, String message) implements CustomPacketPayload {
		public static final Type<CoronationResult> TYPE = typeOf("coronation_result");
		public static final StreamCodec<RegistryFriendlyByteBuf, CoronationResult> CODEC = StreamCodec.of(
			(buf, p) -> {
				buf.writeBoolean(p.ok());
				buf.writeUtf(p.message());
			},
			buf -> new CoronationResult(buf.readBoolean(), buf.readUtf()));

		@Override
		public Type<CoronationResult> type() {
			return TYPE;
		}
	}

	public record BuildingToast(String definitionId, int level, String kind) implements CustomPacketPayload {
		public static final Type<BuildingToast> TYPE = typeOf("building_toast");
		public static final StreamCodec<RegistryFriendlyByteBuf, BuildingToast> CODEC = StreamCodec.of(
			(buf, p) -> {
				buf.writeUtf(p.definitionId());
				buf.writeVarInt(p.level());
				buf.writeUtf(p.kind());
			},
			buf -> new BuildingToast(buf.readUtf(), buf.readVarInt(), buf.readUtf()));

		@Override
		public Type<BuildingToast> type() {
			return TYPE;
		}
	}

	public record HintToast(String hintId) implements CustomPacketPayload {
		public static final Type<HintToast> TYPE = typeOf("hint_toast");
		public static final StreamCodec<RegistryFriendlyByteBuf, HintToast> CODEC = StreamCodec.of(
			(buf, p) -> buf.writeUtf(p.hintId()),
			buf -> new HintToast(buf.readUtf()));

		@Override
		public Type<HintToast> type() {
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
		PayloadTypeRegistry.clientboundPlay().register(BuildingToast.TYPE, BuildingToast.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(HintToast.TYPE, HintToast.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(CoronationOffer.TYPE, CoronationOffer.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(CoronationResult.TYPE, CoronationResult.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(CoronationConfirm.TYPE, CoronationConfirm.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(RealmOpen.TYPE, RealmOpen.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(RealmClose.TYPE, RealmClose.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SetJobTarget.TYPE, SetJobTarget.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SetJobOverride.TYPE, SetJobOverride.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SetTaxRate.TYPE, SetTaxRate.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SetAutoGrowth.TYPE, SetAutoGrowth.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(BuildRequest.TYPE, BuildRequest.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(UpgradeRequest.TYPE, UpgradeRequest.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(DemolishRequest.TYPE, DemolishRequest.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(OrderLine.TYPE, OrderLine.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(LineAction.TYPE, LineAction.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(BuyTrain.TYPE, BuyTrain.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SetTrainOrder.TYPE, SetTrainOrder.CODEC);
	}
}
