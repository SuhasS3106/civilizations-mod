package io.github.suhass3106.civilizations.sim.rail.train;

import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.RailPaths;
import java.util.List;
import java.util.Optional;

public record Service(List<Integer> stops, int next) {
	public static final int MAX_STOPS = 8;
	public static final int NOWHERE = -1;
	public static final Service NONE = new Service(List.of(), 0);

	public Service {
		stops = List.copyOf(stops);
	}

	public static Service from(int at, List<Integer> stops) {
		return new Service(stops, stops.getFirst() == at ? 1 : 0);
	}

	public int nextStop() {
		return stops.isEmpty() ? NOWHERE : stops.get(next);
	}

	public int previousStop() {
		return stops.isEmpty() ? NOWHERE : stops.get(Math.floorMod(next - 1, stops.size()));
	}

	public boolean isAt(int villageId) {
		return villageId == nextStop() || villageId == previousStop();
	}

	public Service advance() {
		return stops.isEmpty() ? this : new Service(stops, (next + 1) % stops.size());
	}

	public static Optional<String> refusal(RailNetwork network, List<Integer> stops) {
		if (stops.size() < 2 || stops.size() > MAX_STOPS) {
			return Optional.of("A train needs 2 to " + MAX_STOPS + " stops");
		}
		for (int i = 0; i < stops.size(); i++) {
			int stop = stops.get(i);
			int after = stops.get((i + 1) % stops.size());
			if (stop == after) {
				return Optional.of("A train cannot stop two times in a row at one station");
			}
			if (!RailPaths.reachable(network, stop, after)) {
				return Optional.of("No line goes from stop " + (i + 1) + " to the next stop");
			}
		}
		return Optional.empty();
	}
}
