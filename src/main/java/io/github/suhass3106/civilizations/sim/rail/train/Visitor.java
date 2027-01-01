package io.github.suhass3106.civilizations.sim.rail.train;

public record Visitor(int hostVillageId, Passenger passenger) {
	public Visitor copy() {
		return new Visitor(hostVillageId, passenger.copy());
	}
}
