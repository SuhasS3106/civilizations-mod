package io.github.suhass3106.civilizations.sim.rail.train;

import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.RailPaths;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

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

	public static Optional<String> listProblem(List<Integer> stops) {
		if (stops.size() < 2 || stops.size() > MAX_STOPS) {
			return Optional.of("A train needs 2 to " + MAX_STOPS + " stops");
		}
		return IntStream.range(0, stops.size()).anyMatch(i -> stops.get(i).equals(after(stops, i)))
			? Optional.of("A train cannot stop two times in a row at one station") : Optional.empty();
	}

	public static Optional<String> refusal(RailNetwork network, List<Integer> stops) {
		return listProblem(stops).or(() -> IntStream.range(0, stops.size())
			.filter(i -> !RailPaths.reachable(network, stops.get(i), after(stops, i)))
			.mapToObj(i -> "No line goes from stop " + (i + 1) + " to the next stop").findFirst());
	}

	private static Integer after(List<Integer> stops, int index) {
		return stops.get((index + 1) % stops.size());
	}
}
