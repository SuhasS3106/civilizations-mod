package io.github.suhass3106.civilizations.sim.rail.build;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.rail.ChunkSpan;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class ChunkIndexTest {
	private static RailSpline line(double x0, double z0, double x1, double z1) {
		return new RailSpline(List.of(CubicBezier3D.line(new Vec3d(x0, 64, z0), new Vec3d(x1, 64, z1))));
	}

	@Test
	void straightEdgeAlongXCoversThreeRowsOfChunks() {
		List<ChunkSpan> spans = ChunkIndex.build(line(0, 8, 100, 8), ChunkIndex.BAND);
		Set<ChunkKey> chunks = spans.stream().map(ChunkSpan::chunk).collect(Collectors.toSet());
		Set<ChunkKey> expected = new HashSet<>();
		for (int x = 0; x <= 6; x++) {
			for (int z = -1; z <= 1; z++) {
				expected.add(new ChunkKey(x, z));
			}
		}
		assertEquals(expected, chunks);
		assertEquals(expected.size(), spans.size());
	}

	@Test
	void entriesCoverTheWholeLength() {
		RailSpline spline = line(3, 5, 90, 70);
		List<ChunkSpan> spans = ChunkIndex.build(spline, ChunkIndex.BAND);
		assertEquals(0, spans.stream().mapToDouble(ChunkSpan::sMin).min().orElseThrow(), 1e-9);
		assertEquals(spline.length(), spans.stream().mapToDouble(ChunkSpan::sMax).max().orElseThrow(), 1e-9);
	}

	@Test
	void listIsSortedBySMin() {
		List<ChunkSpan> spans = ChunkIndex.build(line(3, 5, 90, 70), ChunkIndex.BAND);
		for (int i = 1; i < spans.size(); i++) {
			assertTrue(spans.get(i - 1).sMin() <= spans.get(i).sMin());
		}
	}

	@Test
	void loopBackGivesASecondEntry() {
		RailSpline spline = new RailSpline(List.of(
			CubicBezier3D.line(new Vec3d(8, 64, 8), new Vec3d(8, 64, 100)),
			CubicBezier3D.line(new Vec3d(8, 64, 100), new Vec3d(-60, 64, 100)),
			CubicBezier3D.line(new Vec3d(-60, 64, 100), new Vec3d(-60, 64, 8)),
			CubicBezier3D.line(new Vec3d(-60, 64, 8), new Vec3d(8, 64, 8))));
		List<ChunkSpan> origin = ChunkIndex.build(spline, ChunkIndex.BAND).stream()
			.filter(s -> s.chunk().equals(new ChunkKey(0, 0)))
			.toList();
		assertEquals(2, origin.size());
		assertTrue(origin.get(0).sMax() < origin.get(1).sMin());
	}
}
