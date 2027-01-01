package io.github.suhass3106.civilizations.sim.military;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.economy.WaterSupply;
import io.github.suhass3106.civilizations.sim.kingdom.KingTrade;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.craft.CraftControl;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.MotionGround;
import io.github.suhass3106.civilizations.sim.military.craft.MovementProfile;
import io.github.suhass3106.civilizations.sim.military.craft.WingMovement;
import io.github.suhass3106.civilizations.sim.military.march.March;
import io.github.suhass3106.civilizations.sim.military.march.TrainMarch;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import io.github.suhass3106.civilizations.sim.rail.RailMaintenance;
import io.github.suhass3106.civilizations.sim.rail.RailScene;
import io.github.suhass3106.civilizations.sim.rail.Stop;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class OpenItemsWiringTest {
	@Test
	void militaryComplexAcceleratesHealing() {
		CivWorldState state = new CivWorldState();
		Village town = new Village(1, "Fort", new Pos(0, 64, 0), 1L);
		town.buildRadius = 64;
		town.buildings.add(new Building(1, "civilizations:army_camp", 1, new Pos(0, 64, 0), 0, Set.of(), 0, 0));
		town.buildings.add(new Building(2, "civilizations:hospital", 1, new Pos(10, 64, 0), 0, Set.of(), 0, 0));
		town.buildings.add(new Building(3, "civilizations:arsenal", 1, new Pos(20, 64, 0), 0, Set.of(), 0, 0));
		town.buildingEffects.put(2, Effects.camp(0, 20, 0));
		state.villages.add(town);
		Kingdom k = Kingdoms.create(state, "Fortland", 0xFFFFFF);
		k.villageIds.add(1);
		Army army = Armies.create(state, k.id, "First");
		Squad squad = Armies.addSquad(state, army, "civilizations:swordsman", new Vec3d(0, 64, 0));
		Soldier s = new Soldier(new SoldierId(1, 1), "civilizations:swordsman");
		s.healthPart = 0.5;
		s.position = new Vec3d(0, 64, 0);
		squad.members.add(s);
		Healing.daily(state);
		assertEquals(0.75, s.healthPart, 0.001);
	}

	@Test
	void aTroopTrainGoesOverTheLinesThroughEachStation() {
		RailScene rail = new RailScene();
		int first = rail.station(0, 0, 1);
		int middle = rail.station(1000, 0, 1);
		int last = rail.station(2000, 0, 1);
		CivWorldState state = rail.state;
		state.villages.forEach(town -> {
			town.buildings.add(new Building(1, Building.TRAIN_STATION, 1, town.centre, 0, Set.of(), 0, 0));
			town.buildingEffects.put(1, Effects.station(Stop.ARMY));
		});
		var owner = Kingdoms.create(state, "Rail", 1);
		state.villages.forEach(town -> Kingdoms.addVillage(state, owner, town));
		Army army = Armies.create(state, owner.id, "Rail Corps");
		Vec3d from = new Vec3d(0, 64, 0);
		Vec3d to = new Vec3d(2000, 64, 0);
		rail.line(first, middle);
		assertEquals(middle, TrainMarch.planTroopTrain(state, army, from, to, RailSettings.defaults(), Optional.empty())
			.orElseThrow().ride().orElseThrow().to());
		rail.line(middle, last);
		March march = TrainMarch.planTroopTrain(state, army, from, to, RailSettings.defaults(), Optional.empty())
			.orElseThrow();
		assertEquals(last, march.ride().orElseThrow().to());
		assertEquals(to, march.ride().orElseThrow().goal());
	}

	@Test
	void waterSupplyDeliversByRailWhenTownRunsShort() {
		CivWorldState state = new CivWorldState();
		Village dry = new Village(1, "Dry", new Pos(0, 64, 0), 1L);
		for (int i = 0; i < 30; i++) {
			Citizen c = new Citizen(i + 1, "C" + i, false, false);
			dry.citizens.add(c);
		}
		Village wet = new Village(2, "Wet", new Pos(300, 64, 0), 1L);
		wet.stockpile.add(Goods.WATER, 100);
		state.villages.add(dry);
		state.villages.add(wet);
		RailScene rail = new RailScene(state);
		rail.station(dry, 1);
		rail.station(wet, 1);
		int between = rail.station(150, 0, 1);
		rail.line(dry.id, between);
		var line = rail.line(between, wet.id);
		long delivered = WaterSupply.deliverByRail(state, dry, 20);
		assertEquals(20L, delivered);
		assertEquals(20L, dry.stockpile.count(Goods.WATER));
		line.gaps.add(5.0);
		assertEquals(0L, WaterSupply.deliverByRail(state, dry, 20));
		assertEquals(80L, wet.stockpile.count(Goods.WATER));
	}

	@Test
	void wingMovementSupportsGroundTaxiing() {
		WingMovement wing = new WingMovement();
		MovementProfile profile = new MovementProfile("wing", 0.5, 1.2, 0.1, 5, 0.5, 0);
		MotionGround flat = new MotionGround() {
			@Override
			public double height(double x, double z) {
				return 64.0;
			}

			@Override
			public double waterDepth(double x, double z) {
				return 0.0;
			}

			@Override
			public boolean ready(int chunkX, int chunkZ) {
				return true;
			}
		};
		CraftMotion start = CraftMotion.at(new Vec3d(0, 64, 0), 0);
		CraftMotion next = wing.step(start, new CraftControl(0.2, 0, 0, 0, false), profile, flat);
		assertTrue(next.speed() > 0 && next.speed() <= WingMovement.TAXI_SPEED);
	}

	@Test
	void kingTradeSupportsOtherGoodsAndRailMaintenanceMigratesOldWorlds() {
		CivWorldState state = new CivWorldState();
		Village v1 = new Village(1, "Buyer", new Pos(0, 64, 0), 1L);
		v1.treasury.deposit(1000);
		Village v2 = new Village(2, "Seller", new Pos(200, 64, 0), 1L);
		v2.stockpile.add(Goods.FABRIC, 50);
		state.villages.add(v1);
		state.villages.add(v2);
		Kingdom k1 = Kingdoms.create(state, "One", 0xFFFFFF);
		k1.capitalId = 1;
		k1.villageIds.add(1);
		Kingdom k2 = Kingdoms.create(state, "Two", 0x000000);
		k2.capitalId = 2;
		k2.villageIds.add(2);
		long bought = KingTrade.tradeGood(state, k1, v1, Goods.FABRIC, 10, 15);
		assertEquals(10L, bought);
		assertEquals(10L, v1.stockpile.count(Goods.FABRIC));
		state.worldPlanVersion = 0;
		assertTrue(RailMaintenance.migrateIfNeeded(state));
		assertEquals(CivWorldState.WORLD_PLAN_VERSION, state.worldPlanVersion);
	}
}
