package io.github.suhass3106.civilizations.sim.kingdom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.persist.RailCodecs;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.DailyStep;
import io.github.suhass3106.civilizations.sim.NameGenerator;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.growth.Need;
import io.github.suhass3106.civilizations.sim.growth.FullTowns;
import io.github.suhass3106.civilizations.sim.construction.CoinsCost;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.BridgeOffer;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.Joints;
import io.github.suhass3106.civilizations.sim.rail.LineQuote;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNode;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import io.github.suhass3106.civilizations.sim.rail.train.Trains;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class KingRailTest {
	private final CivWorldState state = new CivWorldState();
	private final Kingdom king = new Kingdom(1);
	private final Village capital = place(1);
	private final Village town = place(2);
	private final Village post = place(3);

	KingRailTest() {
		state.kingdoms.add(king);
		king.capitalId = capital.id;
		capital.treasury.deposit(1500);
		post.kind = VillageKind.OUTPOST;
		post.parentId = town.id;
	}

	private Village place(int id) {
		Village place = new Village(id, "Place", new Pos(id * 400, 64, 0), id);
		place.autoGrowth = true;
		state.villages.add(place);
		king.villageIds.add(id);
		state.rail.nodes.add(new RailNode(state.rail.newId(), new Vec3d(place.centre.x(), 64, 0),
			CardinalDir.EAST, id, 1));
		return place;
	}

	private Optional<KingOrder> order(long day) {
		return KingRail.order(state, king, capital, day, KingdomSettings.defaults(), RailSettings.defaults());
	}

	@Test
	void theStationWaitsForHousing() {
		state.rail.nodes.remove(1);
		town.buildings.add(new Building(1, Building.TOWN_HALL, 1, town.centre, 0, Set.of(), 0, 4));
		capital.treasury.deposit(1000);
		KingOrder station = new KingOrder.AskFor(town.id, Need.WANTED_BUILDING, Building.TRAIN_STATION);
		assertEquals(station, order(1).orElseThrow());
		KingView view = new KingView(Optional.empty(), SimConfig.defaults());
		assertTrue(KingAi.decide(state, king, view, 1).stream().noneMatch(station::equals));
	}

	@Test
	void theParentMustHaveAHallBeforeThePostCanHaveAStation() {
		state.rail.nodes.removeLast();
		assertEquals(new KingOrder.Survey(1, 2), order(1).orElseThrow());
		town.buildings.add(new Building(1, Building.TOWN_HALL, 1, town.centre, 0, Set.of(), 0, 4));
		assertEquals(new KingOrder.Survey(1, 2), order(1).orElseThrow());
		capital.treasury.deposit(1000);
		assertEquals(new KingOrder.AskFor(3, Need.WANTED_BUILDING, Building.TRAIN_STATION), order(1).orElseThrow());
		KingOrders.daily(state, 1, SimConfig.defaults(), KingdomSettings.defaults());
		DailyStep.run(post, town, SimConfig.defaults(), new NameGenerator(post.seed), 1);
		assertEquals(Need.WANTED_BUILDING, post.need);
		assertEquals(Building.TRAIN_STATION, post.wantedBuilding);
		FullTowns.noPlace(post, Building.TRAIN_STATION, 1);
		assertEquals(new KingOrder.Survey(1, 2), order(2).orElseThrow());
	}

	@Test
	void theCapitalSendsTheMissingCoinsToTheParent() {
		post.need = Need.WANTED_BUILDING;
		KingSupply.payForTheWishOfTheKing(state, post, List.of(new CoinsCost(100)), SimConfig.defaults());
		assertEquals(100 + SimConfig.defaults().growthReserve(), town.treasury.balance());
		assertEquals(0, post.treasury.balance());
	}

	@Test
	void thePostComesFirstAndTheKingKeepsHisReserve() {
		assertEquals(new KingOrder.Survey(2, 3), order(1).orElseThrow());
		KingOrders.daily(state, 1, SimConfig.defaults(), KingdomSettings.defaults());
		RailEdge line = state.rail.edges.getFirst();
		assertEquals(List.of(line.id), state.rail.surveys);
		var saved = RailCodecs.NETWORK.encodeStart(JsonOps.INSTANCE, state.rail).getOrThrow();
		assertEquals(state.rail, RailCodecs.NETWORK.parse(JsonOps.INSTANCE, saved).getOrThrow());
		assertTrue(order(2).isEmpty());
		line.status = EdgeStatus.QUOTED;
		line.quotes = List.of(new LineQuote(1, 500, 0, 0, 0, 0, Joints.NONE));
		capital.treasury.deposit(1500 - capital.treasury.balance());
		assertEquals(new KingOrder.BuildLine(line.id, 1, BridgeOffer.AS_WIDE_AS_THE_TRACKS), order(2).orElseThrow());
		capital.treasury.withdrawUpTo(1);
		assertTrue(order(2).isEmpty());
	}

	@Test
	void kingsBuildLinesForOneHundredDays() {
		capital.treasury.deposit(100000);
		Kingdom other = new Kingdom(2);
		other.capitalId = 4;
		for (int id = 4; id <= 6; id++) {
			place(id).treasury.deposit(100000);
			king.villageIds.remove(Integer.valueOf(id));
			other.villageIds.add(id);
		}
		state.kingdoms.add(other);
		for (RailNode node : state.rail.nodes) {
			RailEdge track = new RailEdge(state.rail.newId(), EdgeKind.THROAT, node.id(), node.id(),
				List.of(CubicBezier3D.line(node.position(), node.position().add(new Vec3d(55, 0, 0)))));
			track.stationVillageId = node.villageId();
			track.stationBuildingId = node.stationBuildingId();
			track.platformTrack = 0;
			track.status = EdgeStatus.ACTIVE;
			track.builtDistance = track.length();
			state.rail.edges.add(track);
		}
		for (int day = 1; day <= 100; day++) {
			KingOrders.daily(state, day, SimConfig.defaults(), KingdomSettings.defaults());
			Trains.advance(state, state.lastTick, state.lastTick + 1000, SimConfig.defaults(), RailSettings.defaults());
			state.lastTick += 1000;
			for (RailEdge line : state.rail.edges) {
				if (line.status == EdgeStatus.PLANNING) {
					line.setSegments(List.of(CubicBezier3D.line(state.rail.node(line.fromNode).orElseThrow().position(),
						state.rail.node(line.toNode).orElseThrow().position())));
					line.quotes = List.of(new LineQuote(1, 500, 0, 0, 0, state.lastTick, Joints.NONE));
					line.status = EdgeStatus.QUOTED;
				} else if (line.status == EdgeStatus.BUILDING) {
					line.builtDistance = line.length();
					line.status = EdgeStatus.ACTIVE;
				}
			}
		}
		assertEquals(4, state.rail.edges.stream().filter(edge -> edge.kind == EdgeKind.MAIN).count());
		assertEquals(4, state.rail.trains.size());
		assertTrue(state.rail.edges.stream().allMatch(RailEdge::open));
	}

	@Test
	void theKingOrdersAFlagThenBuildingsForTheBase() {
		king.personality = Personality.AGGRESSIVE;
		KingView view = new KingView(Optional.empty(), SimConfig.defaults(),
			io.github.suhass3106.civilizations.sim.research.TopicTree.EMPTY, Optional.of(post.centre), RailSettings.defaults());
		assertTrue(KingAi.decide(state, king, view, 50).contains(
			new KingOrder.PlantFlag(1, post.centre, VillageKind.COMPLEX)));
		post.kind = VillageKind.COMPLEX;
		assertTrue(KingAi.decide(state, king, view, 51).contains(
			new KingOrder.AskFor(post.id, Need.WANTED_BUILDING, "civilizations:bunkhouse")));
		KingOrders.daily(state, 51, SimConfig.defaults(), KingdomSettings.defaults());
		DailyStep.run(post, town, SimConfig.defaults(), new NameGenerator(post.seed), 51);
		assertEquals(Need.WANTED_BUILDING, post.need);
		assertEquals("civilizations:bunkhouse", post.wantedBuilding);
	}

	@Test
	void tenDaysMustPassAfterPayment() {
		king.lastLineDay = 4;
		assertTrue(order(13).isEmpty());
		assertTrue(order(14).isPresent());
	}
}
