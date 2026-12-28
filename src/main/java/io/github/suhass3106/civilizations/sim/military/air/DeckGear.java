package io.github.suhass3106.civilizations.sim.military.air;

import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.DeckGround;
import io.github.suhass3106.civilizations.sim.military.craft.DeckSpot;
import io.github.suhass3106.civilizations.sim.military.craft.FlightDeck;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;

public final class DeckGear {
	public static final double LAUNCH_FACTOR = 1.2;
	public static final double CATCH_FACTOR = 1.5;
	public static final double STOP_DISTANCE = 16.0;
	private static final double DEFAULT_LENGTH = 64.0;
	private static final double STOP_FACTOR = 0.14;
	private static final double MIN_STOP_DECEL = 0.04;

	private DeckGear() {
	}

	public static CraftMotion thrown(CraftMotion plane, CraftMotion ship, double lowestSpeed) {
		double launchSpeed = LAUNCH_FACTOR * lowestSpeed + Math.max(0, ship.speed());
		double speed = Math.max(plane.speed(), launchSpeed);
		return new CraftMotion(plane.position(), plane.yaw(), plane.pitch(), 0, speed);
	}

	public static boolean caught(CraftMotion plane, CraftMotion ship, FlightDeck deck, double lowestSpeed) {
		return caught(plane, ship, deck, DEFAULT_LENGTH, lowestSpeed);
	}

	public static boolean caught(CraftMotion plane, CraftMotion ship, FlightDeck deck, double shipLength,
			double lowestSpeed) {
		if (plane.speed() <= 0) {
			return false;
		}
		double deckY = ship.position().y() + deck.height();
		if (Math.abs(plane.position().y() - deckY) > DeckGround.BELOW_TOLERANCE) {
			return false;
		}
		DeckSpot spot = DeckSpot.at(plane.position(), ship.position(), ship.yaw());
		if (!deck.onCable(spot, shipLength)) {
			return false;
		}
		double relative = plane.speed() - Math.max(0, ship.speed());
		return relative <= CATCH_FACTOR * lowestSpeed;
	}

	public static CraftMotion stopped(CraftMotion plane, CraftMotion ship) {
		double shipSpeed = Math.max(0, ship.speed());
		double relative = Math.max(0, plane.speed() - shipSpeed);
		double drop = Math.max(MIN_STOP_DECEL, relative * STOP_FACTOR);
		double nextRelative = Math.max(0, relative - drop);
		double nextSpeed = nextRelative <= 0 ? 0 : shipSpeed + nextRelative;
		Vec3d forward = new DeckSpot(1, 0).world(Vec3d.ZERO, plane.yaw(), 0);
		Vec3d position = plane.position().add(forward.scale(nextRelative));
		return new CraftMotion(position, plane.yaw(), 0, 0, nextSpeed);
	}
}
