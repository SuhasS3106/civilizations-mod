package io.github.suhass3106.civilizations.sim.construction;

import io.github.suhass3106.civilizations.sim.Pos;

public record WorkItem(WorkKind kind, Pos pos, String targetBlock, String expectedBlock, double labour) {
	public WorkItem(WorkKind kind, Pos pos, String targetBlock, double labour) {
		this(kind, pos, targetBlock, null, labour);
	}
}
