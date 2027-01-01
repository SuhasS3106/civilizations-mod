package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.JobAssigner;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.construction.CoinsCost;
import io.github.suhass3106.civilizations.sim.construction.Cost;
import io.github.suhass3106.civilizations.sim.rail.RailOrders;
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
		daily(state, day, config, settings, topics, news, RailSettings.defaults());
	}

	public static void daily(CivWorldState state, long day, SimConfig config, KingdomSettings settings,
			TopicTree topics, LandNews news, RailSettings rail) {
		state.villages.stream().filter(v -> v.need != null && v.need.fromTheKing).forEach(v -> v.need = null);
		state.kingdoms.stream()
			.sorted(Comparator.comparingInt(k -> k.id))
			.filter(k -> !k.playerRuled())
			.forEach(k -> {
				KingSupply.daily(state, k);
				KingRail.recordGoods(state, k, day, rail);
				KingAi.decide(state, k, new KingView(news.flagSpot(k.id), config, topics), day, settings)
					.forEach(order -> apply(state, k, order, day, settings, topics, rail));
			});
	}

	private static void apply(CivWorldState state, Kingdom kingdom, KingOrder order, long day,
			KingdomSettings settings, TopicTree topics, RailSettings rail) {
		if (order instanceof KingOrder.SetTax tax) {
			Villages.byId(state, tax.villageId()).ifPresent(v -> v.taxRate = tax.rate());
		} else if (order instanceof KingOrder.SetTargets work) {
			Villages.byId(state, work.villageId()).ifPresent(v -> {
				v.jobTargets.putAll(work.targets());
				JobAssigner.assign(v);
			});
		} else if (order instanceof KingOrder.PlantFlag flag) {
			plantFlag(state, kingdom, flag, day, settings);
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
		} else if (order instanceof KingOrder.Survey survey) {
			if (RailOrders.orderBetween(state, kingdom.capitalId, survey.from(), survey.to()) instanceof RailOrders.Ordered line) {
				state.rail.surveys.add(line.edgeId());
			}
		} else if (order instanceof KingOrder.BuyTrain train) {
			TrainDispatch.buy(state, train.villageId(), train.edgeId(), List.of(CarKind.LOCOMOTIVE, CarKind.WAGON),
				settings.locomotivePrice(), settings.carPrice());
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

	private static void plantFlag(CivWorldState state, Kingdom kingdom, KingOrder.PlantFlag flag, long day,
			KingdomSettings settings) {
		int perSlot = settings.flagPerSlotKing();
		Flags.PlantOrder order = new Flags.PlantOrder(null, kingdom.id, flag.pos(), flag.sourceVillageId(), perSlot, day);
		List<Cost> price = List.of(new CoinsCost(perSlot * COINS_FOR_A_SLOT));
		Villages.byId(state, flag.sourceVillageId()).filter(payer -> Cost.canPayAll(price, payer)).ifPresent(payer -> {
			if (Flags.plant(state, order) instanceof FlagResult.Planted) {
				Cost.payAll(price, payer);
				kingdom.lastFlagDay = day;
			}
		});
	}
}
