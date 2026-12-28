package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.military.air.DeckGear;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Optional;

public final class PilotMovement {
	static final double REVERSE_SPEED = 0.1;
	static final double GRAVITY = 0.03;
	static final double SINK_PER_TICK = 0.5;
	private static final double ON_GROUND = 0.01;
	private static final double SAMPLE = 0.25;
	private static final double WHEEL_STEP = 1;
	private static final double FOLLOW = 0.4;
	private static final double BOOST = 3;
	private static final double BRAKE = 4;
	private static final double DRAG = 0.6;
	private static final double TURN_LOSS = 1.15;
	private static final double GLIDE = 0.6;
	private static final double EMPTY_TANK_SPEED = 0.25;
	private static final double CHUNK = 16;
	private static final int CHUNKS_AHEAD = 4;
	private static final int CHUNKS_TO_TURN = 2;
	private static final double SLOW_DOWN = 0.09;
	private static final double TICKS_PER_SECOND = 20;
	private static final double FULL_THROTTLE = 0.99;
	private static final double CABLE_THROTTLE = 0.5;

	public record Flight(Vec3d position, Attitude attitude, Vec3d path, double speed) {
		public static Flight of(CraftMotion motion) {
			Attitude attitude = Attitude.of(motion);
			return new Flight(motion.position(), attitude, attitude.nose(), motion.speed());
		}

		public Flight stopped() {
			return new Flight(position, attitude, path, 0);
		}

		public CraftMotion motion() {
			return new CraftMotion(position, attitude.yaw(), attitude.pitch(), attitude.roll(), speed);
		}
	}

	public record Levers(double throttle, boolean boost, boolean brake, boolean reverse) {
		public Levers(double throttle, boolean boost, boolean brake) {
			this(throttle, boost, brake, false);
		}

		boolean goesBack() {
			return reverse && !brake && !boost && throttle <= 0;
		}
	}

	private record Way(Vec3d end, boolean blocked) {
	}

	private PilotMovement() {
	}

	public static boolean onCatapult(Vec3d at, MotionGround ground) {
		if (!isOnGround(at, ground) || !(ground instanceof DeckGround decks)) {
			return false;
		}
		return decks.deckAt(at)
			.filter(deck -> deck.flightDeck().onCatapult(deck.local(at.x(), at.z()), deck.shape().length()))
			.isPresent();
	}

	public static Flight step(Flight now, Attitude next, Levers levers, PilotLimits limits, MotionGround ground) {
		boolean grounded = isOnGround(now.position(), ground);
		if (grounded && ground instanceof DeckGround decks) {
			Optional<DeckGround.Deck> onDeck = decks.deckAt(now.position());
			if (onDeck.isPresent()) {
				DeckGround.Deck deck = onDeck.get();
				if (now.speed() > 0 && !levers.boost() && levers.throttle() < CABLE_THROTTLE
						&& DeckGear.caught(now.motion(), deck.hull(), deck.flightDeck(), deck.shape().length(),
							limits.minSpeed())) {
					CraftMotion caught = DeckGear.stopped(now.motion(), deck.hull());
					return new Flight(caught.position(), next, Heading.forward(next.yaw(), 0), caught.speed());
				}
			}
		}
		boolean waits = !grounded && waitsForLand(now, ground);
		double turned = now.attitude().degreesTo(next);
		double speed = speed(now, next, levers, limits, grounded, waits, turned);
		if (grounded && levers.throttle() >= FULL_THROTTLE && limits.hasFuel() && !levers.brake()
				&& ground instanceof DeckGround decks) {
			Optional<DeckGround.Deck> onDeck = decks.deckAt(now.position());
			if (onDeck.isPresent()) {
				DeckGround.Deck deck = onDeck.get();
				if (deck.flightDeck().onCatapult(deck.local(now.position().x(), now.position().z()),
						deck.shape().length())) {
					speed = Math.max(speed, DeckGear.thrown(now.motion(), deck.hull(), limits.minSpeed()).speed());
				}
			}
		}
		Vec3d path = path(now, next, limits, grounded, speed);
		Way way = travel(now.position(), path, speed, grounded, ground);
		if (way.blocked()) {
			return new Flight(way.end(), next, path, 0);
		}
		if (grounded) {
			return new Flight(way.end(), next, path, speed);
		}
		Vec3d end = sunk(way.end(), speed, limits, ground);
		boolean lands = isOnGround(end, ground);
		double landedSpeed = lands ? speed * path.horizontalLength() : speed;
		if (lands && ground instanceof DeckGround decks) {
			Optional<DeckGround.Deck> onDeck = decks.deckAt(end);
			if (onDeck.isPresent()) {
				DeckGround.Deck deck = onDeck.get();
				CraftMotion landing = new CraftMotion(end, next.yaw(), 0, 0, landedSpeed);
				if (DeckGear.caught(landing, deck.hull(), deck.flightDeck(), deck.shape().length(),
						limits.minSpeed())) {
					CraftMotion caught = DeckGear.stopped(landing, deck.hull());
					return new Flight(caught.position(), next, Heading.forward(next.yaw(), 0), caught.speed());
				}
			}
		}
		return new Flight(end, next, path, landedSpeed);
	}

