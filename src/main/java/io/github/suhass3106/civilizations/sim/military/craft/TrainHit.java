package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.march.TrainMarch;
import io.github.suhass3106.civilizations.sim.rail.train.CarKind;
import io.github.suhass3106.civilizations.sim.rail.train.TrainState;

public final class TrainHit {
	private static final double HEIGHT = 3 * CarKind.SCALE;

	private TrainHit() {
	}

	public static CraftShape shape(CarKind car) {
		return new CraftShape("train", CraftKind.RAIL, (int) Math.ceil(car.length()), 2 * CarKind.HALF_WIDTH, HEIGHT, 0,
			0, 0, 0, CraftShape.Take.PROPELLER, CraftShape.inTheMiddle(0), CraftShape.Handling.PROPELLER, Weight.HEAVY);
	}

	public static void on(CivWorldState state, TrainState train, double lostShare) {
		TrainMarch.hit(state, train, lostShare);
		train.velocity = 0;
		train.food -= Math.round(train.food * lostShare);
		train.cargo.replaceAll((item, amount) -> amount - Math.round(amount * lostShare));
		train.cargo.values().removeIf(amount -> amount <= 0);
	}
}
