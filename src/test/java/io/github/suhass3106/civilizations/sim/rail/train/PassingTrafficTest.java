package io.github.suhass3106.civilizations.sim.rail.train;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.rail.DirectedEdge;
import io.github.suhass3106.civilizations.sim.rail.Joints;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailScene;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import io.github.suhass3106.civilizations.sim.rail.Range;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PassingTrafficTest {
	private static final int TICKS = 40_000;

	private final RailScene scene = new RailScene();
	private final int west = scene.station(0, 0, 3);
	private final int east = scene.station(1800, 0, 3);
	private final RailEdge line = scene.line(west, east);

	@BeforeEach
	void addAPlaceToPass() {
		double middle = line.length() / 2;
		line.setJoints(new Joints(List.of(new Range(0, middle - 85), new Range(middle + 85, line.length()))));
	}

	private boolean areOnTheLineInOppositeDirections(List<TrainState> trains) {
		return trains.stream().flatMap(train -> train.route.stream()).filter(way -> way.edgeId() == line.id)
			.map(DirectedEdge::reversed).distinct().count() == 2;
	}

	@Test
	void twoTrainsUseTheSingleLineAtTheSameTimeAndPass() {
		List<TrainState> trains = List.of(scene.train(west, line), scene.train(west, line));
		int together = 0;
		for (long tick = 0; tick < TICKS; tick++) {
			Trains.advance(scene.state, tick, tick + 1, SimConfig.defaults(), RailSettings.defaults());
			together += areOnTheLineInOppositeDirections(trains) ? 1 : 0;
			for (TrainState train : trains) {
				if (!train.route.isEmpty()) {
					assertTrue(TrainSections.holdsItsBody(scene.network, train,
						TrainDispatch.chain(scene.network, train.route).orElseThrow()), "train " + train.id + " at " + tick);
				}
			}
		}
		assertTrue(together > 0, "the trains never use the line together");
		assertEquals(2, line.lanes().size());
	}
}
