package io.github.suhass3106.civilizations.client.craft;

import io.github.suhass3106.civilizations.sim.military.craft.CraftControl;
import io.github.suhass3106.civilizations.sim.military.craft.CraftKind;
import io.github.suhass3106.civilizations.sim.military.craft.Lever;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Input;

final class CraftInput {
	private Input before = Input.EMPTY;
	private static final double CLIMB = 60;
	private double power;

	double power() {
		return power;
	}

	CraftControl read(CraftKind kind, LocalPlayer player) {
		Input keys = player.input.keyPresses;
		power = switch (kind) {
			case TETHER -> 0;
			case TRACK, HOVER -> axis(keys.forward(), keys.backward());
			case WING -> Lever.throttle(power, keys.forward(), keys.backward());
			case HULL -> Lever.engineStep(power, keys.forward() && !before.forward(), keys.backward() && !before.backward());
		};
		before = keys;
		if (kind == CraftKind.HOVER || kind == CraftKind.TETHER) {
			return new CraftControl(power, axis(keys.right(), keys.left()), player.getYRot(),
				CLIMB * axis(keys.sprint(), keys.jump()), false);
		}
		return new CraftControl(power, axis(keys.right(), keys.left()), player.getYRot(), player.getXRot(), keys.jump());
	}

	private static double axis(boolean more, boolean less) {
		return (more ? 1 : 0) - (less ? 1 : 0);
	}
}
