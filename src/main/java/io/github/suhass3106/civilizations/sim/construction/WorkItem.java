package io.github.suhass3106.civilizations.sim.construction;

import io.github.suhass3106.civilizations.sim.Pos;

public record WorkItem(WorkKind kind, Pos pos, String targetBlock, double labour) {
}
