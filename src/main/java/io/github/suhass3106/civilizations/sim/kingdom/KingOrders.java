package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.JobAssigner;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.kingdom.war.KingWar;
import io.github.suhass3106.civilizations.sim.military.battle.BattleRules;
import io.github.suhass3106.civilizations.sim.military.news.PlayerPlaces;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.construction.CoinsCost;
import io.github.suhass3106.civilizations.sim.construction.Cost;
import io.github.suhass3106.civilizations.sim.rail.RailOrders;
import io.github.suhass3106.civilizations.sim.rail.RailDeals;
import io.github.suhass3106.civilizations.sim.rail.RailDeal;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import io.github.suhass3106.civilizations.sim.rail.train.CarKind;
import io.github.suhass3106.civilizations.sim.rail.train.TrainDispatch;
import io.github.suhass3106.civilizations.sim.research.Research;
import io.github.suhass3106.civilizations.sim.research.TopicTree;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class KingOrders {
	private static final long COINS_FOR_A_SLOT = 10;

	private KingOrders() {
	}

	public static void daily(CivWorldState state, long day, SimConfig config, KingdomSettings settings) {
		daily(state, day, config, settings, TopicTree.EMPTY, LandNews.NONE);
	}

	public static void daily(CivWorldState state, long day, SimConfig config, KingdomSettings settings,
			TopicTree topics, LandNews news) {
		daily(state, day, config, settings, topics, news, RailSettings.defaults(), BattleRules.NONE.catalog(),
			PlayerPlaces.NOBODY);
	}

	public static void daily(CivWorldState state, long day, SimConfig config, KingdomSettings settings,
			TopicTree topics, LandNews news, RailSettings rail, MilitaryCatalog catalog, PlayerPlaces players) {
		state.villages.stream().filter(v -> v.need != null && v.need.fromTheKing).forEach(v -> v.need = null);
		state.kingdoms.stream()
			.sorted(Comparator.comparingInt(k -> k.id))
			.filter(k -> !k.playerRuled())
			.forEach(k -> {
				KingSupply.daily(state, k);
				KingRail.recordGoods(state, k, day, rail);
				var sites = news.foreignSites(k.id);
				Optional<Pos> base = sites.keySet().stream().sorted().flatMap(id -> Kingdoms.byId(state, id).stream())
					.filter(enemy -> KingWar.canEstablishBase(state, catalog, players, k, enemy, day))
					.map(enemy -> sites.get(enemy.id)).findFirst();
				KingAi.decide(state, k, new KingView(news.flagSpot(k.id), config, topics, base, rail), day, settings)
					.forEach(order -> apply(state, k, order, day, settings, topics, rail, config));
			});
	}

	private static void apply(CivWorldState state, Kingdom kingdom, KingOrder order, long day,
			KingdomSettings settings, TopicTree topics, RailSettings rail, SimConfig config) {
		if (order instanceof KingOrder.SetTax tax) {
			Villages.byId(state, tax.villageId()).ifPresent(v -> v.taxRate = tax.rate());
		} else if (order instanceof KingOrder.SetTargets work) {
			Villages.byId(state, work.villageId()).ifPresent(v -> {
				v.jobTargets.putAll(work.targets());
				JobAssigner.assign(v);
			});
		} else if (order instanceof KingOrder.PlantFlag flag) {
			plantFlag(state, kingdom, flag, day, settings, config);
		} else if (order instanceof KingOrder.AskFor wish) {
			Villages.byId(state, wish.villageId()).ifPresent(v -> {
				v.need = wish.need();
				v.wantedBuilding = wish.building();
			});
		} else if (order instanceof KingOrder.BuyMetal purchase) {
			Villages.byId(state, purchase.villageId()).ifPresent(v ->
				KingTrade.buyFromMarket(state, kingdom, v, purchase.amount()));
		} else if (order instanceof KingOrder.BuyGood purchase) {
			Villages.byId(state, purchase.villageId()).ifPresent(v -> {
				long available = v.treasury.balance() - KingTrade.RESERVE;
				long maxAmount = Math.min(purchase.amount(), available / purchase.unitPrice());
				if (maxAmount > 0) {
					KingTrade.tradeGood(state, kingdom, v, purchase.good(), maxAmount, purchase.unitPrice());
				}
			});
		} else if (order instanceof KingOrder.Propose offer) {
			if (RailDeals.propose(state, offer.from(), offer.to(), false) instanceof RailOrders.Ordered line
					&& state.rail.edge(line.edgeId()).filter(RailDeals::isReopening).isEmpty()) {
				state.rail.surveys.add(line.edgeId());
			}
		} else if (order instanceof KingOrder.Survey survey) {
			if (RailOrders.orderBetween(state, kingdom.capitalId, survey.from(), survey.to()) instanceof RailOrders.Ordered line) {
				state.rail.surveys.add(line.edgeId());
			}
		} else if (order instanceof KingOrder.BuyTrain train) {
			TrainDispatch.buy(state, train.villageId(), train.edgeId(), List.of(CarKind.LOCOMOTIVE, CarKind.WAGON),
				settings.trainLocomotivePrice(), settings.trainCarPrice());
		} else if (order instanceof KingOrder.SurveyTracks tracks) {
			state.rail.surveys.add(tracks.edgeId());
		} else if (order instanceof KingOrder.BuildLine line) {
			if (RailOrders.confirm(state, line.edgeId(), line.tracks(), line.bridge(), rail, state.lastTick)
					instanceof RailOrders.Confirmed) {
				kingdom.lastLineDay = day;
				KingRail.resetWait(state, line.edgeId());
			}
		} else if (order instanceof KingOrder.Research research) {
			Research.start(state, topics, kingdom.id, research.topicId());
		}
	}

	static void reply(CivWorldState state, RailDeal deal, Kingdom king, KingOrder.Reply reply, RailSettings settings) {
		switch (reply) {
			case KingOrder.Accept accepted -> RailDeals.accept(state, deal.id, king.id, settings);
			case KingOrder.Refuse refused -> RailDeals.refuse(state, deal.id, king.id);
			case KingOrder.CrossingFee fee -> RailDeals.askFee(state, deal.id, king.id, fee.coins());
			case KingOrder.Counter counter -> RailDeals.setShare(state, deal.id, king.id, king.id, counter.percent());
		}
	}

	private static void plantFlag(CivWorldState state, Kingdom kingdom, KingOrder.PlantFlag flag, long day,
			KingdomSettings settings, SimConfig config) {
		int perSlot = settings.flagPerSlotKing();
		int radius = flag.kind() == VillageKind.COMPLEX ? config.complex().radius() : config.initialBuildRadius();
		Flags.PlantOrder order = new Flags.PlantOrder(null, kingdom.id, flag.pos(), flag.sourceVillageId(), perSlot,
			day, flag.kind(), radius);
		List<Cost> price = List.of(new CoinsCost(perSlot * COINS_FOR_A_SLOT));
		Villages.byId(state, flag.sourceVillageId()).filter(payer -> Cost.canPayAll(price, payer)).ifPresent(payer -> {
			if (Flags.plant(state, order) instanceof FlagResult.Planted) {
				Cost.payAll(price, payer);
				kingdom.lastFlagDay = day;
			}
		});
	}
}
