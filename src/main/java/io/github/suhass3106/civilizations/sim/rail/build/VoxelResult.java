package io.github.suhass3106.civilizations.sim.rail.build;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import java.util.List;
import java.util.Optional;

public record VoxelResult(List<WorkItem> items, Optional<Pos> blockedAt) {
}
