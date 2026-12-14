package io.github.suhass3106.civilizations.sim.rail.train;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.ChunkSpan;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.RouteChain;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.build.ChunkIndex;
import java.util.List;
import org.junit.jupiter.api.Test;

class LookaheadTest {
	private static final double MAX_SPEED = 0.8;
	private static final double DECELERATION = 0.008;
	private static final double LENGTH = 600;

	private static RailEdge builtLine() {
		RailEdge edge = new RailEdge(1, EdgeKind.MAIN, 1, 2, List.of(CubicBezier3D.line(
			new Vec3d(0.5, 64, 8.5), new Vec3d(LENGTH + 0.5, 64, 8.5))));
		ChunkIndex.reindex(edge);
		for (int i = 0; i < edge.chunkIndex.size(); i++) {
			edge.stampedTo.put(i, edge.chunkIndex.get(i).sMax());
		}
		return edge;
	}

	private static RouteChain chain(RailEdge edge) {
		return new RouteChain(List.of(new RailSpline(edge.segments)), List.of(false));
	}

	private static int entryAfter(RailEdge edge, double s) {
		for (int i = 0; i < edge.chunkIndex.size(); i++) {
			if (edge.chunkIndex.get(i).sMin() > s) {
				return i;
			}
		}
		throw new AssertionError("no entry after " + s);
	}

	@Test
	void allBuiltAndLoadedGivesNoLimit() {
		RailEdge edge = builtLine();
		assertEquals(Double.POSITIVE_INFINITY,
			Lookahead.limit(chain(edge), List.of(edge), 10, MAX_SPEED, DECELERATION, c -> true));
	}

	@Test
	void limitStopsBeforeUnbuiltTrack() {
		RailEdge edge = builtLine();
		int entry = entryAfter(edge, 60);
		ChunkSpan span = edge.chunkIndex.get(entry);
		edge.stampedTo.put(entry, span.sMax() - 1);
		assertEquals(span.sMin(), Lookahead.limit(chain(edge), List.of(edge), 10, MAX_SPEED, DECELERATION, c -> true),
			1e-9);
	}

	@Test
	void unloadedChunkAheadGivesALimit() {
		RailEdge edge = builtLine();
		ChunkSpan span = edge.chunkIndex.get(entryAfter(edge, 60));
		double limit = Lookahead.limit(chain(edge), List.of(edge), 10, MAX_SPEED, DECELERATION,
			c -> !c.equals(span.chunk()));
		assertEquals(span.sMin(), limit, 1e-9);
	}

	@Test
	void lookaheadIsLongerThanTheBrakingDistance() {
		RailEdge edge = builtLine();
		double braking = MAX_SPEED * MAX_SPEED / (2 * DECELERATION);
		ChunkSpan span = edge.chunkIndex.get(entryAfter(edge, 10 + braking + 1));
		double limit = Lookahead.limit(chain(edge), List.of(edge), 10, MAX_SPEED, DECELERATION,
			c -> !c.equals(span.chunk()));
		assertTrue(limit <= span.sMin(), "limit " + limit);
	}

	@Test
	void reversedPartCountsFromItsEnd() {
		RailEdge edge = builtLine();
		RouteChain reversed = new RouteChain(List.of(new RailSpline(edge.segments)), List.of(true));
		ChunkSpan span = edge.chunkIndex.get(entryAfter(edge, LENGTH - 80));
		double limit = Lookahead.limit(reversed, List.of(edge), 10, MAX_SPEED, DECELERATION,
			c -> !c.equals(span.chunk()));
		assertEquals(LENGTH - span.sMax(), limit, 1e-6);
	}
}
