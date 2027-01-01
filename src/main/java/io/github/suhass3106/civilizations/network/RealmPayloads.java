package io.github.suhass3106.civilizations.network;

import io.github.suhass3106.civilizations.realm.RailRequests;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.kingdom.Banner;
import io.github.suhass3106.civilizations.sim.military.siege.StructureId;
import io.github.suhass3106.civilizations.sim.rail.train.CarKind;
import io.github.suhass3106.civilizations.sim.rail.train.Service;
import io.github.suhass3106.civilizations.sim.reputation.Standing;
import io.github.suhass3106.civilizations.ui.view.ForecastTile;
import io.github.suhass3106.civilizations.ui.view.MapWindow.TileKey;
import io.github.suhass3106.civilizations.ui.view.ResourceTally;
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

public final class RealmPayloads {
	public record RealmOpen() implements CustomPacketPayload {
		public static final Type<RealmOpen> TYPE = CivPayloads.typeOf("realm_open");
		public static final StreamCodec<RegistryFriendlyByteBuf, RealmOpen> CODEC = StreamCodec.unit(new RealmOpen());

		@Override
		public Type<RealmOpen> type() {
			return TYPE;
		}
	}

	public record RealmClose() implements CustomPacketPayload {
		public static final Type<RealmClose> TYPE = CivPayloads.typeOf("realm_close");
		public static final StreamCodec<RegistryFriendlyByteBuf, RealmClose> CODEC = StreamCodec.unit(new RealmClose());

		@Override
		public Type<RealmClose> type() {
			return TYPE;
		}
	}

	public record RealmDelta(boolean full, List<ViewPart> parts) implements CustomPacketPayload {
		public static final Type<RealmDelta> TYPE = CivPayloads.typeOf("realm_delta");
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

	public record ReputationView(Optional<Integer> kingdomId, Optional<String> kingdom, Optional<String> village,
			int reputation, Standing standing, int threshold, boolean hero, boolean eligible, long fine,
			Map<String, Integer> amounts) implements CustomPacketPayload {
		public static final Type<ReputationView> TYPE = CivPayloads.typeOf("reputation_view");
		public static final StreamCodec<RegistryFriendlyByteBuf, ReputationView> CODEC = StreamCodec.of(
			(buf, view) -> {
				RealmPartCodec.writeOptional(buf, view.kingdomId(), FriendlyByteBuf::writeVarInt);
				RealmPartCodec.writeOptional(buf, view.kingdom(), FriendlyByteBuf::writeUtf);
				RealmPartCodec.writeOptional(buf, view.village(), FriendlyByteBuf::writeUtf);
				buf.writeVarInt(view.reputation());
				buf.writeEnum(view.standing());
				buf.writeVarInt(view.threshold());
				buf.writeBoolean(view.hero());
				buf.writeBoolean(view.eligible());
				buf.writeVarLong(view.fine());
				RealmPartCodec.writeList(buf, List.copyOf(view.amounts().entrySet()), (b, e) -> {
					b.writeUtf(e.getKey());
					b.writeVarInt(e.getValue());
				});
			},
			buf -> {
				Optional<Integer> kingdomId = RealmPartCodec.readOptional(buf, FriendlyByteBuf::readVarInt);
				Optional<String> kingdom = RealmPartCodec.readOptional(buf, FriendlyByteBuf::readUtf);
				Optional<String> village = RealmPartCodec.readOptional(buf, FriendlyByteBuf::readUtf);
				int reputation = buf.readVarInt();
				Standing standing = buf.readEnum(Standing.class);
				int threshold = buf.readVarInt();
				boolean hero = buf.readBoolean();
				boolean eligible = buf.readBoolean();
				long fine = buf.readVarLong();
				Map<String, Integer> amounts = new LinkedHashMap<>();
				RealmPartCodec.readList(buf, b -> Map.entry(b.readUtf(), b.readVarInt()))
					.forEach(e -> amounts.put(e.getKey(), e.getValue()));
				return new ReputationView(kingdomId, kingdom, village, reputation, standing, threshold, hero,
					eligible, fine, amounts);
			});

		@Override
		public Type<ReputationView> type() {
			return TYPE;
		}
	}

