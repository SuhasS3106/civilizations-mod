package io.github.suhass3106.civilizations.sim.rail;

import io.github.suhass3106.civilizations.sim.Pos;

public record TrackPort(Pos localPos, CardinalDir outward, int trackIndex, boolean passing) {
}
