package io.github.suhass3106.civilizations.sim.construction;

import io.github.suhass3106.civilizations.sim.Pos;

public interface TerrainView {
	String blockAt(Pos pos);

	int surfaceY(int x, int z);

	boolean isLoose(String block);

	boolean isAttachment(String block);
}