	public record ActionResult(boolean ok, String messageKey, List<String> args) implements CustomPacketPayload {
		public static final Type<ActionResult> TYPE = CivPayloads.typeOf("action_result");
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
		public static final Type<SetJobTarget> TYPE = CivPayloads.typeOf("set_job_target");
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
		public static final Type<SetJobOverride> TYPE = CivPayloads.typeOf("set_job_override");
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
		public static final Type<SetTaxRate> TYPE = CivPayloads.typeOf("set_tax_rate");
		public static final StreamCodec<RegistryFriendlyByteBuf, SetTaxRate> CODEC = StreamCodec.of(
			(buf, p) -> buf.writeDouble(p.rate()),
			buf -> new SetTaxRate(buf.readDouble()));

		@Override
		public Type<SetTaxRate> type() {
			return TYPE;
		}
	}

	public record SetAutoGrowth(boolean on) implements CustomPacketPayload {
		public static final Type<SetAutoGrowth> TYPE = CivPayloads.typeOf("set_auto_growth");
		public static final StreamCodec<RegistryFriendlyByteBuf, SetAutoGrowth> CODEC = StreamCodec.of(
			(buf, p) -> buf.writeBoolean(p.on()),
			buf -> new SetAutoGrowth(buf.readBoolean()));

		@Override
		public Type<SetAutoGrowth> type() {
			return TYPE;
		}
	}

	public enum ComplexChange {
		ENLARGE,
		REMOVE
	}

	public record ChangeComplex(int villageId, ComplexChange change) implements CustomPacketPayload {
		public static final Type<ChangeComplex> TYPE = CivPayloads.typeOf("change_complex");
		public static final StreamCodec<RegistryFriendlyByteBuf, ChangeComplex> CODEC = StreamCodec.of(
			(buf, p) -> {
				buf.writeVarInt(p.villageId());
				buf.writeEnum(p.change());
			},
			buf -> new ChangeComplex(buf.readVarInt(), buf.readEnum(ComplexChange.class)));

		@Override
		public Type<ChangeComplex> type() {
			return TYPE;
		}
	}

	public record BuildRequest(String definitionId) implements CustomPacketPayload {
		public static final Type<BuildRequest> TYPE = CivPayloads.typeOf("build_request");
		public static final StreamCodec<RegistryFriendlyByteBuf, BuildRequest> CODEC = StreamCodec.of(
			(buf, p) -> buf.writeUtf(p.definitionId()),
			buf -> new BuildRequest(buf.readUtf()));

		@Override
		public Type<BuildRequest> type() {
			return TYPE;
		}
	}

	public record UpgradeRequest(int buildingId) implements CustomPacketPayload {
		public static final Type<UpgradeRequest> TYPE = CivPayloads.typeOf("upgrade_request");
		public static final StreamCodec<RegistryFriendlyByteBuf, UpgradeRequest> CODEC = StreamCodec.of(
			(buf, p) -> buf.writeVarInt(p.buildingId()),
			buf -> new UpgradeRequest(buf.readVarInt()));

		@Override
		public Type<UpgradeRequest> type() {
			return TYPE;
		}
	}

	public record RepairRequest(StructureId id) implements CustomPacketPayload {
		public static final Type<RepairRequest> TYPE = CivPayloads.typeOf("repair_request");
		public static final StreamCodec<RegistryFriendlyByteBuf, RepairRequest> CODEC = StreamCodec.of(
			(buf, p) -> RealmPartCodec.writeStructure(buf, p.id()),
			buf -> new RepairRequest(RealmPartCodec.readStructure(buf)));

		@Override
		public Type<RepairRequest> type() {
			return TYPE;
		}
	}

	public record RepairAllRequest() implements CustomPacketPayload {
		public static final Type<RepairAllRequest> TYPE = CivPayloads.typeOf("repair_all_request");
		public static final StreamCodec<RegistryFriendlyByteBuf, RepairAllRequest> CODEC =
			StreamCodec.unit(new RepairAllRequest());

