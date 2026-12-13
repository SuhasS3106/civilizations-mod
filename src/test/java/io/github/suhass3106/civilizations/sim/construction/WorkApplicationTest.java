package io.github.suhass3106.civilizations.sim.construction;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.construction.WorkApplication.Action;
import io.github.suhass3106.civilizations.sim.construction.WorkApplication.Kind;
import org.junit.jupiter.api.Test;

class WorkApplicationTest {
	private static final Pos P = new Pos(0, 64, 0);
	private static final String AIR = "minecraft:air";

	private static Action decide(WorkKind kind, String target, String expected, String current) {
		return WorkApplication.decide(new WorkItem(kind, P, target, expected, 1), current);
	}

	@Test
	void placeOnCorrectBlockSkips() {
		assertEquals(Kind.SKIP, decide(WorkKind.PLACE, "minecraft:stone", null, "minecraft:stone").kind());
	}

	@Test
	void clearOfPlannedPlantCredits() {
		Action action = decide(WorkKind.CLEAR, AIR, "minecraft:poppy", "minecraft:poppy");
		assertEquals(Kind.SET_AND_CREDIT, action.kind());
		assertEquals("minecraft:poppy", action.credit());
	}

	@Test
	void clearOfChangedBlockSkips() {
		assertEquals(Kind.SKIP, decide(WorkKind.CLEAR, AIR, "minecraft:poppy", "minecraft:chest[facing=north]").kind());
	}

	@Test
	void levelRemovalCreditsOnlyOnMatch() {
		Action match = decide(WorkKind.LEVEL, AIR, "minecraft:grass_block[snowy=false]", "minecraft:grass_block[snowy=true]");
		assertEquals(Kind.SET_AND_CREDIT, match.kind());
		assertEquals("minecraft:grass_block", match.credit());
		assertEquals(Kind.SET, decide(WorkKind.LEVEL, AIR, "minecraft:grass_block[snowy=false]", "minecraft:stone").kind());
	}

	@Test
	void placeOverOtherBlockSets() {
		assertEquals(Kind.SET, decide(WorkKind.PLACE, "minecraft:stone", null, "minecraft:dirt").kind());
	}

	@Test
	void removeNeverCredits() {
		assertEquals(Kind.SET, decide(WorkKind.REMOVE, AIR, "minecraft:stone", "minecraft:stone").kind());
	}

	@Test
	void salvageCreditsOnMatch() {
		assertEquals(Kind.SET_AND_CREDIT, decide(WorkKind.SALVAGE, AIR, "minecraft:stone", "minecraft:stone").kind());
		assertEquals(Kind.SET, decide(WorkKind.SALVAGE, AIR, "minecraft:stone", "minecraft:dirt").kind());
	}

	@Test
	void trackedScaffoldingIsOverwrittenWithoutCredit() {
		WorkItem clear = new WorkItem(WorkKind.CLEAR, P, AIR, "minecraft:poppy", 1);
		assertEquals(Kind.SKIP, WorkApplication.decide(clear, "minecraft:scaffolding[distance=0]", false).kind());
		assertEquals(Kind.SET, WorkApplication.decide(clear, "minecraft:scaffolding[distance=0]", true).kind());
		WorkItem place = new WorkItem(WorkKind.PLACE, P, "minecraft:stone", null, 1);
		assertEquals(Kind.SET, WorkApplication.decide(place, "minecraft:scaffolding[distance=0]", true).kind());
	}
}
