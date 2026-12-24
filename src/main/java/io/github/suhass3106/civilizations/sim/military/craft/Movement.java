package io.github.suhass3106.civilizations.sim.military.craft;

public interface Movement {
	CraftMotion step(CraftMotion now, CraftControl control, MovementProfile profile, MotionGround ground);
}
