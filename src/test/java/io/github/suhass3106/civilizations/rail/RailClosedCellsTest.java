package io.github.suhass3106.civilizations.rail;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.JunctionSpec;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNode;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.plan.LineBrief;
import io.github.suhass3106.civilizations.sim.rail.plan.RouteSearch;
import io.github.suhass3106.civilizations.sim.rail.plan.SearchLimits;
import io.github.suhass3106.civilizations.sim.rail.plan.SearchResult;
import io.github.suhass3106.civilizations.sim.rail.plan.TerrainProbe;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RailClosedCellsTest {
	private static final TerrainProbe FLAT_LAND = new TerrainProbe() {
		@Override
		public int groundY(int x, int z) {
			return 64;
		}

		@Override
		public boolean ocean(int x, int z) {
			return false;
		}

		@Override
		public boolean river(int x, int z) {
			return false;
		}
	};

	@Test
	void sharedNodeOpensLeadOutButKeepsMiddleClosed() {
		CivWorldState state = new CivWorldState();
		RailNode a = new RailNode(state.rail.newId(), new Vec3d(8.5, 64, 8.5), CardinalDir.EAST, 1, 1);
		RailNode b = new RailNode(state.rail.newId(), new Vec3d(208.5, 64, 8.5), CardinalDir.WEST, 2, 2);
		RailNode c = new RailNode(state.rail.newId(), new Vec3d(104.5, 64, 152.5), CardinalDir.NORTH, 3, 3);
		state.rail.nodes.addAll(List.of(a, b, c));
		RailEdge existing = new RailEdge(state.rail.newId(), EdgeKind.MAIN, a.id(), b.id(),
			List.of(CubicBezier3D.line(a.position(), b.position())));
		existing.status = EdgeStatus.ACTIVE;
		state.rail.edges.add(existing);

		Set<Long> closedFromA = RailClosedCells.of(state, a.id(), c.id());
		assertFalse(closedFromA.contains(ChunkKey.ofBlock(24, 24).packed()));
		assertTrue(closedFromA.contains(ChunkKey.ofBlock(104, 8).packed()));
		assertInstanceOf(SearchResult.Found.class, find(FLAT_LAND, a, c, closedFromA));
	}

	private static SearchResult find(TerrainProbe probe, RailNode from, RailNode to, Set<Long> closed) {
		return RouteSearch.find(new LineBrief(new JunctionSpec(from.position(), from.outward()),
			new JunctionSpec(to.position(), to.outward()), probe, closed, 16, 1, 1), new SearchLimits(5000, 1000));
	}

	@Test
	void middleCrossingAcrossOceanBoundedCorridorStillFails() {
		CivWorldState state = new CivWorldState();
		RailNode a = new RailNode(state.rail.newId(), new Vec3d(8.5, 64, 8.5), CardinalDir.EAST, 1, 1);
		RailNode b = new RailNode(state.rail.newId(), new Vec3d(208.5, 64, 8.5), CardinalDir.WEST, 2, 2);
		RailNode north = new RailNode(state.rail.newId(), new Vec3d(104.5, 64, -72.5), CardinalDir.SOUTH, 3, 3);
		RailNode south = new RailNode(state.rail.newId(), new Vec3d(104.5, 64, 88.5), CardinalDir.NORTH, 4, 4);
		state.rail.nodes.addAll(List.of(a, b, north, south));
		RailEdge existing = new RailEdge(state.rail.newId(), EdgeKind.MAIN, a.id(), b.id(),
			List.of(CubicBezier3D.line(a.position(), b.position())));
		existing.status = EdgeStatus.ACTIVE;
		state.rail.edges.add(existing);

		TerrainProbe bridged = new TerrainProbe() {
			@Override
			public int groundY(int x, int z) {
				return 64;
			}

			@Override
			public boolean ocean(int x, int z) {
				return x < 48 || x > 160;
			}

			@Override
			public boolean river(int x, int z) {
				return false;
			}
		};
		Set<Long> closed = RailClosedCells.of(state, north.id(), south.id());
		assertInstanceOf(SearchResult.NotFound.class, find(bridged, north, south, closed));
	}
}
