package io.github.suhass3106.civilizations.sim.kingdom.war;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.economy.FactoryStep;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.economy.TownWork;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.Personality;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.BattleSide;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.battle.BattleReport;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.military.battle.FarBattle;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNode;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.train.CarKind;
import io.github.suhass3106.civilizations.sim.rail.train.TrainDispatch;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class Plan22DecisionsTest {
	@Test
	void easyVictoryThresholdIs75Percent() {
		CivWorldState state = new CivWorldState();
		Kingdom a = Kingdoms.create(state, "Arden", 0xFFFFFF);
		Kingdom b = Kingdoms.create(state, "Brenn", 0x000000);
		a.personality = Personality.AGGRESSIVE;
		assertEquals(Optional.of(WarReason.WEAKNESS), WarReason.of(state, a, b, 0.75));
		assertEquals(Optional.empty(), WarReason.of(state, a, b, 0.74));
	}

	@Test
	void battleEndsAfterThreeMinutesWithoutHitAndHitResetsClock() {
		CivWorldState state = new CivWorldState();
		Army a = Armies.create(state, 1, "Alpha");
		Squad sa = Armies.addSquad(state, a, "civilizations:swordsman", Vec3d.ZERO);
		sa.members.add(new Soldier(new SoldierId(1, 1), "civilizations:swordsman"));
		Army b = Armies.create(state, 2, "Beta");
		Squad sb = Armies.addSquad(state, b, "civilizations:swordsman", new Vec3d(10, 0, 0));
		sb.members.add(new Soldier(new SoldierId(2, 1), "civilizations:swordsman"));
		Battle battle = new Battle(1, new BattleSide(List.of(a.id), List.of()),
			new BattleSide(List.of(b.id), List.of()), Vec3d.ZERO, 0, 1L);
		state.military.battles.add(battle);
		assertEquals(Optional.empty(), Battles.settleNear(state, battle, true, 1000L));
		assertEquals(Optional.empty(), Battles.settleNear(state, battle, false, 2000L));
		assertEquals(2000L, battle.lastHurtTick);
		assertEquals(Optional.empty(), Battles.settleNear(state, battle, true, 5500L));
		Optional<BattleReport> ended = Battles.settleNear(state, battle, true, 2000L + FarBattle.STALEMATE_TICKS);
		assertTrue(ended.isPresent());
		assertEquals(BattleReport.NOBODY, ended.get().winnerSide());
		assertEquals(BattleReport.STALEMATE, ended.get().reason());
		assertFalse(state.military.records.stalemates.isEmpty());
	}

	@Test
	void townMakesWoolAndRefinesFabric() {
		Village town = new Village(1, "Woolton", new Pos(0, 64, 0), 1L);
		town.buildings.add(new Building(1, Building.STABLE, 1, new Pos(0, 64, 0), 0, Set.of(), 0, 0));
		town.buildings.add(new Building(2, "civilizations:refinery", 1, new Pos(10, 64, 0), 0, Set.of(), 0, 0));
		town.buildingEffects.put(2, new Effects(0, 0, 0, 0, false, 0, 0, null, 0, 24));
		TownWork.daily(town);
		assertEquals(2L, town.stockpile.count(Goods.WOOL));
		FactoryStep.run(town, 0);
		assertEquals(0L, town.stockpile.count(Goods.WOOL));
		assertEquals(1L, town.stockpile.count(Goods.FABRIC));
	}

	@Test
	void trainCostsCrownsAndPoorSettlementIsRefused() {
		CivWorldState state = new CivWorldState();
		Village a = new Village(1, "Alpha", new Pos(-40, 64, 0), 1L);
		state.villages.add(a);
		int n1 = state.rail.newId();
		int n2 = state.rail.newId();
		state.rail.nodes.add(new RailNode(n1, new Vec3d(0, 64, 0), CardinalDir.EAST, 1, 10));
		state.rail.nodes.add(new RailNode(n2, new Vec3d(200, 64, 0), CardinalDir.WEST, 2, 20));
		RailEdge main = new RailEdge(state.rail.newId(), EdgeKind.MAIN, n1, n2,
			List.of(CubicBezier3D.line(new Vec3d(0, 64, 0), new Vec3d(200, 64, 0))));
		main.ownerVillageId = 1;
		main.status = EdgeStatus.ACTIVE;
		main.builtDistance = main.length();
		state.rail.edges.add(main);
		int p1 = state.rail.newId();
		state.rail.nodes.add(new RailNode(p1, new Vec3d(-60, 64, 0), CardinalDir.EAST, 1, 10));
		RailEdge throat = new RailEdge(state.rail.newId(), EdgeKind.THROAT, n1, p1,
			List.of(CubicBezier3D.line(new Vec3d(0, 64, 0), new Vec3d(-60, 64, 0))));
		throat.ownerVillageId = 1;
		throat.status = EdgeStatus.ACTIVE;
		throat.builtDistance = throat.length();
		state.rail.edges.add(throat);
		int p2 = state.rail.newId();
		state.rail.nodes.add(new RailNode(p2, new Vec3d(260, 64, 0), CardinalDir.WEST, 2, 20));
		RailEdge throat2 = new RailEdge(state.rail.newId(), EdgeKind.THROAT, n2, p2,
			List.of(CubicBezier3D.line(new Vec3d(200, 64, 0), new Vec3d(260, 64, 0))));
		throat2.ownerVillageId = 2;
		throat2.status = EdgeStatus.ACTIVE;
		throat2.builtDistance = throat2.length();
		state.rail.edges.add(throat2);
		List<CarKind> cars = List.of(CarKind.LOCOMOTIVE, CarKind.WAGON, CarKind.COACH);
		assertEquals(300L, TrainDispatch.price(cars, 200, 50));
		assertInstanceOf(TrainDispatch.Refused.class, TrainDispatch.buy(state, 1, main.id, cars));
		a.treasury.deposit(350);
		assertInstanceOf(TrainDispatch.Bought.class, TrainDispatch.buy(state, 1, main.id, cars));
		assertEquals(50L, a.treasury.balance());
	}
}
