package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.growth.Need;
import io.github.suhass3106.civilizations.sim.kingdom.war.Occupation;
import io.github.suhass3106.civilizations.sim.rail.BridgeOffer;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailOrders;
import io.github.suhass3106.civilizations.sim.rail.RailPaths;
import io.github.suhass3106.civilizations.sim.rail.Stations;
import java.util.Optional;

final class KingRail {
	private KingRail() {
	}

	static Optional<KingOrder> order(CivWorldState state, Kingdom king, Village capital, long day,
			KingdomSettings settings) {
		long available = capital.treasury.balance() - KingTrade.RESERVE;
		if (available <= 0 || day - king.lastLineDay < settings.lineGapDays()) {
			return Optional.empty();
		}
		RailEdge offer = null;
		for (RailEdge line : state.rail.edges) {
			if (line.kind != EdgeKind.MAIN || line.isASiding() || !king.villageIds.contains(line.ownerVillageId)
					|| line.status.isDead()) {
				continue;
			}
			if (line.status == EdgeStatus.QUOTED && line.ownerVillageId == capital.id && line.ordered.isEmpty()) {
				offer = line;
			} else if (line.status != EdgeStatus.ACTIVE || line.laying > 0 || line.ordered.isPresent()) {
				return Optional.empty();
			}
		}
		if (offer != null) {
			int id = offer.id;
			return offer.quote(1, BridgeOffer.AS_WIDE_AS_THE_TRACKS, state.lastTick)
				.filter(price -> price.total() <= available).map(price -> new KingOrder.BuildLine(id, 1));
		}
		for (Village post : state.villages) {
			if (post.kind == VillageKind.OUTPOST && king.villageIds.contains(post.id)) {
				Optional<KingOrder> order = Claims.payer(state, post).filter(parent -> king.villageIds.contains(parent.id))
					.flatMap(parent -> connect(state, parent, post));
				if (order.isPresent()) {
					return order;
				}
			}
		}
		return Occupation.towns(state, king).stream().filter(town -> town.id != capital.id)
			.flatMap(town -> connect(state, capital, town).stream()).findFirst();
	}

	private static Optional<KingOrder> connect(CivWorldState state, Village from, Village to) {
		boolean start = !RailOrders.stationNodes(state, from.id).isEmpty();
		boolean end = !RailOrders.stationNodes(state, to.id).isEmpty();
		if (start && end) {
			return RailPaths.reachable(state.rail, from.id, to.id) ? Optional.empty()
				: Optional.of(new KingOrder.Survey(from.id, to.id));
		}
		if (!start && !canBuild(from, from) || !end && !canBuild(to, to.kind == VillageKind.OUTPOST ? from : to)) {
			return Optional.empty();
		}
		return Optional.of(new KingOrder.AskFor(start ? to.id : from.id, Need.WANTED_BUILDING, Building.TRAIN_STATION));
	}

	private static boolean canBuild(Village place, Village payer) {
		return place.autoGrowth && payer.hasBuilding(Building.TOWN_HALL) && !Stations.isBuiltOrOrdered(place);
	}
}
