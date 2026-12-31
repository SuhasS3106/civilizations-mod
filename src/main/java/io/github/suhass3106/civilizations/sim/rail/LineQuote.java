package io.github.suhass3106.civilizations.sim.rail;

import io.github.suhass3106.civilizations.sim.Time;

public record LineQuote(int tracks, long track, long earthwork, long bridges, long cantilevers, long quotedAt) {
	public long total() {
		return track + earthwork + bridges + cantilevers;
	}

	public long expiresAt() {
		return quotedAt + Time.DAY;
	}
}
