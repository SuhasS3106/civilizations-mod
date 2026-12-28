package io.github.suhass3106.civilizations.client.craft;

import io.github.suhass3106.civilizations.military.craft.CraftBody;
import io.github.suhass3106.civilizations.sim.military.craft.CraftControl;
import io.github.suhass3106.civilizations.sim.military.craft.CraftKind;
import io.github.suhass3106.civilizations.sim.military.craft.Lever;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Input;

final class CraftInput {
	private Input before = Input.EMPTY;
	private static final double CLIMB = 60;
	private double power;

	double power() {
		return power;
	}

	CraftControl read(CraftBody body, LocalPlayer player) {
		CraftKind kind = body.kind();
		Input keys = player.input.keyPresses;
		power = switch (kind) {
			case TETHER, WING, HOVER -> 0;
			case TRACK, RAIL -> axis(keys.forward(), keys.backward());
			case HULL -> Lever.engineStep(power, keys.forward() && !before.forward(), keys.backward() && !before.backward());
		};
		before = keys;
		if (kind == CraftKind.TETHER) {
			return new CraftControl(power, axis(keys.right(), keys.left()), player.getYRot(),
				CLIMB * axis(keys.sprint(), keys.jump()), false);
		}
		double keyed = axis(keys.right(), keys.left());
		double turn = keyed == 0 && power == 0 && body.turnsToTheLook()
			? turnToTheLook(player.getYRot() - body.getYRot(), body.profile().turnDegrees()) : keyed;
		return new CraftControl(power, turn, player.getYRot(), player.getXRot(), keys.jump());
	}

	CraftControl withoutHands(CraftBody body) {
		power = body.kind() == CraftKind.HULL ? power : 0;
		before = Input.EMPTY;
		return new CraftControl(power, 0, body.getYRot(), 0, false);
	}

	static double turnToTheLook(float away, double fastest) {
		return Math.clamp(Mth.wrapDegrees(away) / fastest, -1, 1);
	}

	private static double axis(boolean more, boolean less) {
		return (more ? 1 : 0) - (less ? 1 : 0);
	}
}
