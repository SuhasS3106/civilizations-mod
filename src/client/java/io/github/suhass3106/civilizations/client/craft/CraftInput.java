package io.github.suhass3106.civilizations.client.craft;

import io.github.suhass3106.civilizations.sim.military.craft.CraftControl;
import io.github.suhass3106.civilizations.sim.military.craft.Lever;
import io.github.suhass3106.civilizations.sim.military.craft.SampleCraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Input;

final class CraftInput {
	private Input before = Input.EMPTY;
	private double power;

	double power() {
		return power;
	}

	CraftControl read(SampleCraft sample, LocalPlayer player) {
		Input keys = player.input.keyPresses;
		power = switch (sample) {
			case TANK -> axis(keys.forward(), keys.backward());
			case AIRCRAFT -> Lever.throttle(power, keys.forward(), keys.backward());
			case SHIP -> Lever.engineStep(power, keys.forward() && !before.forward(), keys.backward() && !before.backward());
		};
		before = keys;
		return new CraftControl(power, axis(keys.right(), keys.left()), player.getYRot(), player.getXRot(), keys.jump());
	}

	private static double axis(boolean more, boolean less) {
		return (more ? 1 : 0) - (less ? 1 : 0);
	}
}
