package io.github.suhass3106.civilizations.sim.military.siege;

import io.github.suhass3106.civilizations.sim.construction.Effects;
import java.util.Optional;

public record StructureDamage(StructureId id, double full, double lost, Stage shown, Optional<Effects> stopped) {
	public Stage stage() {
		return Stage.of(lost / full);
	}

	public boolean isRepaired() {
		return lost <= 0 && shown == Stage.WHOLE;
	}

	StructureDamage withLost(double newLost) {
		return new StructureDamage(id, full, Math.clamp(newLost, 0, full), shown, stopped);
	}

	StructureDamage withStopped(Optional<Effects> newStopped) {
		return new StructureDamage(id, full, lost, shown, newStopped);
	}

	public StructureDamage withShown(Stage newShown) {
		return new StructureDamage(id, full, lost, newShown, stopped);
	}
}
