package io.github.suhass3106.civilizations.sim.military.air;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;

public record Mission(Kind kind, int airfieldId, int townId, Vec3d target, Manoeuvre manoeuvre, long since, long cargo) {
	public enum Kind {
		PATROL,
		INTERCEPT,
		STRIKE,
		TRANSPORT,
		SUPPORT;

		public boolean hunts() {
			return this == PATROL || this == INTERCEPT;
		}
	}

	public Mission now(Manoeuvre next) {
		return new Mission(kind, airfieldId, townId, target, next, since, cargo);
	}

	public Mission to(Vec3d place) {
		return new Mission(kind, airfieldId, townId, place, manoeuvre, since, cargo);
	}

	public Mission unloaded() {
		return new Mission(kind, airfieldId, townId, target, manoeuvre, since, 0);
	}
}
