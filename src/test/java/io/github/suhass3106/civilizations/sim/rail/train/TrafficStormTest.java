package io.github.suhass3106.civilizations.sim.rail.train;

import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Time;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.Gate;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNode;
import io.github.suhass3106.civilizations.sim.rail.RailScene;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.stream.IntStream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class TrafficStormTest {
	private static final int DAYS = 8;
	private static final long LONGEST_WAIT = 4 * Time.DAY;
	private static final int CHECK = 50;
	private static final String LOG = "minecraft:oak_log";

	static IntStream seeds() {
		return IntStream.rangeClosed(1, 20);
	}

	@ParameterizedTest
	@MethodSource("seeds")
	void eachTrainArrivesAgainAndAgain(int seed) {
		RailScene scene = network(new Random(seed));
		Map<Integer, Integer> stop = new TreeMap<>();
		Map<Integer, Long> since = new TreeMap<>();
		for (long tick = 0; tick < DAYS * Time.DAY; tick += CHECK) {
			Trains.advance(scene.state, tick, tick + CHECK, SimConfig.defaults(), RailSettings.defaults());
			for (TrainState train : scene.network.trains) {
				Integer before = stop.put(train.id, train.service.next());
				if (before == null || before != train.service.next()) {
					since.put(train.id, tick);
				}
				assertTrue(tick - since.get(train.id) < LONGEST_WAIT, "train " + train.id + " waits since "
					+ since.get(train.id) + ": " + describe(scene));
			}
			assertEachTrainHoldsWhatIsBelowIt(scene);
		}
	}

	private static String describe(RailScene scene) {
		List<String> trains = new ArrayList<>();
		for (TrainState train : scene.network.trains) {
			trains.add("\n" + train.id + " " + train.phase + " at " + scene.network.villageOf(train.atNode) + " "
				+ train.service + " " + train.route);
		}
		return trains + "\nheld " + scene.network.sectionHolder + "\ncrossings " + scene.network.crossings;
	}

	private static void assertEachTrainHoldsWhatIsBelowIt(RailScene scene) {
		for (TrainState train : scene.network.trains) {
			if (!train.route.isEmpty()) {
				assertTrue(TrainSections.holdsItsBody(scene.network, train,
					TrainDispatch.chain(scene.network, train.route).orElseThrow()), "a section below train " + train.id);
			}
		}
	}

	private static RailScene network(Random random) {
		RailScene scene = new RailScene();
		int stations = 3 + random.nextInt(6);
		List<RailEdge> lines = new ArrayList<>();
		for (int i = 0; i < stations; i++) {
			int station = scene.station(i * 700, random.nextInt(600), 1 + random.nextInt(3));
			if (i > 0) {
				addLine(scene, lines, 1 + random.nextInt(i), station, random);
			}
		}
		for (int i = random.nextInt(3); i > 0; i--) {
			int from = 1 + random.nextInt(stations);
			int to = 1 + random.nextInt(stations);
			if (from != to) {
				addLine(scene, lines, from, to, random);
			}
		}
		for (int station = 1; station <= stations; station++) {
			if (random.nextBoolean()) {
				addSiding(scene, station, side(random));
			}
		}
		scene.markCrossings();
		for (int i = 0; i < 2 * stations; i++) {
			RailEdge line = lines.get(random.nextInt(lines.size()));
			int home = scene.network.villageOf(line.fromNode);
			if (TrainDispatch.buy(scene.state, home, line.id, List.of(CarKind.LOCOMOTIVE, CarKind.WAGON))
				instanceof TrainDispatch.Bought bought) {
				TrainState train = scene.network.train(bought.trainId()).orElseThrow();
				train.orders.put(LOG, 64L);
				giveStops(scene, train, random, stations);
			}
		}
		assertTrue(!scene.network.trains.isEmpty(), "a network without trains");
		return scene;
	}

	private static void addLine(RailScene scene, List<RailEdge> lines, int from, int to, Random random) {
		RailNode start = scene.gate(from, side(random));
		RailNode end = scene.gate(to, side(random));
		Gate.choose(scene.network, start.id(), end.id()).ifPresent(places -> lines.add(scene.line(start, end, places,
			1 + random.nextInt(Gate.room(scene.network, start.id(), end.id(), places)))));
	}

	private static void addSiding(RailScene scene, int station, CardinalDir side) {
		Gate.freePlaces(scene.network, scene.gate(station, side).id()).stream().findFirst().ifPresent(place -> {
			scene.siding(station, side, place);
			scene.state.villages.get(station - 1).stockpile.add(LOG, 1_000_000);
		});
	}

	private static void giveStops(RailScene scene, TrainState train, Random random, int stations) {
		for (int i = 0; i < 6; i++) {
			List<Integer> stops = random.ints(2 + random.nextInt(3), 1, stations + 1).boxed().toList();
			if (TrainDispatch.setStops(scene.network, train, stops).isEmpty()) {
				return;
			}
		}
	}

	private static CardinalDir side(Random random) {
		return random.nextBoolean() ? CardinalDir.WEST : CardinalDir.EAST;
	}
}
