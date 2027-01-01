package io.github.suhass3106.civilizations.sim.rail.train;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.rail.DealScene;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailMaintenance;
import io.github.suhass3106.civilizations.sim.rail.RouteChain;
import org.junit.jupiter.api.Test;

class BorderWatchTest {
	private static final int BORDER_CHUNK = 32;
	private static final double BORDER = BORDER_CHUNK * 16;

	private final DealScene scene = new DealScene();
	private final RailEdge edge = scene.open();
	private final TrainState train;

	BorderWatchTest() {
		RailMaintenance.checkLand(scene.state, chunk -> chunk.x() < BORDER_CHUNK ? 1 : 2);
		train = scene.rails.train(scene.own, edge);
	}

	private void tick() {
		long tick = scene.state.lastTick++;
		scene.step();
		Trains.advance(scene.state, tick, tick + 1, SimConfig.defaults(), DealScene.SETTINGS);
	}

	private double x() {
		RouteChain chain = TrainDispatch.chain(scene.state.rail, train).orElseThrow();
		return chain.sampleAt(TrainDispatch.front(scene.state.rail, train)).x();
	}

	private void runUntil(double x) {
		for (int i = 0; i < 5000 && x() < x; i++) {
			tick();
		}
		assertTrue(x() >= x, "the train reaches " + x);
	}

	@Test
	void noTrainEntersTheLandOfTheEnemyAfterTheWarStarts() {
		runUntil(BORDER - 60);
		assertTrue(x() < BORDER);

		scene.war();
		for (int i = 0; i < 3000; i++) {
			tick();
			assertTrue(x() < BORDER, "the front is at " + x());
		}

		assertEquals(TrainPhase.DOCKED, train.phase);
		assertEquals(scene.own, scene.state.rail.villageOf(train.atNode));
	}

	@Test
	void theEnemyTakesATrainThatDoesNotLeaveInTime() {
		runUntil(BORDER + 100);
		scene.war();
		tick();
		train.homeBy = scene.state.lastTick;
		train.velocity = 0;
		tick();

		assertEquals(scene.theirs, train.villageId);
	}
}
