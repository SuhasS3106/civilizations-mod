package io.github.suhass3106.civilizations.sim.military.siege;

import io.github.suhass3106.civilizations.sim.construction.Effects;
import java.util.Optional;

public record StructureDamage(StructureId id, double full, double lost, Stage shown, Optional<Effects> stopped,
		boolean repairing) {
	public StructureDamage(StructureId id, double full, double lost, Stage shown, Optional<Effects> stopped) {
		this(id, full, lost, shown, stopped, false);
	}

	public Stage stage() {
		return Stage.of(share());
	}

	public double share() {
		return lost / full;
	}

	public boolean isRepaired() {
		return lost <= 0 && shown == Stage.WHOLE;
	}

	StructureDamage withLost(double newLost) {
		return new StructureDamage(id, full, Math.clamp(newLost, 0, full), shown, stopped, repairing);
	}

	StructureDamage withRepairing(boolean newRepairing) {
		return new StructureDamage(id, full, lost, shown, stopped, newRepairing);
	}

	StructureDamage withStopped(Optional<Effects> newStopped) {
		return new StructureDamage(id, full, lost, shown, newStopped, repairing);
	}

	public StructureDamage withShown(Stage newShown) {
		return new StructureDamage(id, full, lost, newShown, stopped, repairing);
	}
}
