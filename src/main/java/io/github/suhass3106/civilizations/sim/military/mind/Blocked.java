package io.github.suhass3106.civilizations.sim.military.mind;

import io.github.suhass3106.civilizations.sim.military.mind.SoldierView.PathState;
import io.github.suhass3106.civilizations.sim.military.mind.SoldierView.Way;
import java.util.Optional;

public final class Blocked {
	public enum Cause {
		FRIEND_IN_THE_WAY,
		NARROW_PLACE_FULL,
		SLOT_CLOSED,
		ENEMY_CLOSED,
		ALL_ENEMIES_CLOSED,
		CAUGHT,
		NO_WAY_OUT
	}

	public enum Answer {
		OTHER_SLOT,
		WAIT_AT_DOOR,
		FIND_A_LINE,
		OTHER_ENEMY,
		ASK_SQUAD,
		NEW_PATH,
		REPORT_TRAPPED
	}

	private Blocked() {
	}

	public static Optional<Cause> cause(Way way, boolean otherEnemies) {
		return switch (way.path()) {
			case GOOD -> onAGoodPath(way);
			case PARTIAL -> Optional.of(way.slot() + 1 < way.slots() ? Cause.SLOT_CLOSED : closed(way, otherEnemies));
			case NONE -> Optional.of(closed(way, otherEnemies));
			case STUCK -> stuck(way, otherEnemies);
		};
	}

	private static Optional<Cause> onAGoodPath(Way way) {
		if (way.narrowFull()) {
			return Optional.of(Cause.NARROW_PLACE_FULL);
		}
		return way.friendAhead() ? Optional.of(Cause.FRIEND_IN_THE_WAY) : Optional.empty();
	}

	private static Optional<Cause> stuck(Way way, boolean otherEnemies) {
		if (way.pushed()) {
			return Optional.empty();
		}
		return Optional.of(way.triedAgain() ? closed(way, otherEnemies) : Cause.CAUGHT);
	}

	private static Cause closed(Way way, boolean otherEnemies) {
		if (!way.wayBack()) {
			return Cause.NO_WAY_OUT;
		}
		return otherEnemies ? Cause.ENEMY_CLOSED : Cause.ALL_ENEMIES_CLOSED;
	}

	public static Answer answer(Cause cause, boolean archer) {
		return switch (cause) {
			case FRIEND_IN_THE_WAY, SLOT_CLOSED -> Answer.OTHER_SLOT;
			case NARROW_PLACE_FULL -> Answer.WAIT_AT_DOOR;
			case ENEMY_CLOSED -> archer ? Answer.FIND_A_LINE : Answer.OTHER_ENEMY;
			case ALL_ENEMIES_CLOSED -> archer ? Answer.FIND_A_LINE : Answer.ASK_SQUAD;
			case CAUGHT -> Answer.NEW_PATH;
			case NO_WAY_OUT -> Answer.REPORT_TRAPPED;
		};
	}

	public static boolean isFinal(PathState path) {
		return path == PathState.PARTIAL || path == PathState.NONE;
	}
}
