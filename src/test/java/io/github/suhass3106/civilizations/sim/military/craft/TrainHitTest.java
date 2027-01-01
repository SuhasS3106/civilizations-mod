package io.github.suhass3106.civilizations.sim.military.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.rail.train.CarKind;
import io.github.suhass3106.civilizations.sim.rail.train.Service;
import io.github.suhass3106.civilizations.sim.rail.train.TrainState;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class TrainHitTest {
	@Test
	void aTrainStopsAndLosesAPartOfItsGoods() {
		TrainState train = new TrainState(1, 1, Service.NONE, -1, List.of(CarKind.LOCOMOTIVE, CarKind.WAGON));
		train.velocity = 0.8;
		train.food = 40;
		train.cargo.put("civilizations:steel", 100L);
		train.cargo.put("civilizations:metal", 1L);
		TrainHit.on(new CivWorldState(), train, 0.75);
		assertEquals(0, train.velocity);
		assertEquals(10, train.food);
		assertEquals(Map.of("civilizations:steel", 25L), train.cargo);
	}

	@Test
	void aLocomotiveHitsHarderThanAWagon() {
		CraftShape locomotive = TrainHit.shape(CarKind.LOCOMOTIVE);
		CraftShape wagon = TrainHit.shape(CarKind.WAGON);
		assertTrue(Ramming.lostShare(wagon, locomotive, 0.6) > Ramming.lostShare(locomotive, wagon, 0.6));
	}
}
