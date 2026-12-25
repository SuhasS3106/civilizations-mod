package io.github.suhass3106.civilizations.sim.military.mind;

import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

public record SoldierView(SoldierId id, Senses senses, Vec3d position, double yaw, boolean inDanger, Arms arms,
		Way way, OptionalInt claim, List<Foe> foes, boolean lineToTarget, boolean friendInFront, boolean aimedAt) {
	public enum PathState {
		GOOD,
		PARTIAL,
		NONE,
		STUCK
	}

	public record Arms(boolean ready, boolean archer, boolean shield, boolean bayonet, boolean bayonetReady,
			double range, boolean mayThrow) {
		public Arms(boolean ready, boolean archer, boolean shield) {
			this(ready, archer, shield, false, false, RuleMind.SHOT_RANGE, false);
		}
	}

	public record Way(PathState path, int slot, int slots, boolean friendAhead, boolean narrowFull, boolean triedAgain,
			boolean pushed, boolean wayBack) {
		public static final Way OPEN = new Way(PathState.GOOD, 0, 1, false, false, false, false, true);
	}

	public record Foe(int id, Vec3d place, boolean inReach, boolean explodes, boolean free) {
	}

	public SoldierView {
		foes = List.copyOf(foes);
	}

	public Optional<Foe> claimed() {
		return claim.isEmpty() ? Optional.empty() : foes.stream().filter(f -> f.id() == claim.getAsInt()).findFirst();
	}

	public Optional<Foe> nearest() {
		return foes.stream().min(Comparator.comparingDouble(this::distance));
	}

	public double distance(Foe foe) {
		return foe.place().subtract(position).length();
	}

	public boolean mayAttack(Foe foe) {
		return arms.archer() || !foe.explodes();
	}
}
