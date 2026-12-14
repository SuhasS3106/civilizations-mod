package io.github.suhass3106.civilizations.rail;

import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import java.util.Deque;

public record Bucket(int edgeId, int entry, double targetS, ChunkKey chunk, Deque<WorkItem> items, boolean repair) {
}
