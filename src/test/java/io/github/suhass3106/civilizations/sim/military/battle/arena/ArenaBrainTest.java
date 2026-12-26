package io.github.suhass3106.civilizations.sim.military.battle.arena;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.military.CombatValues;
import io.github.suhass3106.civilizations.sim.military.battle.arena.ArenaSetup.Start;
import io.github.suhass3106.civilizations.sim.military.brain.Brain;
import io.github.suhass3106.civilizations.sim.military.brain.BrainLevel;
import io.github.suhass3106.civilizations.sim.military.brain.Network;
import io.github.suhass3106.civilizations.sim.military.mind.ActionKind;
import java.util.List;
import org.junit.jupiter.api.Test;

class ArenaBrainTest {
	private static final CombatValues SWORD = new CombatValues(24, 6, 20, 2.5, "sword", 10, 0, 0, 0, 0, true);
	private static final CombatValues BOW = new CombatValues(20, 4, 40, 32, "bow", 0, 0, 0, 0, 0, false);
	private static final ArenaMind HOLD = view -> ActionKind.HOLD;
	private static final int TICKS = 100;
	private static final double START = 5;

	private static Brain thatAlwaysSelects(ActionKind action) {
		int[] layers = BrainLevel.MILITIA.layers(Brain.OUTPUTS);
		float[] weights = new float[Network.size(layers)];
		int weightsOfAnOutput = layers[layers.length - 2] + 1;
		weights[weights.length - (Brain.OUTPUTS - action.ordinal()) * weightsOfAnOutput] = 1;
		return new Brain(BrainLevel.MILITIA, new Network(layers, weights));
	}

	private static double placeOfAnArcher(int ammunition) {
		Start archer = new Start(START, 5, BOW, true, ammunition, 0.2);
		Start enemy = new Start(35, 5, SWORD, false, 0, 0.2);
		ArenaBrain mind = new ArenaBrain(thatAlwaysSelects(ActionKind.ATTACK), thatAlwaysSelects(ActionKind.HOLD),
			ArenaOrder.ATTACK, 1);
		return Arena.run(new ArenaSetup(new ArenaGround(40, 10), List.of(archer), List.of(enemy), TICKS), mind, HOLD, 1)
			.fates().getFirst().x();
	}

	@Test
	void archerUsesTheShooterBrainWhileItHasArrows() {
		assertEquals(START, placeOfAnArcher(32), 0.5);
	}

	@Test
	void archerWithoutArrowsUsesTheCloseBrain() {
		assertTrue(placeOfAnArcher(0) > START + 3, "the archer goes to the enemy");
	}
}
