package io.github.suhass3106.civilizations.sim.rail.train;

import io.github.suhass3106.civilizations.sim.Citizen;

public record Passenger(int originVillageId, Citizen citizen) {
	public Passenger copy() {
		return new Passenger(originVillageId, citizen.copy());
	}
}
