package io.github.suhass3106.civilizations.sim.military.march;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public record March(Vec3d start, List<Leg> legs, double done, Optional<Ride> ride) {
	public record Ride(int from, int to, Vec3d goal, int delivered, int vehicles) {
	}

	public March(Vec3d start, List<Leg> legs, double done) {
		this(start, legs, done, Optional.empty());
	}

	public boolean atPlatform() {
		return ride.isPresent() && arrived();
	}

	public static final int NO_PORTAL = 0;
	private static final double THROUGH_A_PORTAL = 1;
	private static final double OFF_THE_BEACH = 1;

	public enum Way {
		LAND,
		BOAT,
		SHIP
	}

	public record Leg(Vec3d to, double speed, Way way, int portalLinkId) {
		public Leg(Vec3d to, double speed) {
			this(to, speed, Way.LAND);
		}

		public Leg(Vec3d to, double speed, Way way) {
			this(to, speed, way, NO_PORTAL);
		}

		public static Leg portal(Vec3d to, int linkId) {
			return new Leg(to, THROUGH_A_PORTAL, Way.LAND, linkId);
		}

		public boolean isPortal() {
			return portalLinkId != NO_PORTAL;
		}

		private double length(Vec3d from) {
			return isPortal() ? 0 : to.horizontalDistance(from);
		}
	}

	public record Gate(double distance, int linkId, Vec3d before, boolean intoTheNether, int leg) {
	}

	private record Stretch(double start, double end, Way way) {
	}

	public March {
		legs = List.copyOf(legs);
	}

	public static March straight(Vec3d from, Vec3d to, double speed) {
		return new March(from, List.of(new Leg(to, speed)), 0);
	}

	public March at(double newDone) {
		return new March(start, legs, Math.clamp(newDone, 0, length()), ride);
	}

	public double length() {
		double length = 0;
		Vec3d from = start;
		for (Leg leg : legs) {
			length += leg.length(from);
			from = leg.to;
		}
		return length;
	}

	public double time() {
		double time = 0;
		Vec3d from = start;
		for (Leg leg : legs) {
			time += leg.length(from) / leg.speed;
			from = leg.to;
		}
		return time;
	}

	public boolean arrived() {
		return done >= length();
	}

	public Vec3d end() {
		return legs.isEmpty() ? start : legs.getLast().to;
	}

	public Way way() {
		return stretch().way;
	}

	public boolean isAboard() {
		return atPlatform() || way() != Way.LAND;
	}

	public boolean usesShips() {
		return legs.stream().anyMatch(leg -> leg.way == Way.SHIP);
	}

	private double offTheBeach() {
		double end = 0;
		double sailed = 0;
		Vec3d from = start;
		for (Leg leg : legs) {
			end += leg.length(from);
			from = leg.to;
			sailed = leg.way == Way.SHIP ? end : sailed;
		}
		return Math.max(0, sailed - OFF_THE_BEACH);
	}

	public boolean isOffTheBeach() {
		return done >= offTheBeach() && usesShips();
	}

	public March untilTheBeach() {
		return at(Math.min(done, offTheBeach()));
	}

	public List<Vec3d> shipRoute() {
		List<Vec3d> route = new ArrayList<>();
		if (way() != Way.SHIP) {
			return route;
		}
		route.add(place(done));
		double legEnd = 0;
		Vec3d from = start;
		for (Leg leg : legs) {
			legEnd += leg.length(from);
			from = leg.to;
			if (leg.way == Way.SHIP && legEnd > done) {
				route.add(leg.to);
			}
		}
		return route;
	}

	public March withShipRoute(List<Vec3d> route) {
		List<Leg> next = new ArrayList<>();
		route.stream().skip(1).forEach(place -> next.add(new Leg(place, 1, Way.SHIP)));
		int landing = 0;
		for (int i = 0; i < legs.size(); i++) {
			landing = legs.get(i).way == Way.SHIP ? i + 1 : landing;
		}
		next.addAll(legs.subList(landing, legs.size()));
		return new March(route.getFirst(), next, 0);
	}

	public double ahead(double blocks) {
		return Math.min(done + blocks, stretch().end);
	}

	public double behind(double blocks) {
		return Math.max(done - blocks, stretch().start);
	}

	private Stretch stretch() {
		double stretchStart = 0;
		double legStart = 0;
		Vec3d from = start;
		Way way = legs.isEmpty() ? Way.LAND : legs.getFirst().way;
		for (Leg leg : legs) {
			if (leg.way != way) {
				if (done < legStart) {
					return new Stretch(stretchStart, legStart, way);
				}
				stretchStart = legStart;
				way = leg.way;
			}
			legStart += leg.length(from);
			from = leg.to;
		}
		return new Stretch(stretchStart, legStart, way);
	}

	public Vec3d place(double distance) {
		double left = Math.max(0, distance);
		Vec3d from = start;
		for (Leg leg : legs) {
			double length = leg.length(from);
			if (left < length) {
				return from.lerp(leg.to, left / length);
			}
			left -= length;
			from = leg.to;
		}
		return from;
	}

	public March walk(double blocks) {
		double position = done;
		double strength = blocks;
		double legStart = 0;
		Vec3d from = start;
		for (Leg leg : legs) {
			double legEnd = legStart + leg.length(from);
			if (position < legEnd && strength > 0) {
				double walked = Math.min(legEnd - position, strength * leg.speed);
				strength -= walked / leg.speed;
				position += walked;
			}
			legStart = legEnd;
			from = leg.to;
		}
		return new March(start, legs, strength > 0 ? length() : position, ride);
	}

	public List<Gate> gates() {
		List<Gate> gates = new ArrayList<>();
		double distance = 0;
		Vec3d from = start;
		for (int i = 0; i < legs.size(); i++) {
			Leg leg = legs.get(i);
			distance += leg.length(from);
			if (leg.isPortal()) {
				gates.add(new Gate(distance, leg.portalLinkId, from, gates.size() % 2 == 0, i));
			}
			from = leg.to;
		}
		return gates;
	}

	public Optional<Gate> lastGate() {
		return gates().stream().filter(gate -> gate.distance <= done).reduce((first, second) -> second);
	}

	public Optional<Gate> nextGate() {
		return gates().stream().filter(gate -> gate.distance > done).findFirst();
	}

	public boolean inTheNether() {
		return lastGate().filter(Gate::intoTheNether).isPresent();
	}

	public Vec3d overworldPlace() {
		return lastGate().filter(Gate::intoTheNether).map(Gate::before).orElseGet(() -> place(done));
	}

	public March untilTheNextPortal() {
		return nextGate().map(gate -> new March(start, legs.subList(0, gate.leg + 1), done)).orElse(this);
	}
}
