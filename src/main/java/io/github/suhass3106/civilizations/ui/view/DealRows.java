package io.github.suhass3106.civilizations.ui.view;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.War;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.rail.BridgeOffer;
import io.github.suhass3106.civilizations.sim.rail.RailDeal;
import io.github.suhass3106.civilizations.sim.rail.RailDeals;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailOrders;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.ui.view.ViewPart.DealButton;
import io.github.suhass3106.civilizations.ui.view.ViewPart.DealRow;
import io.github.suhass3106.civilizations.ui.view.ViewPart.DealVerb;
import io.github.suhass3106.civilizations.ui.view.ViewPart.Words;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.DoubleStream;
import java.util.stream.Stream;

public final class DealRows {
	private static final int SHARE_STEP = 10;
	private static final long FEE_STEP = 100;
	private static final double ROUTE_STEP = 32;
	private static final String PREFIX = "civilizations.rail.deal.";

	private DealRows() {
	}

	public static List<DealRow> of(CivWorldState state, int villageId) {
		return Kingdoms.of(state, villageId).map(own -> state.rail.deals.stream()
			.filter(deal -> deal.party(own.id).isPresent() && !isWaitingForItsRoute(state, deal))
			.map(deal -> row(state, deal, own))
			.toList()).orElse(List.of());
	}

	public static List<Village> abroad(CivWorldState state, int villageId) {
		return Kingdoms.of(state, villageId).map(own -> state.villages.stream()
			.filter(village -> Kingdoms.of(state, village.id)
				.filter(other -> other != own && !Wars.atWar(state, own.id, other.id)).isPresent())
			.filter(village -> !RailOrders.stationNodes(state, village.id).isEmpty())
			.toList()).orElse(List.of());
	}

	private static boolean isWaitingForItsRoute(CivWorldState state, RailDeal deal) {
		return deal.stage == RailDeal.Stage.PROPOSED && !RailDeals.isAnswerable(state, deal);
	}

	private static DealRow row(CivWorldState state, RailDeal deal, Kingdom own) {
		List<Words> info = new ArrayList<>();
		List<DealButton> buttons = new ArrayList<>();
		info.add(words("title." + deal.stage.name().toLowerCase(java.util.Locale.ROOT), state.rail.edge(deal.edgeId)
			.map(edge -> RailOrders.lineName(state, edge)).orElse("?")));
		for (RailDeal.Party party : deal.parties) {
			String name = Kingdoms.byId(state, party.kingdomId()).map(kingdom -> kingdom.name).orElse("?");
			info.add(deal.stage == RailDeal.Stage.PROPOSED
				? words(party.agreed() ? "party_agreed" : "party_waiting", name, party.share(),
					RailDeals.due(state, deal, party.kingdomId()), party.fee())
				: words("party", name, party.share()));
		}
		info.add(words(deal.soldiers ? "soldiers_yes" : "soldiers_no"));
		switch (deal.stage) {
			case PROPOSED -> proposal(state, deal, own, info, buttons);
			case RUNNING -> running(state, deal, own, info, buttons);
			case CLOSED -> info.add(words("closed_hint"));
		}
		return new DealRow(deal.id, info, buttons,
			deal.stage == RailDeal.Stage.PROPOSED ? route(state, deal) : List.of());
	}

	private static List<Pos> route(CivWorldState state, RailDeal deal) {
		return state.rail.edge(deal.edgeId).filter(edge -> !edge.segments.isEmpty()).map(edge -> {
			RailSpline line = edge.spline();
			return DoubleStream.concat(
					DoubleStream.iterate(0, s -> s < line.length(), s -> s + ROUTE_STEP), DoubleStream.of(line.length()))
				.mapToObj(s -> Pos.containing(line.sampleAt(s))).toList();
		}).orElse(List.of());
	}

	private static void proposal(CivWorldState state, RailDeal deal, Kingdom own, List<Words> info,
			List<DealButton> buttons) {
		RailDeal.Party party = deal.party(own.id).orElseThrow();
		info.add(words("price", RailDeals.total(state, deal), deal.tracks));
		if (!party.agreed()) {
			buttons.add(button(DealVerb.ACCEPT, 0, 0, words("accept")));
		}
		buttons.add(button(DealVerb.REFUSE, 0, 0, words("refuse")));
		buttons.add(soldiers(deal));
		if (!deal.ends().contains(party)) {
			buttons.add(button(DealVerb.FEE, 0, party.fee() + FEE_STEP, words("fee_more", FEE_STEP)));
			buttons.add(button(DealVerb.FEE, 0, Math.max(0, party.fee() - FEE_STEP), words("fee_less", FEE_STEP)));
			return;
		}
		buttons.add(button(DealVerb.SHARE, own.id, party.share() + SHARE_STEP, words("share_more", SHARE_STEP)));
		buttons.add(button(DealVerb.SHARE, own.id, party.share() - SHARE_STEP, words("share_less", SHARE_STEP)));
		state.rail.edge(deal.edgeId).stream().flatMap(edge -> edge.quotes.stream())
			.filter(quote -> quote.bridge() == BridgeOffer.AS_WIDE_AS_THE_TRACKS && quote.tracks() != deal.tracks)
			.forEach(quote -> buttons.add(button(DealVerb.TRACKS, 0, quote.tracks(), words("tracks", quote.tracks()))));
		if (state.rail.edge(deal.edgeId).filter(edge -> !RailDeals.isReopening(edge)).isPresent()) {
			stations(state, own).filter(village -> village.id != party.villageId()).forEach(village ->
				buttons.add(button(DealVerb.STATION, village.id, 0, words("station", village.name))));
		}
	}

	private static void running(CivWorldState state, RailDeal deal, Kingdom own, List<Words> info,
			List<DealButton> buttons) {
		buttons.add(soldiers(deal));
		stations(state, own).forEach(village -> {
			boolean isOpen = deal.openStations.contains(village.id);
			buttons.add(button(DealVerb.OPEN, village.id, isOpen ? 0 : 1,
				words(isOpen ? "station_close" : "station_open", village.name)));
		});
		deal.passages.stream().filter(passage -> passage.hostId() == own.id).forEach(passage -> {
			Optional<War> war = state.military.wars.stream().filter(w -> w.id == passage.warId()).findFirst();
			String guest = Kingdoms.byId(state, passage.guestId()).map(kingdom -> kingdom.name).orElse("?");
			if (war.isPresent()) {
				info.add(words("passage_" + passage.answer().name().toLowerCase(java.util.Locale.ROOT), guest));
				buttons.add(button(DealVerb.ALLOW_PASSAGE, passage.warId(), 0, words("allow", guest)));
				buttons.add(button(DealVerb.REFUSE_PASSAGE, passage.warId(), 0, words("deny", guest)));
			}
		});
	}

	private static Stream<Village> stations(CivWorldState state, Kingdom own) {
		return own.villageIds.stream().flatMap(id -> Villages.byId(state, id).stream())
			.filter(village -> !RailOrders.stationNodes(state, village.id).isEmpty());
	}

	private static DealButton soldiers(RailDeal deal) {
		return button(DealVerb.SOLDIERS, 0, deal.soldiers ? 0 : 1,
			words(deal.soldiers ? "soldiers_stop" : "soldiers_start"));
	}

	private static DealButton button(DealVerb verb, int target, long value, Words label) {
		return new DealButton(label, verb, target, value);
	}

	private static Words words(String key, Object... args) {
		return new Words(PREFIX + key, Arrays.stream(args).map(String::valueOf).toList());
	}
}
