package io.github.suhass3106.civilizations.block;

import io.github.suhass3106.civilizations.sim.show.PartMove;
import io.github.suhass3106.civilizations.sim.show.PartMove.Axis;
import java.util.Locale;
import net.minecraft.util.StringRepresentable;

public enum MovingPart implements StringRepresentable {
	RADAR_DISH(PartMove.radar(12, 0), MovingPart.FAR),
	WATER_WHEEL(PartMove.turns(Axis.X, 10), MovingPart.FAR);

	public static final int FAR = 128;
	public static final int NEAR = 64;

	private final PartMove move;
	private final int reach;
	private final String name = name().toLowerCase(Locale.ROOT);

	MovingPart(PartMove move, int reach) {
		this.move = move;
		this.reach = reach;
	}

	public PartMove move() {
		return move;
	}

	public int reach() {
		return reach;
	}

	@Override
	public String getSerializedName() {
		return name;
	}
}
