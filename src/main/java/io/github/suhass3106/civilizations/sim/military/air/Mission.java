package io.github.suhass3106.civilizations.sim.military.air;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;

public record Mission(Kind kind, int airfieldId, int townId, Vec3d target, Manoeuvre manoeuvre, long since, long cargo,
		Drop drop) {
	public enum Kind {
		PATROL,
		INTERCEPT,
		ESCORT,
		STRIKE,
		TRANSPORT,
		SUPPORT,
		DROP,
		FEED,
		PICK_UP,
		LOOK;

		public boolean hunts() {
			return this == PATROL || this == INTERCEPT || this == ESCORT;
		}

		public boolean isForATown() {
			return this != DROP && this != FEED && this != PICK_UP;
		}

		boolean fights() {
			return hunts() || this == STRIKE || this == SUPPORT;
		}

		boolean comesDown() {
			return this == PICK_UP;
		}

		boolean carriesFood() {
			return this == TRANSPORT || this == FEED;
		}

		boolean needsAmmunition() {
			return fights();
		}
	}

	boolean hasPassengers() {
		return kind != Kind.PICK_UP || cargo > 0;
	}

	Mission boarded() {
		return new Mission(kind, airfieldId, townId, target, manoeuvre, since, 1, drop);
	}

	public Mission(Kind kind, int airfieldId, int townId, Vec3d target, Manoeuvre manoeuvre, long since, long cargo) {
		this(kind, airfieldId, townId, target, manoeuvre, since, cargo, Drop.NONE);
	}

	public Mission now(Manoeuvre next) {
		return new Mission(kind, airfieldId, townId, target, next, since, cargo, drop);
	}

	public Mission to(Vec3d place) {
		return new Mission(kind, airfieldId, townId, place, manoeuvre, since, cargo, drop);
	}

	public Mission unloaded() {
		return new Mission(kind, airfieldId, townId, target, manoeuvre, since, 0, drop);
	}

	Mission with(Drop next) {
		return new Mission(kind, airfieldId, townId, target, manoeuvre, since, cargo, next);
	}
}
