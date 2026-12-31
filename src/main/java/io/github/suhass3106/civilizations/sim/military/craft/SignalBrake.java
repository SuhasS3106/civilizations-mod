package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.rail.train.CraftSections.Red;

public final class SignalBrake {
	private enum Step {
		OPEN,
		BRAKES,
		CAN_BE_RELEASED,
		RELEASED
	}

	private Step step = Step.OPEN;

	public static CraftControl obey(CraftControl wanted, CraftMotion now, Red red) {
		return isRed(wanted, now, red)
			? new CraftControl(0, wanted.turn(), wanted.noseYaw(), wanted.nosePitch(), true) : wanted;
	}

	public CraftControl control(CraftControl wanted, CraftMotion now, Red red) {
		if (red.equals(Red.NONE)) {
			step = Step.OPEN;
		} else if (step == Step.OPEN && isRed(wanted, now, red)) {
			step = Step.BRAKES;
		} else if (step == Step.BRAKES && now.speed() == 0 && wanted.power() == 0) {
			step = Step.CAN_BE_RELEASED;
		} else if (step == Step.CAN_BE_RELEASED && wanted.power() != 0) {
			step = Step.RELEASED;
		}
		return step == Step.RELEASED ? wanted : obey(wanted, now, red);
	}

	public boolean holds() {
		return step == Step.BRAKES || step == Step.CAN_BE_RELEASED;
	}

	private static boolean isRed(CraftControl wanted, CraftMotion now, Red red) {
		double way = now.speed() != 0 ? now.speed() : wanted.power();
		return way > 0 && red.ahead() || way < 0 && red.behind();
	}
}