		@Override
		public Type<RepairAllRequest> type() {
			return TYPE;
		}
	}

	public record DemolishRequest(int buildingId) implements CustomPacketPayload {
		public static final Type<DemolishRequest> TYPE = CivPayloads.typeOf("demolish_request");
		public static final StreamCodec<RegistryFriendlyByteBuf, DemolishRequest> CODEC = StreamCodec.of(
			(buf, p) -> buf.writeVarInt(p.buildingId()),
			buf -> new DemolishRequest(buf.readVarInt()));

		@Override
		public Type<DemolishRequest> type() {
			return TYPE;
		}
	}

	public record OrderLine(int fromVillageId, int toVillageId) implements CustomPacketPayload {
		public static final Type<OrderLine> TYPE = CivPayloads.typeOf("order_line");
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

	public record DealAction(int dealId, ViewPart.DealVerb verb, int target, long value)
			implements CustomPacketPayload {
		public static final Type<DealAction> TYPE = CivPayloads.typeOf("deal_action");
		public static final StreamCodec<RegistryFriendlyByteBuf, DealAction> CODEC = StreamCodec.of(
			(buf, p) -> {
				buf.writeVarInt(p.dealId());
				buf.writeEnum(p.verb());
				buf.writeVarInt(p.target());
				buf.writeVarLong(p.value());
			},
			buf -> new DealAction(buf.readVarInt(), buf.readEnum(ViewPart.DealVerb.class), buf.readVarInt(),
				buf.readVarLong()));

		@Override
		public Type<DealAction> type() {
			return TYPE;
		}
	}

	public enum LineVerb {
		RESUME,
		CANCEL,
		BUILD,
		KEEP_THE_BRIDGE,
		BUILD_A_WIDER_BRIDGE,
		ASK_FOR_TRACKS
	}

	public record LineAction(int edgeId, LineVerb verb, int tracks) implements CustomPacketPayload {
		public static final Type<LineAction> TYPE = CivPayloads.typeOf("line_action");
		public static final StreamCodec<RegistryFriendlyByteBuf, LineAction> CODEC = StreamCodec.of(
			(buf, p) -> {
				buf.writeVarInt(p.edgeId());
				buf.writeEnum(p.verb());
				buf.writeVarInt(p.tracks());
			},
			buf -> new LineAction(buf.readVarInt(), buf.readEnum(LineVerb.class), buf.readVarInt()));

		@Override
		public Type<LineAction> type() {
			return TYPE;
		}
	}

	public record BuyTrain(int edgeId, List<CarKind> cars) implements CustomPacketPayload {
		public static final Type<BuyTrain> TYPE = CivPayloads.typeOf("buy_train");
		public static final StreamCodec<RegistryFriendlyByteBuf, BuyTrain> CODEC = StreamCodec.of(
			(buf, p) -> {
				buf.writeVarInt(p.edgeId());
				RealmPartCodec.writeList(buf, p.cars(), FriendlyByteBuf::writeEnum);
			},
			buf -> new BuyTrain(buf.readVarInt(),
				RealmPartCodec.readList(buf, b -> b.readEnum(CarKind.class), RailRequests.MAX_CARS)));

		@Override
		public Type<BuyTrain> type() {
			return TYPE;
		}
	}

	public record SetTrainStops(int trainId, List<Integer> stops) implements CustomPacketPayload {
		public static final Type<SetTrainStops> TYPE = CivPayloads.typeOf("set_train_stops");
		public static final StreamCodec<RegistryFriendlyByteBuf, SetTrainStops> CODEC = StreamCodec.of(
			(buf, p) -> {
				buf.writeVarInt(p.trainId());
				RealmPartCodec.writeList(buf, p.stops(), FriendlyByteBuf::writeVarInt);
			},
			buf -> new SetTrainStops(buf.readVarInt(),
				RealmPartCodec.readList(buf, FriendlyByteBuf::readVarInt, Service.MAX_STOPS)));

