package io.github.suhass3106.civilizations.sim.rail;

import io.github.suhass3106.civilizations.sim.Time;

public record LineQuote(int tracks, long track, long earthwork, long bridges, long cantilevers, long quotedAt,
		Joints joints, int bridgeTracks) {
	public LineQuote(int tracks, long track, long earthwork, long bridges, long cantilevers, long quotedAt,
			Joints joints) {
		this(tracks, track, earthwork, bridges, cantilevers, quotedAt, joints, RailEdge.NARROWEST_BRIDGE);
	}

	LineQuote withExtra(long crowns) {
		return new LineQuote(tracks, track + crowns, earthwork, bridges, cantilevers, quotedAt, joints, bridgeTracks);
	}

	public long total() {
		return track + earthwork + bridges + cantilevers;
	}

	public long expiresAt() {
		return quotedAt + Time.DAY;
	}

	public BridgeOffer bridge() {
		if (bridgeTracks > tracks) {
			return BridgeOffer.ROOM_FOR_ONE_MORE;
		}
		return tracks > 1 && !joints.isEmpty() ? BridgeOffer.OLD_BRIDGE : BridgeOffer.AS_WIDE_AS_THE_TRACKS;
	}

	public int placesToPass() {
		return tracks > 1 ? 0 : Math.max(0, joints.ranges().size() - 1);
	}
}
