package io.github.suhass3106.civilizations.sim.military;

import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Optional;

public record Order(String type, OrderTarget target, String formation, Limits limits, Giver giver, long tick) {
	public static final String HOLD = "hold";
	public static final String MOVE = "move";
	public static final String RETREAT = "retreat";
	public static final String ATTACK = "attack";
	public static final String PATROL = "patrol";
	public static final String NO_FORMATION = "none";

	public enum Fire {
		FREE,
		RETURN_ONLY,
		NEVER
	}

	public record Limits(double retreatMorale, double minimumFuel, Fire fire) {
		public static final Limits NORMAL = new Limits(0, 0.25, Fire.FREE);
	}

	public record Giver(int kingdomId, Optional<PlayerRef> player, Role role) {
		public static final Giver NOBODY = new Giver(0, Optional.empty(), Role.NONE);

		public static Giver king(int kingdomId) {
			return new Giver(kingdomId, Optional.empty(), Role.RULER);
		}
	}

	public static Order of(String type, OrderTarget target, Giver giver, long tick) {
		return new Order(type, target, NO_FORMATION, Limits.NORMAL, giver, tick);
	}

	public static Order hold(Vec3d place) {
		return of(HOLD, new OrderTarget.Place(place), Giver.NOBODY, 0);
	}

	public Order asHold() {
		return new Order(HOLD, target, formation, limits, giver, tick);
	}
}