		@Override
		public Type<SetTrainStops> type() {
			return TYPE;
		}
	}

	public record SetTrainOrder(int trainId, String item, long count) implements CustomPacketPayload {
		public static final Type<SetTrainOrder> TYPE = CivPayloads.typeOf("set_train_order");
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
		public static final Type<CoronationOffer> TYPE = CivPayloads.typeOf("coronation_offer");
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
		public static final Type<CoronationConfirm> TYPE = CivPayloads.typeOf("coronation_confirm");
		public static final StreamCodec<RegistryFriendlyByteBuf, CoronationConfirm> CODEC = StreamCodec.of(
			(buf, p) -> buf.writeVarInt(p.villageId()),
			buf -> new CoronationConfirm(buf.readVarInt()));

		@Override
		public Type<CoronationConfirm> type() {
			return TYPE;
		}
	}

	public record CoronationResult(boolean ok, String message) implements CustomPacketPayload {
		public static final Type<CoronationResult> TYPE = CivPayloads.typeOf("coronation_result");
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
		public static final Type<BuildingToast> TYPE = CivPayloads.typeOf("building_toast");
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
		public static final Type<HintToast> TYPE = CivPayloads.typeOf("hint_toast");
		public static final StreamCodec<RegistryFriendlyByteBuf, HintToast> CODEC = StreamCodec.of(
			(buf, p) -> buf.writeUtf(p.hintId()),
			buf -> new HintToast(buf.readUtf()));

		@Override
		public Type<HintToast> type() {
			return TYPE;
		}
	}

	public record Welcome(boolean nearSettlement) implements CustomPacketPayload {
		public static final Type<Welcome> TYPE = CivPayloads.typeOf("welcome");
		public static final StreamCodec<RegistryFriendlyByteBuf, Welcome> CODEC = StreamCodec.of(
			(buf, p) -> buf.writeBoolean(p.nearSettlement()),
			buf -> new Welcome(buf.readBoolean()));

		@Override
		public Type<Welcome> type() {
			return TYPE;
		}
	}

	public record SelectSettlement(int villageId) implements CustomPacketPayload {
		public static final Type<SelectSettlement> TYPE = CivPayloads.typeOf("select_settlement");
		public static final StreamCodec<RegistryFriendlyByteBuf, SelectSettlement> CODEC = StreamCodec.of(
			(buf, p) -> buf.writeVarInt(p.villageId()),
			buf -> new SelectSettlement(buf.readVarInt()));

		@Override
		public Type<SelectSettlement> type() {
			return TYPE;
		}
	}

	public record TakePowder(int amount) implements CustomPacketPayload {
		public static final Type<TakePowder> TYPE = CivPayloads.typeOf("take_powder");
		public static final StreamCodec<RegistryFriendlyByteBuf, TakePowder> CODEC = StreamCodec.of(
			(buf, p) -> buf.writeVarInt(p.amount()),
			buf -> new TakePowder(buf.readVarInt()));

		@Override
		public Type<TakePowder> type() {
			return TYPE;
		}
	}

	public record ClaimLand(String districtKey) implements CustomPacketPayload {
		public static final int MAX_KEY_LENGTH = 64;
		public static final Type<ClaimLand> TYPE = CivPayloads.typeOf("claim_land");
		public static final StreamCodec<RegistryFriendlyByteBuf, ClaimLand> CODEC = StreamCodec.of(
			(buf, p) -> buf.writeUtf(p.districtKey(), MAX_KEY_LENGTH),
			buf -> new ClaimLand(buf.readUtf(MAX_KEY_LENGTH)));

		@Override
		public Type<ClaimLand> type() {
			return TYPE;
		}
	}

	public record RenameKingdom(String name) implements CustomPacketPayload {
		public static final Type<RenameKingdom> TYPE = CivPayloads.typeOf("rename_kingdom");
		public static final StreamCodec<RegistryFriendlyByteBuf, RenameKingdom> CODEC = StreamCodec.of(
			(buf, p) -> buf.writeUtf(p.name()),
			buf -> new RenameKingdom(buf.readUtf()));

