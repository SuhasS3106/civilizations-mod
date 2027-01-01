package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.growth.Need;
import io.github.suhass3106.civilizations.sim.growth.FullTowns;
import io.github.suhass3106.civilizations.sim.kingdom.war.Occupation;
import io.github.suhass3106.civilizations.sim.rail.BridgeOffer;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailOrders;
import io.github.suhass3106.civilizations.sim.rail.RailPaths;
import io.github.suhass3106.civilizations.sim.rail.Stations;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import io.github.suhass3106.civilizations.sim.rail.plan.TrackWork;
import io.github.suhass3106.civilizations.sim.rail.train.RailTraffic;
import io.github.suhass3106.civilizations.sim.rail.train.TrainCargo;
import io.github.suhass3106.civilizations.sim.rail.train.TrainState;
import java.util.List;
import java.util.Optional;

final class KingRail {
	private KingRail() {
	}

	static void recordGoods(CivWorldState state, Kingdom king, long day, RailSettings settings) {
		for (TrainState train : state.rail.trains) {
			if (!king.villageIds.contains(train.villageId) || train.troops.isPresent()) {
				continue;
			}
			int at = train.service.stops().stream().flatMap(id -> Villages.byId(state, id).stream())
				.filter(stop -> TrainCargo.waiting(state, stop, train, settings))
				.mapToInt(stop -> stop.id).findFirst().orElse(TrainState.NONE);
			if (at != train.goodsAt) {
				train.goodsAt = at;
				train.goodsSince = day;
			}
		}
	}

	private static List<TrainState> trains(CivWorldState state, RailEdge line) {
		List<Integer> stops = RailTraffic.service(state.rail, line).stops();
		return state.rail.trains.stream().filter(train -> train.villageId == line.ownerVillageId)
			.filter(train -> train.troops.flatMap(TrainState.Troops::previous).orElse(train.service).stops().equals(stops))
			.toList();
	}

	static void resetWait(CivWorldState state, int id) {
		state.rail.edge(id).ifPresent(line -> trains(state, line).forEach(train -> {
			train.serviceTicks = 0;
			train.waitingTicks = 0;
		}));
	}

	static List<KingOrder> purchases(CivWorldState state, Kingdom king, long day, KingdomSettings settings) {
		return state.rail.edges.stream().filter(line -> line.kind == EdgeKind.MAIN && !line.isASiding()
			&& line.open() && king.villageIds.contains(line.ownerVillageId)).filter(line -> {
				List<TrainState> serving = trains(state, line);
				return serving.isEmpty() || serving.size() == 1 && serving.getFirst().goodsAt != TrainState.NONE
					&& day - serving.getFirst().goodsSince >= settings.goodsWaitDays() && RailTraffic.hasRoom(state.rail, line);
			}).<KingOrder>map(line -> new KingOrder.BuyTrain(line.id, line.ownerVillageId)).toList();
	}

	static Optional<KingOrder> order(CivWorldState state, Kingdom king, Village capital, long day,
			KingdomSettings settings, RailSettings rail) {
		long available = capital.treasury.balance() - KingTrade.RESERVE;
		if (available <= 0 || day - king.lastLineDay < settings.lineGapDays()) {
			return Optional.empty();
		}
		RailEdge offer = null;
		RailEdge busy = null;
		for (RailEdge line : state.rail.edges) {
			if (line.kind != EdgeKind.MAIN || line.isASiding() || !king.villageIds.contains(line.ownerVillageId)
					|| line.status.isDead()) {
				continue;
			}
			if (line.status == EdgeStatus.QUOTED && line.ownerVillageId == capital.id && line.ordered.isEmpty()
					&& state.rail.dealOn(line.id).isEmpty()) {
				offer = line;
			} else if (line.status != EdgeStatus.ACTIVE || line.isUnderWork() || line.waitsForAClearPlace()
					|| line.ordered.isPresent()) {
				return Optional.empty();
			} else if (line.open() && line.ownerVillageId == capital.id && RailOrders.canGrow(state.rail, line)
					&& RailOrders.mostTracks(state, line) > line.tracks) {
				List<TrainState> serving = trains(state, line);
				long wait = serving.stream().mapToLong(train -> train.waitingTicks).sum();
				long time = serving.stream().mapToLong(train -> train.serviceTicks).sum();
				if (wait > time * settings.trackWaitShare()) {
					busy = line;
				}
			}
		}
		if (offer != null) {
			int id = offer.id;
			return offer.quote(1, BridgeOffer.AS_WIDE_AS_THE_TRACKS, state.lastTick)
				.filter(price -> price.total() <= available).map(price -> new KingOrder.BuildLine(id, 1, price.bridge()));
		}
		if (busy != null) {
			int id = busy.id;
			int tracks = busy.tracks + 1;
			if (busy.quotes.isEmpty() || busy.hasExpiredQuotes(state.lastTick)) {
				return Optional.of(new KingOrder.SurveyTracks(id));
			}
			return busy.quotes.stream().filter(price -> price.tracks() == tracks && price.total() <= available)
				.min(java.util.Comparator.comparingLong(price -> price.total()))
				.map(price -> new KingOrder.BuildLine(id, tracks, price.bridge()));
		}
		for (Village post : state.villages) {
			if (post.kind == VillageKind.OUTPOST && king.villageIds.contains(post.id)) {
				Optional<KingOrder> order = Claims.payer(state, post).filter(parent -> king.villageIds.contains(parent.id))
					.flatMap(parent -> connect(state, parent, post, day, available, rail));
				if (order.isPresent()) {
					return order;
				}
			}
		}
		return Occupation.towns(state, king).stream().filter(town -> town.id != capital.id)
			.flatMap(town -> connect(state, capital, town, day, available, rail).stream()).findFirst()
			.or(() -> KingDeals.propose(state, king, settings));
	}

	private static Optional<KingOrder> connect(CivWorldState state, Village from, Village to, long day,
			long available, RailSettings rail) {
		boolean start = !RailOrders.stationNodes(state, from.id).isEmpty();
		boolean end = !RailOrders.stationNodes(state, to.id).isEmpty();
		if (start && end) {
			return RailOrders.hasDirectLine(state, from.id, to.id) || RailPaths.reachable(state.rail, from.id, to.id)
				? Optional.empty()
				: Optional.of(new KingOrder.Survey(from.id, to.id));
		}
		TrackWork estimate = new TrackWork(from.centre.horizontalDistance(to.centre), 0, 0, 0);
		if (RailOrders.cost(estimate, rail) > available || !start && !canBuild(from, from, day)
				|| !end && !canBuild(to, to.kind == VillageKind.OUTPOST ? from : to, day)) {
			return Optional.empty();
		}
		return Optional.of(new KingOrder.AskFor(start ? to.id : from.id, Need.WANTED_BUILDING, Building.TRAIN_STATION));
	}

	private static boolean canBuild(Village place, Village payer, long day) {
		return place.autoGrowth && payer.hasBuilding(Building.TOWN_HALL) && !Stations.isBuiltOrOrdered(place)
			&& FullTowns.canTry(place, Building.TRAIN_STATION, day);
	}
}
