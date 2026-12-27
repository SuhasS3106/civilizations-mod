package io.github.suhass3106.civilizations.sim.military.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.show.VoiceBudget;
import io.github.suhass3106.civilizations.sim.show.VoiceBudget.Speaker;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class EngineToneTest {
	private static final int MANY = 30;
	private static final double FAR_APART = 13;

	@Test
	void pitchRisesWithTheSpeed() {
		for (CraftKind kind : List.of(CraftKind.TRACK, CraftKind.WING, CraftKind.HOVER, CraftKind.HULL)) {
			EngineTone slow = EngineTone.engine(kind, true, 0);
			EngineTone fast = EngineTone.engine(kind, true, 1);
			assertTrue(fast.pitch() > slow.pitch(), kind + " pitch");
			assertTrue(fast.volume() > slow.volume(), kind + " volume");
			assertTrue(slow.volume() > 0, kind + " idles");
		}
	}

	@Test
	void parkedVehicleIsSilent() {
		assertEquals(0, EngineTone.engine(CraftKind.TRACK, false, 1).volume());
		assertEquals(0, EngineTone.booster(false).volume());
		assertEquals(0, EngineTone.turret(0).volume());
		assertTrue(EngineTone.turret(-2).volume() > 0);
	}

	@Test
	void pitchStaysInTheLimits() {
		assertEquals(EngineTone.HIGHEST_PITCH, EngineTone.engine(CraftKind.WING, true, 9).higher(5).pitch());
		assertEquals(EngineTone.LOWEST_PITCH, EngineTone.engine(CraftKind.WING, true, 0).higher(0.1).pitch());
	}

	@Test
	void aStoppedEngineKeepsItsPitchUntilItIsQuiet() {
		EngineTone tone = new EngineTone(1, 1.2).towards(EngineTone.SILENT, 0.5);
		assertEquals(0.5, tone.volume());
		assertEquals(1.2, tone.pitch());
	}

	@Test
	void aBombSoundsLowerWhenItFallsFaster() {
		assertTrue(EngineTone.fallingBomb(1.5).pitch() < EngineTone.fallingBomb(0.2).pitch());
	}

	@Test
	void onlyTheNearestVehiclesAreHeard() {
		List<Speaker<Integer>> speakers = new ArrayList<>();
		for (int i = MANY; i > 0; i--) {
			double away = i * FAR_APART;
			speakers.add(new Speaker<>(i, "engine", away, 0, 0, away, 1000));
		}
		List<Integer> heard = VoiceBudget.nearest(speakers, VoiceBudget.MAX_CRAFT_VOICES);
		assertEquals(VoiceBudget.MAX_CRAFT_VOICES, heard.size());
		assertEquals(1, heard.getFirst());
		assertEquals(VoiceBudget.MAX_CRAFT_VOICES, heard.getLast());
	}
}