		@Override
		public Type<RenameKingdom> type() {
			return TYPE;
		}
	}

	public record SetKingdomColour(int colour) implements CustomPacketPayload {
		public static final Type<SetKingdomColour> TYPE = CivPayloads.typeOf("set_kingdom_colour");
		public static final StreamCodec<RegistryFriendlyByteBuf, SetKingdomColour> CODEC = StreamCodec.of(
			(buf, p) -> buf.writeInt(p.colour()),
			buf -> new SetKingdomColour(buf.readInt()));

		@Override
		public Type<SetKingdomColour> type() {
			return TYPE;
		}
	}

	public record SetBanner(Banner banner) implements CustomPacketPayload {
		public static final Type<SetBanner> TYPE = CivPayloads.typeOf("set_banner");
		public static final StreamCodec<RegistryFriendlyByteBuf, SetBanner> CODEC = StreamCodec.of(
			(buf, p) -> RealmPartCodec.writeBanner(buf, p.banner()),
			buf -> new SetBanner(RealmPartCodec.readBanner(buf)));

		@Override
		public Type<SetBanner> type() {
			return TYPE;
		}
	}

	public record PayFine(int kingdomId) implements CustomPacketPayload {
		public static final Type<PayFine> TYPE = CivPayloads.typeOf("pay_fine");
		public static final StreamCodec<RegistryFriendlyByteBuf, PayFine> CODEC = StreamCodec.of(
			(buf, p) -> buf.writeVarInt(p.kingdomId()),
			buf -> new PayFine(buf.readVarInt()));

		@Override
		public Type<PayFine> type() {
			return TYPE;
		}
	}

	public record StartResearch(String topicId) implements CustomPacketPayload {
		public static final Type<StartResearch> TYPE = CivPayloads.typeOf("start_research");
		public static final StreamCodec<RegistryFriendlyByteBuf, StartResearch> CODEC = StreamCodec.of(
			(buf, p) -> buf.writeUtf(p.topicId()),
			buf -> new StartResearch(buf.readUtf()));

		@Override
		public Type<StartResearch> type() {
			return TYPE;
		}
	}

	public record CancelResearch(String topicId) implements CustomPacketPayload {
		public static final Type<CancelResearch> TYPE = CivPayloads.typeOf("cancel_research");
		public static final StreamCodec<RegistryFriendlyByteBuf, CancelResearch> CODEC = StreamCodec.of(
			(buf, p) -> buf.writeUtf(p.topicId()),
			buf -> new CancelResearch(buf.readUtf()));

		@Override
		public Type<CancelResearch> type() {
			return TYPE;
		}
	}

	public record SpeedUpResearch(int kingdomId) implements CustomPacketPayload {
		public static final Type<SpeedUpResearch> TYPE = CivPayloads.typeOf("speed_up_research");
		public static final StreamCodec<RegistryFriendlyByteBuf, SpeedUpResearch> CODEC = StreamCodec.of(
			(buf, p) -> buf.writeVarInt(p.kingdomId()),
			buf -> new SpeedUpResearch(buf.readVarInt()));

		@Override
		public Type<SpeedUpResearch> type() {
			return TYPE;
		}
	}

	public record MapFocus(int chunkX, int chunkZ) implements CustomPacketPayload {
		public static final Type<MapFocus> TYPE = CivPayloads.typeOf("map_focus");
		public static final StreamCodec<RegistryFriendlyByteBuf, MapFocus> CODEC = StreamCodec.of(
			(buf, focus) -> {
				buf.writeInt(focus.chunkX());
				buf.writeInt(focus.chunkZ());
			},
			buf -> new MapFocus(buf.readInt(), buf.readInt()));

		@Override
		public Type<MapFocus> type() {
			return TYPE;
		}
	}

