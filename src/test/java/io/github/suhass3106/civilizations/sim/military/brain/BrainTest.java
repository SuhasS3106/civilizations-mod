package io.github.suhass3106.civilizations.sim.military.brain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.military.mind.ActionKind;
import io.github.suhass3106.civilizations.sim.military.mind.Senses;
import io.github.suhass3106.civilizations.sim.military.mind.Senses.Foe;
import io.github.suhass3106.civilizations.sim.military.mind.Senses.Friends;
import io.github.suhass3106.civilizations.sim.military.mind.Senses.Group;
import io.github.suhass3106.civilizations.sim.military.mind.Senses.Land;
import io.github.suhass3106.civilizations.tools.brain.BrainJudge;
import io.github.suhass3106.civilizations.tools.brain.BrainJudge.Share;
import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class BrainTest {
	private static final double LEAST_SHARE = 60;
	private static final double LEAST_SHARE_OF_PROFESSIONALS = 53;
	private static final int SETUPS = 1000;

	private static Senses filled(double value) {
		Foe foe = new Foe(value, value, value, value, value, value);
		return new Senses(new Senses.Self(value, value, value, value, value, value, value, value),
			new Senses.Duty(value, value, value, value, value, value, value), List.of(foe, foe, foe),
			new Friends(value, value, value, value, value, value), new Land(value, value, value, value, value),
			new Group(value, value, value, value));
	}

	private static Network random(BrainLevel level, long seed) {
		Random random = new Random(seed);
		int[] layers = level.layers(Brain.OUTPUTS);
		float[] weights = new float[Network.size(layers)];
		for (int i = 0; i < weights.length; i++) {
			weights[i] = (float) random.nextGaussian();
		}
		return new Network(layers, weights);
	}

	@Test
	void levelOneSeesOnlyItsOwnFight() {
		float[] inputs = Inputs.of(filled(1), BrainLevel.MILITIA);
		for (int i = 0; i < inputs.length; i++) {
			assertEquals(i < 21 ? 1 : 0, inputs[i], "input " + i);
		}
	}

	@Test
	void eachLevelSeesMoreThanTheLevelBelow() {
		int before = 0;
		for (BrainLevel level : BrainLevel.values()) {
			int seen = 0;
			for (float input : Inputs.of(filled(1), level)) {
				seen += input == 1 ? 1 : 0;
			}
			assertTrue(seen > before, level + " sees " + seen);
			before = seen;
		}
		assertEquals(BrainLevel.INPUTS, before);
	}

	@Test
	void inputsStayBetweenMinusOneAndOne() {
		for (double value : new double[] {-9, 9, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
			for (float input : Inputs.of(filled(value), BrainLevel.PROFESSIONAL)) {
				assertTrue(input >= -1 && input <= 1, value + " gives " + input);
			}
		}
	}

	@Test
	void forbiddenActionIsNeverSelected() {
		Random random = new Random(3);
		for (int i = 0; i < 10_000; i++) {
			List<ActionKind> kinds = new ArrayList<>(List.of(ActionKind.values()));
			Collections.shuffle(kinds, random);
			Set<ActionKind> permitted = EnumSet.copyOf(kinds.subList(0, 1 + random.nextInt(kinds.size())));
			Brain brain = new Brain(BrainLevel.MILITIA, random(BrainLevel.MILITIA, i));
			assertTrue(permitted.contains(brain.choose(filled(random.nextDouble(-1, 1)), permitted)));
		}
	}

	@Test
	void soldierHoldsWhenNothingIsPermitted() {
		assertEquals(ActionKind.HOLD, new Brain(BrainLevel.MILITIA, random(BrainLevel.MILITIA, 1))
			.choose(filled(1), EnumSet.noneOf(ActionKind.class)));
	}

	@Test
	void missingOrWrongFileGivesNoBrainAndAMessage() {
		List<String> log = new ArrayList<>();
		BrainSet none = BrainSet.load(name -> Optional.empty(), log::add);
		assertEquals(BrainKind.values().length * BrainLevel.values().length, log.size());
		assertEquals(Optional.empty(), none.of(BrainKind.CLOSE, BrainLevel.MILITIA));
		BrainSet wrong = BrainSet.load(name -> Optional.of(new ByteArrayInputStream(new byte[] {2, 0, 1, 0, 1, 0, 0})),
			log::add);
		assertEquals(Optional.empty(), wrong.of(BrainKind.SHOOTER, BrainLevel.VETERAN));
	}

	@ParameterizedTest
	@EnumSource(value = BrainLevel.class, names = "MILITIA", mode = EnumSource.Mode.EXCLUDE)
	void levelWinsAgainstTheLevelBelow(BrainLevel level) {
		BrainSet brains = BrainJudge.load(BrainJudge.FOLDER);
		BrainLevel below = BrainLevel.values()[level.ordinal() - 1];
		Share share = BrainJudge.judge(BrainJudge.brain(brains, level), BrainJudge.brain(brains, below), SETUPS);
		double least = level == BrainLevel.PROFESSIONAL ? LEAST_SHARE_OF_PROFESSIONALS : LEAST_SHARE;
		assertTrue(share.won() >= least, level + " against " + below + ": " + share);
	}
}