	public static boolean isOnGround(Vec3d at, MotionGround ground) {
		return at.y() - ground.height(at.x(), at.z()) <= ON_GROUND;
	}

	public static boolean waitsForLand(Flight now, MotionGround ground) {
		return landIsMissing(now, CHUNKS_AHEAD, ground);
	}

	public static boolean mustTurnAway(Flight now, MotionGround ground) {
		return !isOnGround(now.position(), ground) && landIsMissing(now, CHUNKS_TO_TURN, ground);
	}

	private static boolean landIsMissing(Flight now, int chunks, MotionGround ground) {
		Vec3d ahead = Heading.forward(now.attitude().yaw(), 0);
		for (int i = 1; i <= chunks; i++) {
			if (!isReady(now.position().add(ahead.scale(i * CHUNK)), ground)) {
				return true;
			}
		}
		return false;
	}

	private static boolean isReady(Vec3d at, MotionGround ground) {
		return ground.ready((int) Math.floor(at.x() / CHUNK), (int) Math.floor(at.z() / CHUNK));
	}

	private static double speed(Flight now, Attitude next, Levers levers, PilotLimits limits, boolean grounded,
			boolean waits, double turned) {
		if (waits) {
			return Math.max(Math.min(now.speed(), limits.minSpeed()), now.speed() - SLOW_DOWN);
		}
		boolean boosts = levers.boost() && limits.canBoost();
		double target = target(levers, limits, grounded, boosts);
		double power = limits.acceleration() * (boosts ? BOOST : 1);
		boolean brakes = levers.brake() || grounded && levers.goesBack() && now.speed() > 0;
		double drag = limits.acceleration() * (brakes ? BRAKE : grounded ? 1 : DRAG);
		double driven = now.speed() < target ? Math.min(target, now.speed() + power)
			: Math.max(target, now.speed() - drag);
		if (grounded) {
			return driven;
		}
		double loss = limits.acceleration() * TURN_LOSS * Math.min(1, turned * TICKS_PER_SECOND / limits.pitchRate());
		double pulled = driven - GRAVITY * next.nose().y() - loss;
		double most = Math.max(boosts ? limits.boostSpeed() : limits.diveSpeed(), driven);
		return Math.clamp(pulled, 0, most);
	}

	private static double target(Levers levers, PilotLimits limits, boolean grounded, boolean boosts) {
		if (boosts) {
			return limits.boostSpeed();
		}
		if (grounded && levers.goesBack()) {
			return -REVERSE_SPEED;
		}
		if (grounded) {
			return levers.brake() ? 0 : levers.throttle() * (limits.hasFuel() ? limits.maxSpeed() : EMPTY_TANK_SPEED);
		}
		if (!limits.hasFuel() || levers.brake()) {
			return limits.minSpeed() * GLIDE;
		}
		return limits.minSpeed() + levers.throttle() * (limits.maxSpeed() - limits.minSpeed());
	}

	private static Vec3d path(Flight now, Attitude next, PilotLimits limits, boolean grounded, double speed) {
		boolean rolls = grounded && (speed < limits.minSpeed() || next.nose().y() <= 0);
		if (rolls) {
			return Heading.forward(next.yaw(), 0);
		}
		Vec3d path = now.path().lerp(next.nose(), FOLLOW);
		return path.length() < ON_GROUND ? next.nose() : path.normalize();
	}

	private static Way travel(Vec3d from, Vec3d path, double speed, boolean grounded, MotionGround ground) {
		int samples = (int) Math.ceil(Math.abs(speed) / SAMPLE);
		Vec3d at = from;
		for (int i = 0; i < samples; i++) {
			Vec3d next = at.add(path.scale(speed / samples));
			if (!isReady(next, ground)) {
				return new Way(at, false);
			}
			double floor = ground.height(next.x(), next.z());
			if (floor - next.y() > WHEEL_STEP + ON_GROUND) {
				return new Way(at, true);
			}
			boolean rolls = grounded && path.y() <= 0 && next.y() - floor <= WHEEL_STEP;
			at = new Vec3d(next.x(), Math.min(WingMovement.CEILING, rolls ? floor : Math.max(floor, next.y())), next.z());
		}
		return new Way(at, false);
	}

	private static Vec3d sunk(Vec3d at, double speed, PilotLimits limits, MotionGround ground) {
		double missing = Math.max(0, 1 - speed / limits.minSpeed());
		return new Vec3d(at.x(), Math.max(ground.height(at.x(), at.z()), at.y() - missing * SINK_PER_TICK), at.z());
	}
}
