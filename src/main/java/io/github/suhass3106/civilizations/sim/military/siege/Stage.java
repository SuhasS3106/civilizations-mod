package io.github.suhass3106.civilizations.sim.military.siege;

public enum Stage {
	WHOLE(0, 0),
	DAMAGED(0.25, 0.1),
	BROKEN(0.6, 0.35),
	RUIN(1, 0.7);

	private final double lostHealth;
	private final double missingBlocks;

	Stage(double lostHealth, double missingBlocks) {
		this.lostHealth = lostHealth;
		this.missingBlocks = missingBlocks;
	}

	public double missingBlocks() {
		return missingBlocks;
	}

	static Stage of(double lostShare) {
		Stage found = WHOLE;
		for (Stage stage : values()) {
			if (lostShare >= stage.lostHealth) {
				found = stage;
			}
		}
		return found;
	}
}
