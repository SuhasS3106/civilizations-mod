package io.github.suhass3106.civilizations.sim.rail.train;

import io.github.suhass3106.civilizations.sim.Citizen;

public record Passenger(int originVillageId, Citizen citizen, boolean visitor) {
	public Passenger(int originVillageId, Citizen citizen) {
		this(originVillageId, citizen, false);
	}

	public Passenger copy() {
		return new Passenger(originVillageId, citizen.copy(), visitor);
	}
}
