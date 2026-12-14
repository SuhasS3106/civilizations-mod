package io.github.suhass3106.civilizations.sim.rail.build;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.BridgeSpan;
import io.github.suhass3106.civilizations.sim.rail.BridgeStyle;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.build.CantileverBridge.Piece;
import io.github.suhass3106.civilizations.sim.rail.build.CantileverBridge.Role;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class CantileverBridgeTest {
	private static final BridgeSpan SPAN = new BridgeSpan(0, 100, CardinalDir.EAST, 8, BridgeStyle.CANTILEVER);
	private static final int DECK = 70;
	private static final int CLEAR_FROM = 71;

	private static List<Piece> at(int u, int w) {
		return CantileverBridge.pieces(SPAN, u + 0.5, w, DECK, CLEAR_FROM, 50, 50, 24);
	}

	private static Map<Integer, Piece> byY(List<Piece> pieces) {
		return pieces.stream().collect(Collectors.toMap(Piece::y, Function.identity()));
	}

	private static boolean has(List<Piece> pieces, int y, String block) {
		return pieces.stream().anyMatch(p -> p.y() == y && p.block().equals(block));
	}

	private static int chord(int u) {
		return at(u, 3).stream().filter(p -> p.block().equals(RailVoxelizer.BRICKS)).mapToInt(Piece::y).max()
			.orElseThrow();
	}

	@Test
	void piersAreEvenlySpaced() {
		assertEquals(List.of(4, 27, 50, 73, 96), CantileverBridge.supports(SPAN));
		List<Piece> pier = CantileverBridge.pieces(SPAN, 27.5, 0, DECK, CLEAR_FROM, 50, 50, 24);
		assertTrue(has(pier, 50, RailVoxelizer.BRICKS));
		assertTrue(has(pier, 69, RailVoxelizer.BRICKS));
	}

	@Test
	void deckIsSymmetric() {
		for (int u = 4; u <= 96; u++) {
			assertEquals(at(u, -3), at(u, 3));
			assertEquals(at(u, -2), at(u, 2));
		}
	}

	@Test
	void trussPeaksOverPiersAndAbutments() {
		assertEquals(80, chord(27));
		assertEquals(76, chord(4));
	}

	@Test
	void haunchStaysAboveTheFloor() {
		List<Integer> supports = CantileverBridge.supports(SPAN);
		for (int u = 4; u <= 96; u++) {
			if (supports.contains(u)) {
				continue;
			}
			for (int w = -3; w <= 3; w++) {
				for (Piece p : CantileverBridge.pieces(SPAN, u + 0.5, w, DECK, CLEAR_FROM, 50, 68, 24)) {
					assertTrue(p.y() >= 68, "u " + u + " w " + w + " y " + p.y());
				}
			}
		}
	}

	@Test
	void portalHasAHangingLantern() {
		int beam = CLEAR_FROM + RailVoxelizer.CLEARANCE;
		List<Piece> centre = at(28, 0);
		assertTrue(centre.contains(new Piece(beam - 1, RailVoxelizer.HANGING_LANTERN, Role.HANGING)));
		assertTrue(has(centre, beam, RailVoxelizer.BRICKS));
	}

	@Test
	void marginIsNotCore() {
		assertFalse(CantileverBridge.inCore(SPAN, 2.5));
		assertTrue(CantileverBridge.inCore(SPAN, 50));
	}

	@Test
	void shortSpanHasNoCore() {
		BridgeSpan span = new BridgeSpan(0, 8, CardinalDir.EAST, 8, BridgeStyle.CANTILEVER);
		assertFalse(CantileverBridge.inCore(span, 4));
		assertTrue(CantileverBridge.pieces(span, 4, 0, DECK, CLEAR_FROM, 50, 50, 24).isEmpty());
	}

	@Test
	void trussHasNoFloatingWalls() {
		for (int u = 4; u <= 96; u++) {
			Map<Integer, Piece> pieces = byY(at(u, 3));
			for (Piece p : pieces.values()) {
				if (p.block().equals(RailVoxelizer.WALL)) {
					boolean held = pieces.containsKey(p.y() + 1) || pieces.containsKey(p.y() - 1);
					assertTrue(held, "u " + u + " y " + p.y());
				}
			}
		}
	}

	@Test
	void parapetHasNoGap() {
		for (int u = 4; u <= 96; u++) {
			assertTrue(byY(at(u, 3)).containsKey(DECK + 1), "u " + u);
		}
	}

	@Test
	void archStairsFaceThePier() {
		Map<Integer, Piece> before = byY(CantileverBridge.pieces(SPAN, 26.5, 0, 80, 81, 50, 50, 24));
		Map<Integer, Piece> after = byY(CantileverBridge.pieces(SPAN, 28.5, 0, 80, 81, 50, 50, 24));
		assertEquals("minecraft:stone_brick_stairs[facing=east,half=top]", before.get(79).block());
		assertEquals("minecraft:stone_brick_stairs[facing=west,half=top]", after.get(79).block());
	}
}
