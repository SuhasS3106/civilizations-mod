package io.github.suhass3106.civilizations.sim.military.mind;

import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.mind.SoldierView.Arms;
import io.github.suhass3106.civilizations.sim.military.mind.SoldierView.Foe;
import io.github.suhass3106.civilizations.sim.military.mind.SoldierView.PathState;
import io.github.suhass3106.civilizations.sim.military.mind.SoldierView.Way;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;

final class ViewMaker {
	static final SoldierId ME = new SoldierId(1, 2);
	private boolean danger;
	private boolean ready = true;
	private boolean archer;
	private boolean shield;
	private boolean line;
	private boolean friendInFront;
	private boolean aimedAt;
	private Way way = Way.OPEN;
	private OptionalInt claim = OptionalInt.empty();
	private final List<Foe> foes = new ArrayList<>();

	ViewMaker danger() {
		danger = true;
		return this;
	}

	ViewMaker notReady() {
		ready = false;
		return this;
	}

	ViewMaker archer() {
		archer = true;
		line = true;
		return this;
	}

	ViewMaker shield() {
		shield = true;
		return this;
	}

	ViewMaker noLine() {
		line = false;
		return this;
	}

	ViewMaker friendInFront() {
		friendInFront = true;
		return this;
	}

	ViewMaker aimedAt() {
		aimedAt = true;
		return this;
	}

	ViewMaker claim(int foe) {
		claim = OptionalInt.of(foe);
		return this;
	}

	ViewMaker foe(int id, double distance) {
		foes.add(new Foe(id, new Vec3d(0, 0, distance), distance <= 2, false, true));
		return this;
	}

	ViewMaker creeper(int id, double distance) {
		foes.add(new Foe(id, new Vec3d(0, 0, distance), distance <= 2, true, true));
		return this;
	}

	ViewMaker path(PathState path) {
		way = new Way(path, 0, 1, false, false, false, false, true);
		return this;
	}

	ViewMaker way(Way other) {
		way = other;
		return this;
	}

	ViewMaker noWayBack() {
		way = new Way(way.path(), way.slot(), way.slots(), way.friendAhead(), way.narrowFull(), way.triedAgain(),
			way.pushed(), false);
		return this;
	}

	SoldierView make() {
		return new SoldierView(ME, Senses.NONE, Vec3d.ZERO, 0, danger, new Arms(ready, archer, shield), way, claim, foes,
			line, friendInFront, aimedAt);
	}
}
