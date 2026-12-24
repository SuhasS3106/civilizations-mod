package io.github.suhass3106.civilizations.sim.military.gun;

import java.util.Optional;

public record GunsmithWork(int gunsMade, long lastMasterworkDay, Optional<GunBuild> masterwork) {
	public static final long NEVER = -1;
	public static final GunsmithWork NEW = new GunsmithWork(0, NEVER, Optional.empty());

	public GunsmithWork made(int guns) {
		return new GunsmithWork(gunsMade + guns, lastMasterworkDay, masterwork);
	}

	public GunsmithWork finished(GunBuild build, long day) {
		return new GunsmithWork(gunsMade + 1, day, Optional.of(build));
	}

	public GunsmithWork soldMasterwork() {
		return new GunsmithWork(gunsMade, lastMasterworkDay, Optional.empty());
	}
}
