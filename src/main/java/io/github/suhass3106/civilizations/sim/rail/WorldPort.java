package io.github.suhass3106.civilizations.sim.rail;

public record WorldPort(Vec3d position, CardinalDir outward, int trackIndex, boolean passing) {
}
