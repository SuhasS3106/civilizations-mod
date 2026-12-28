package io.github.suhass3106.civilizations.sim.military.air;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Optional;

public record Mission(Kind kind, int airfieldId, int townId, Vec3d target, Manoeuvre manoeuvre, long since, long cargo,
		Drop drop, Optional<Integer> shipId) {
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
		return new Mission(kind, airfieldId, townId, target, manoeuvre, since, 1, drop, shipId);
	}

	public Mission(Kind kind, int airfieldId, int townId, Vec3d target, Manoeuvre manoeuvre, long since, long cargo) {
		this(kind, airfieldId, townId, target, manoeuvre, since, cargo, Drop.NONE, Optional.empty());
	}

	public Mission(Kind kind, int airfieldId, int townId, Vec3d target, Manoeuvre manoeuvre, long since, long cargo,
			Drop drop) {
		this(kind, airfieldId, townId, target, manoeuvre, since, cargo, drop, Optional.empty());
	}

	public Mission now(Manoeuvre next) {
		return new Mission(kind, airfieldId, townId, target, next, since, cargo, drop, shipId);
	}

	public Mission to(Vec3d place) {
		return new Mission(kind, airfieldId, townId, place, manoeuvre, since, cargo, drop, shipId);
	}

	public Mission unloaded() {
		return new Mission(kind, airfieldId, townId, target, manoeuvre, since, 0, drop, shipId);
	}

	Mission with(Drop next) {
		return new Mission(kind, airfieldId, townId, target, manoeuvre, since, cargo, next, shipId);
	}

	public Mission atBase(int baseId, Optional<Integer> newShipId) {
		return new Mission(kind, baseId, townId, target, manoeuvre, since, cargo, drop, newShipId);
	}
}
