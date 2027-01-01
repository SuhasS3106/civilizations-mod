package io.github.suhass3106.civilizations.realm;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.network.PayloadGuard;
import io.github.suhass3106.civilizations.network.RealmPayloads.ActionResult;
import io.github.suhass3106.civilizations.network.RealmPayloads.BuyTrain;
import io.github.suhass3106.civilizations.network.RealmPayloads.DealAction;
import io.github.suhass3106.civilizations.network.RealmPayloads.LineAction;
import io.github.suhass3106.civilizations.network.RealmPayloads.LineVerb;
import io.github.suhass3106.civilizations.network.RealmPayloads.OrderLine;
import io.github.suhass3106.civilizations.network.RealmPayloads.SetTrainOrder;
import io.github.suhass3106.civilizations.network.RealmPayloads.SetTrainStops;
import io.github.suhass3106.civilizations.rail.RailRoutePlanner;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Right;
import io.github.suhass3106.civilizations.sim.rail.BridgeOffer;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailDeals;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailOrders;
import io.github.suhass3106.civilizations.sim.rail.train.TrainDispatch;
import io.github.suhass3106.civilizations.sim.rail.train.TrainState;
import io.github.suhass3106.civilizations.ui.view.RailLines;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class RailRequests {
	public static final int MAX_CARS = 24;
	public static final long MAX_ORDER = 1_000_000;
	private static final int MAX_ITEM_ID = 128;

	private RailRequests() {
	}

	static void register() {
		ServerPlayNetworking.registerGlobalReceiver(OrderLine.TYPE, (p, c) ->
			RealmRequests.reply(c.player(), orderLine(c.player(), p)));
		ServerPlayNetworking.registerGlobalReceiver(DealAction.TYPE, (p, c) ->
			RealmRequests.reply(c.player(), DealRequests.act(c.player(), p)));
		ServerPlayNetworking.registerGlobalReceiver(LineAction.TYPE, (p, c) ->
			RealmRequests.reply(c.player(), lineAction(c.player(), p)));
		ServerPlayNetworking.registerGlobalReceiver(BuyTrain.TYPE, (p, c) ->
			RealmRequests.reply(c.player(), buyTrain(c.player(), p)));
		ServerPlayNetworking.registerGlobalReceiver(SetTrainOrder.TYPE, (p, c) ->
			RealmRequests.reply(c.player(), setTrainOrder(c.player(), p)));
		ServerPlayNetworking.registerGlobalReceiver(SetTrainStops.TYPE, (p, c) ->
			RealmRequests.reply(c.player(), setTrainStops(c.player(), p)));
	}

	public static Optional<ActionResult> orderLine(ServerPlayer player, OrderLine request) {
		return RealmRequests.withVillage(player, Right.TRAINS, village -> {
			CivServer civ = CivServer.get(player.level().getServer());
			if (!inRealm(civ.state(), village, request.fromVillageId())
					|| !inRealm(civ.state(), village, request.toVillageId())) {
				return BuildActions.fail("civilizations.message.rail_not_yours");
			}
			return switch (RailOrders.orderBetween(civ.state(), village.id, request.fromVillageId(),
					request.toVillageId())) {
				case RailOrders.Refused refused -> refused(refused.reason());
				case RailOrders.Ordered ordered -> {
					RailRoutePlanner.submit(player.level().getServer(), civ, ordered.edgeId());
					yield BuildActions.done("civilizations.message.line_ordered");
				}
			};
		});
	}

	public static Optional<ActionResult> lineAction(ServerPlayer player, LineAction request) {
		return RealmRequests.withVillage(player, Right.TRAINS, village -> {
			CivServer civ = CivServer.get(player.level().getServer());
			if (request.verb() == LineVerb.BUILD && civ.state().rail.edge(request.edgeId()).isEmpty()) {
				return BuildActions.fail("civilizations.message.line_not_quoted");
			}
			Optional<RailEdge> edge = ownLine(civ.state(), village, request.edgeId());
			if (edge.isEmpty()) {
				return BuildActions.fail("civilizations.message.rail_not_yours");
			}
			return switch (request.verb()) {
				case CANCEL -> cancel(civ, edge.get());
				case RESUME -> resume(civ, edge.get());
				case BUILD -> confirm(civ, edge.get(), request.tracks(), BridgeOffer.AS_WIDE_AS_THE_TRACKS);
				case KEEP_THE_BRIDGE -> confirm(civ, edge.get(), request.tracks(), BridgeOffer.OLD_BRIDGE);
				case BUILD_A_WIDER_BRIDGE -> confirm(civ, edge.get(), request.tracks(), BridgeOffer.ROOM_FOR_ONE_MORE);
				case ASK_FOR_TRACKS -> askForTracks(player.level().getServer(), civ, edge.get());
			};
		});
	}

	private static ActionResult confirm(CivServer civ, RailEdge edge, int tracks, BridgeOffer bridge) {
		return answer(edge, RailOrders.confirm(civ.state(), edge.id, tracks, bridge, civ.railSettings(),
			civ.state().lastTick));
	}

	private static ActionResult askForTracks(MinecraftServer server, CivServer civ, RailEdge edge) {
		if (!RailOrders.canGrow(civ.state().rail, edge) || RailOrders.mostTracks(civ.state(), edge) <= edge.tracks) {
			return BuildActions.fail("civilizations.message.line_cannot_grow");
		}
		RailRoutePlanner.surveyTracks(server, civ, edge);
		return BuildActions.done("civilizations.message.line_survey");
	}

	private static ActionResult cancel(CivServer civ, RailEdge edge) {
		if (!RailOrders.canCancel(edge)) {
			return BuildActions.fail("civilizations.message.line_open");
		}
		long refund = RailOrders.cancel(civ.state(), edge.id);
		return refund > 0
			? new ActionResult(true, "civilizations.message.line_cancelled_refund", List.of(Long.toString(refund)))
			: BuildActions.done("civilizations.message.line_cancelled");
	}

	private static ActionResult resume(CivServer civ, RailEdge edge) {
		if (edge.status != EdgeStatus.BLOCKED) {
			return BuildActions.fail("civilizations.message.line_not_blocked");
		}
		civ.railResumes().add(edge.id);
		return BuildActions.done("civilizations.message.line_resumed");
	}

	private static ActionResult answer(RailEdge edge, RailOrders.ConfirmResult result) {
		return switch (result) {
			case RailOrders.Confirmed confirmed -> new ActionResult(true, edge.ordered.isPresent()
				? "civilizations.message.line_waits" : "civilizations.message.line_building",
				List.of(String.valueOf(confirmed.cost())));
			case RailOrders.CannotPay cannot -> BuildActions.fail("civilizations.message.line_cannot_pay",
				String.valueOf(cannot.cost()), String.valueOf(cannot.balance()));
			case RailOrders.NotQuoted notQuoted -> BuildActions.fail("civilizations.message.line_not_quoted");
		};
	}

	public static Optional<ActionResult> buyTrain(ServerPlayer player, BuyTrain request) {
		return RealmRequests.withVillage(player, Right.TRAINS, village -> {
			CivServer civ = CivServer.get(player.level().getServer());
			Optional<RailEdge> edge = ownLine(civ.state(), village, request.edgeId());
			if (edge.isEmpty()) {
				return BuildActions.fail("civilizations.message.rail_not_yours");
			}
			if (request.cars().size() > MAX_CARS) {
				return BuildActions.fail("civilizations.message.train_too_many_cars", String.valueOf(MAX_CARS));
			}
			return switch (TrainDispatch.buy(civ.state(), buyer(civ.state(), village, edge.get()), edge.get().id,request.cars(), CivilizationsMod.CONFIG.trainLocomotivePrice(), CivilizationsMod.CONFIG.trainCarPrice())) {
				case TrainDispatch.Refused refused -> refused(refused.reason());
				case TrainDispatch.Bought bought ->
					new ActionResult(true, "civilizations.message.train_bought", List.of(String.valueOf(bought.trainId())));
			};
		});
	}

	public static Optional<ActionResult> setTrainStops(ServerPlayer player, SetTrainStops request) {
		return RealmRequests.withVillage(player, Right.TRAINS, village -> {
			CivWorldState state = CivServer.get(player.level().getServer()).state();
			Optional<TrainState> train = ownTrain(state, village, request.trainId());
			if (train.isEmpty() || !request.stops().stream()
					.allMatch(stop -> RailDeals.mayStop(state, train.get().villageId, stop))) {
				return BuildActions.fail("civilizations.message.rail_not_yours");
			}
			return TrainDispatch.setStops(state, train.get(), request.stops()).map(RailRequests::refused)
				.orElseGet(() -> BuildActions.done("civilizations.message.train_stops_set"));
		});
	}

	private static Optional<TrainState> ownTrain(CivWorldState state, Village village, int trainId) {
		return state.rail.train(trainId).filter(train -> train.troops.isEmpty() && inRealm(state, village, train.villageId));
	}

	public static Optional<ActionResult> setTrainOrder(ServerPlayer player, SetTrainOrder request) {
		return RealmRequests.withVillage(player, Right.TRAINS, village -> {
			CivServer civ = CivServer.get(player.level().getServer());
			Optional<TrainState> train = ownTrain(civ.state(), village, request.trainId());
			if (train.isEmpty()) {
				return BuildActions.fail("civilizations.message.rail_not_yours");
			}
			if (!PayloadGuard.isTextAllowed(request.item()) || !knownItem(request.item()) || request.count() < 0 || request.count() > MAX_ORDER) {
				return BuildActions.fail("civilizations.message.bad_train_order");
			}
			if (request.count() == 0) {
				train.get().orders.remove(request.item());
			} else {
				train.get().orders.put(request.item(), request.count());
			}
			return BuildActions.done("civilizations.message.train_order_set");
		});
	}

	private static Optional<RailEdge> ownLine(CivWorldState state, Village village, int edgeId) {
		return state.rail.edge(edgeId)
			.filter(e -> e.kind == EdgeKind.MAIN
				&& (inRealm(state, village, e.ownerVillageId) || RailDeals.isPartnerLine(state, e, village.id)));
	}

	private static int buyer(CivWorldState state, Village village, RailEdge line) {
		int far = state.rail.villageOf(line.toNode);
		if (inRealm(state, village, line.ownerVillageId)) {
			return line.ownerVillageId;
		}
		return inRealm(state, village, far) ? far : state.rail.villageOf(line.fromNode);
	}

	private static boolean inRealm(CivWorldState state, Village village, int villageId) {
		return RailLines.realm(state, village.id).contains(villageId);
	}

	private static boolean knownItem(String item) {
		if (item.isEmpty() || item.length() > MAX_ITEM_ID) {
			return false;
		}
		Identifier id = Identifier.tryParse(item);
		return id != null && BuiltInRegistries.ITEM.containsKey(id);
	}

	static ActionResult refused(String reason) {
		return new ActionResult(false, "civilizations.message.rail_refused", List.of(reason));
	}
}
