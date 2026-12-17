package io.github.suhass3106.civilizations.sim.rail;

import io.github.suhass3106.civilizations.sim.Simulation;

public record LineQuote(long track, long earthwork, long bridges, long cantilevers, long quotedAt) {
	public long total() {
		return track + earthwork + bridges + cantilevers;
	}

	public long expiresAt() {
		return quotedAt + Simulation.DAY_TICKS;
	}
}
