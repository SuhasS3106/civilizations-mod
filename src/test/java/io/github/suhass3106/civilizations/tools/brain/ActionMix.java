package io.github.suhass3106.civilizations.tools.brain;

import io.github.suhass3106.civilizations.sim.military.battle.arena.Arena;
import io.github.suhass3106.civilizations.sim.military.battle.arena.ArenaMind;
import io.github.suhass3106.civilizations.sim.military.battle.arena.ArenaView;
import io.github.suhass3106.civilizations.sim.military.brain.BrainKind;
import io.github.suhass3106.civilizations.sim.military.brain.BrainLevel;
import io.github.suhass3106.civilizations.sim.military.brain.BrainSet;
import io.github.suhass3106.civilizations.sim.military.mind.ActionKind;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

public final class ActionMix {
	private static final int BATTLES = 100;

	private record Counting(ArenaMind mind, Map<String, Integer> counts) implements ArenaMind {
		@Override
		public ActionKind act(ArenaView view) {
			ActionKind action = mind.act(view);
			String weapon = view.self().cooldown() > 0 ? "waits" : "ready";
			counts.merge(range(view.distance()) + ", " + weapon + ", " + action, 1, Integer::sum);
			return action;
		}

		private static String range(double distance) {
			return distance <= 3 ? "0-3" : distance <= 6 ? "3-6" : distance <= 8 ? "6-8" : distance <= 16 ? "8-16" : "16+";
		}

		@Override
		public int decisionTicks() {
			return mind.decisionTicks();
		}
	}

	private ActionMix() {
	}

	public static void main(String[] args) throws IOException {
		BrainSet brains = BrainJudge.load(Path.of(args[0]));
		for (BrainLevel level : BrainLevel.values()) {
			if (brains.of(BrainKind.CLOSE, level).isPresent()) {
				List.of(false, true).forEach(archers -> print(brains, level, archers));
			}
		}
	}

	private static void print(BrainSet brains, BrainLevel level, boolean archers) {
		Map<String, Integer> counts = new TreeMap<>();
		for (int i = 0; i < BATTLES; i++) {
			Arena.run(RandomBattles.likeTheGame(archers, i), new Counting(BrainJudge.brain(brains, level).mind(i), counts),
				BrainJudge.rules().mind(i), i);
		}
		double all = counts.values().stream().mapToInt(count -> count).sum();
		counts.forEach((name, count) -> System.out.printf(Locale.ROOT, "| %s | %s | %s | %.1f %% |%n", level,
			archers ? "archers" : "swords", name, 100 * count / all));
	}
}