	public record TerrainTiles(List<ForecastTile> tiles) implements CustomPacketPayload {
		public static final Type<TerrainTiles> TYPE = CivPayloads.typeOf("terrain_tiles");
		public static final StreamCodec<RegistryFriendlyByteBuf, TerrainTiles> CODEC = StreamCodec.of(
			(buf, terrain) -> RealmPartCodec.writeList(buf, terrain.tiles(), (b, tile) -> {
				b.writeInt(tile.key().x());
				b.writeInt(tile.key().z());
				RealmPartCodec.writeRleBytes(b, tile.cells());
			}),
			buf -> new TerrainTiles(RealmPartCodec.readList(buf, b -> new ForecastTile(
				new TileKey(b.readInt(), b.readInt()),
				RealmPartCodec.readRleBytes(b, ForecastTile.CELLS * ForecastTile.CELLS)))));

		@Override
		public Type<TerrainTiles> type() {
			return TYPE;
		}
	}

	public record ResourceBar(Optional<ResourceTally> tally) implements CustomPacketPayload {
		public static final Type<ResourceBar> TYPE = CivPayloads.typeOf("resource_bar");
		public static final StreamCodec<RegistryFriendlyByteBuf, ResourceBar> CODEC = StreamCodec.of(
			(buf, bar) -> RealmPartCodec.writeOptional(buf, bar.tally(), (b, t) -> {
				b.writeVarLong(t.coins());
				b.writeVarLong(t.food());
				b.writeVarLong(t.foodEatenPerDay());
				b.writeVarLong(t.wood());
				b.writeVarLong(t.ore());
				b.writeVarLong(t.metal());
				b.writeVarLong(t.stored());
				b.writeVarLong(t.capacity());
			}),
			buf -> new ResourceBar(RealmPartCodec.readOptional(buf, b -> new ResourceTally(b.readVarLong(),
				b.readVarLong(), b.readVarLong(), b.readVarLong(), b.readVarLong(), b.readVarLong(), b.readVarLong(),
				b.readVarLong()))));

		@Override
		public Type<ResourceBar> type() {
			return TYPE;
		}
	}

	private RealmPayloads() {
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(RealmDelta.TYPE, RealmDelta.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(ReputationView.TYPE, ReputationView.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(ActionResult.TYPE, ActionResult.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(BuildingToast.TYPE, BuildingToast.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(HintToast.TYPE, HintToast.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Welcome.TYPE, Welcome.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(CoronationOffer.TYPE, CoronationOffer.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(CoronationResult.TYPE, CoronationResult.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(CoronationConfirm.TYPE, CoronationConfirm.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(RealmOpen.TYPE, RealmOpen.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(RealmClose.TYPE, RealmClose.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SetJobTarget.TYPE, SetJobTarget.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SetJobOverride.TYPE, SetJobOverride.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SetTaxRate.TYPE, SetTaxRate.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SetAutoGrowth.TYPE, SetAutoGrowth.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(ChangeComplex.TYPE, ChangeComplex.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(BuildRequest.TYPE, BuildRequest.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(UpgradeRequest.TYPE, UpgradeRequest.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(DemolishRequest.TYPE, DemolishRequest.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(RepairRequest.TYPE, RepairRequest.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(RepairAllRequest.TYPE, RepairAllRequest.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(OrderLine.TYPE, OrderLine.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(LineAction.TYPE, LineAction.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(DealAction.TYPE, DealAction.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(BuyTrain.TYPE, BuyTrain.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SetTrainOrder.TYPE, SetTrainOrder.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SetTrainStops.TYPE, SetTrainStops.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SelectSettlement.TYPE, SelectSettlement.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(TakePowder.TYPE, TakePowder.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(ClaimLand.TYPE, ClaimLand.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(RenameKingdom.TYPE, RenameKingdom.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SetKingdomColour.TYPE, SetKingdomColour.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SetBanner.TYPE, SetBanner.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(PayFine.TYPE, PayFine.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(StartResearch.TYPE, StartResearch.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(CancelResearch.TYPE, CancelResearch.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SpeedUpResearch.TYPE, SpeedUpResearch.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(MapFocus.TYPE, MapFocus.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(TerrainTiles.TYPE, TerrainTiles.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(ResourceBar.TYPE, ResourceBar.CODEC);
	}
}
