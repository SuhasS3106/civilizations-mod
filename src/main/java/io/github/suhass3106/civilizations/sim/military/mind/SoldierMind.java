package io.github.suhass3106.civilizations.sim.military.mind;

public interface SoldierMind {
	SoldierAction decide(SoldierView view, SquadPlan plan);
}
