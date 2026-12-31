package io.github.suhass3106.civilizations.sim.rail.build;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.sim.rail.BridgeSpan;
import io.github.suhass3106.civilizations.sim.rail.BridgeStyle;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.rail.ChunkSpan;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import org.junit.jupiter.api.Test;

class SameBlocksTest {
	private static int blocks(List<CubicBezier3D> segments, List<BridgeSpan> bridges) {
		RailEdge edge = new RailEdge(1, EdgeKind.MAIN, 1, 2, segments);
		edge.bridges = bridges;
		ChunkIndex.reindex(edge);
		FakeRailTerrain hills = new FakeRailTerrain((x, z) -> 64 + (int) Math.round(12 * Math.sin(x / 23.0) + z % 3));
		int hash = 0;
		for (ChunkSpan span : edge.chunkIndex) {
			ChunkKey chunk = span.chunk();
			for (WorkItem item : RailVoxelizer.stamp(edge, chunk, span.sMin() - 1, span.sMax(), hills,
					RailSettings.defaults()).items()) {
				hash = 31 * hash + (item.kind().name() + item.pos() + item.targetBlock()).hashCode();
			}
			for (WorkItem item : RailVoxelizer.bedOnly(edge, chunk, span.sMin() - 1, span.sMax(), hills)) {
				hash = 31 * hash + (item.kind().name() + item.pos() + item.targetBlock()).hashCode();
			}
		}
		return hash;
	}

	@Test
	void eachBlockOfALineWithOneTrackStaysTheSame() {
		List<CubicBezier3D> curved = List.of(
			CubicBezier3D.line(new Vec3d(-80, 64, 8.5), new Vec3d(40, 64, 8.5)),
			new CubicBezier3D(new Vec3d(40, 64, 8.5), new Vec3d(70, 64, 8.5), new Vec3d(80, 65, 20), new Vec3d(80, 66, 60)));
		assertEquals("1437826972 -1371058703", blocks(curved, List.of()) + " " + blocks(curved,
			List.of(new BridgeSpan(20, 100, CardinalDir.EAST, 8, BridgeStyle.CANTILEVER))));
	}
}
