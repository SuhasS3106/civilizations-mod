package io.github.suhass3106.civilizations.sim.rail.train;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.craft.CraftLife;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.TrainHit;
import io.github.suhass3106.civilizations.sim.military.march.March;
import io.github.suhass3106.civilizations.sim.military.march.TrainMarch;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailScene;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import io.github.suhass3106.civilizations.sim.rail.Stop;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TroopTrainTest {
	private final RailScene scene = new RailScene();
	private final RailSettings settings = RailSettings.defaults();
	private final int from = scene.station(0, 0, 2);
	private final int to = scene.station(1000, 0, 2);
	private final RailEdge line = scene.line(from, to);
	private final Vec3d start = new Vec3d(0, 64, 0);
	private final Vec3d end = new Vec3d(1000, 64, 0);

	private Army army(int count) {
		var owner = Kingdoms.create(scene.state, "North", 1);
		scene.state.villages.forEach(town -> {
			Kingdoms.addVillage(scene.state, owner, town);
			town.buildings.add(new Building(1, Building.TRAIN_STATION, 1, town.centre, 0, Set.of(), 0, 0));
			town.buildingEffects.put(1, Effects.station(Stop.ARMY));
		});
		var army = Armies.create(scene.state, owner.id, "Guard");
		for (int i = 0; i < count; i++) {
			if (i % 10 == 0) {
				Armies.addSquad(scene.state, army, "guard", start);
			}
			army.squads.getLast().members.add(new Soldier(new SoldierId(from, i), "guard"));
		}
		army.march = TrainMarch.planTroopTrain(scene.state, army, start, end, settings, Optional.empty()).orElseThrow();
		return army;
	}

	private void run(CivWorldState state, Army army, boolean live) {
		for (int tick = 0; tick < 16000 && army.march.ride().isPresent(); tick += 20) {
			TrainMarch.step(state, settings);
			Trains.advance(state, tick, tick + 20, SimConfig.defaults(), settings, live);
		}
		assertTrue(army.march.ride().isEmpty());
	}

	@Test
	void keepAFasterRouteAndWalkToThePlatformBeforeBoarding() {
		Army army = army(2);
		var faster = Optional.of(March.straight(start, end, 100));
		assertEquals(faster, TrainMarch.planTroopTrain(scene.state, army, start, end, settings, faster));
		var near = new Vec3d(-20, 64, 0);
		army.march = TrainMarch.planTroopTrain(scene.state, army, near, end, settings, Optional.empty()).orElseThrow();
		TrainMarch.step(scene.state, settings);
		assertTrue(scene.network.trains.isEmpty());
		army.march = army.march.walk(100);
		TrainMarch.step(scene.state, settings);
		assertTrue(scene.network.trains.getFirst().troops.isPresent());
	}

	@Test
	void loansTakeSeveralLoadsAndReturnThePlatforms() {
		Army army = army(41);
		TrainMarch.step(scene.state, settings);
		var train = scene.network.trains.getFirst();
		assertEquals(train.count(CarKind.COACH) * settings.coachSeats(), train.troops.get().soldiers());
		assertTrue(train.troops.get().soldiers() < 41);
		run(scene.state, army, false);
		assertTrue(scene.network.trains.isEmpty());
		assertTrue(Armies.soldiers(army).stream().allMatch(s -> s.position.horizontalDistance(end) < 1));
	}

	@Test
	void anArmyWalksWhenThereIsNoPlatformForALoan() {
		Army army = army(8);
		scene.train(from, line);
		scene.train(from, line);
		TrainMarch.step(scene.state, settings);
		assertTrue(army.march.ride().isEmpty());
		assertEquals(end, army.march.end());
		assertEquals(2, scene.network.trains.size());
	}

	@Test
	void aFreeWagonTakesOneVehicleAndReturnsToItsService() {
		Army army = army(1);
		var craft = new Craft(11, "cart", "civilizations:supply_wagon", army.kingdomId, CraftMotion.at(start, 0));
		scene.state.military.crafts.add(craft);
		army.squads.getFirst().crafts.add(craft.id);
		var free = scene.train(from, line);
		TrainMarch.step(scene.state, settings);
		assertTrue(free.troops.isPresent());
		CraftLife.step(scene.state, TestCatalogs.real(), 20);
		assertTrue(craft.stowed);
		run(scene.state, army, true);
		assertFalse(craft.stowed);
		assertTrue(craft.motion.position().horizontalDistance(end) < 1);
		assertTrue(free.troops.isEmpty());
		assertEquals(from, free.service.nextStop());
	}

	@Test
	void afterAHitAndABreakTheSurvivorsWalk() {
		Army army = army(8);
		TrainMarch.step(scene.state, settings);
		Trains.advance(scene.state, 0, 300, SimConfig.defaults(), settings);
		TrainHit.on(scene.state, scene.network.trains.getFirst(), 0.25);
		assertEquals(6, Armies.soldiers(army).size());
		line.gaps.add(400.0);
		var far = scene.state.copy();
		run(scene.state, army, true);
		Army distant = Armies.byId(far, army.id).orElseThrow();
		run(far, distant, false);
		assertEquals(army.march, distant.march);
		assertEquals(scene.network, far.rail);
		assertTrue(army.march.start().x() < 470 && army.march.start().x() > 460);
		assertEquals(end, army.march.end());
	}
}
