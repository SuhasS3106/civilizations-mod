package io.github.suhass3106.civilizations.sim.rail;

import io.github.suhass3106.civilizations.sim.Time;

public record LineQuote(int tracks, long track, long earthwork, long bridges, long cantilevers, long quotedAt,
		Joints joints) {
	public long total() {
		return track + earthwork + bridges + cantilevers;
	}

	public long expiresAt() {
		return quotedAt + Time.DAY;
	}

	public boolean keepsTheBridge() {
		return tracks > 1 && !joints.isEmpty();
	}

	public int placesToPass() {
		return tracks > 1 ? 0 : Math.max(0, joints.ranges().size() - 1);
	}
}
