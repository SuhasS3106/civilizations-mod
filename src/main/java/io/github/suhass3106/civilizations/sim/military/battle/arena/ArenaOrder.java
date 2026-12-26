package io.github.suhass3106.civilizations.sim.military.battle.arena;

public record ArenaOrder(boolean attacks, boolean strict) {
	public static final ArenaOrder ATTACK = new ArenaOrder(true, false);
}
