package io.github.suhass3106.civilizations.client.rail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import org.junit.jupiter.api.Test;

class RailTrackMeshTest {
	private static final RailSpline LINE = new RailSpline(List.of(
		CubicBezier3D.line(new Vec3d(0, 64, 0), new Vec3d(32, 64, 0))));

	@Test
	void theMeshHasNoTrackOverTheGap() {
		var mesh = RailTrackMesh.buildWindow(LINE, 0, 32, LINE.sampleAt(16), List.of(16.0));
		assertEquals(26, mesh.slices().size());
		assertTrue(mesh.slices().stream().noneMatch(slice -> Math.abs(slice.samplePos().x() - 16) < 3));
	}

	@Test
	void builtWindowSplitsIntoOneBlockSlicesWithExactVerticesAndBounds() {
		Vec3d origin = LINE.sampleAt(16);
		RailTrackMesh.Built built = RailTrackMesh.buildWindow(LINE, 0, 32, origin, List.of());
		List<Quad> rawQuads = RailGeometry.window(LINE, 0, 32);
		assertEquals(32, built.slices().size());
		assertEquals(rawQuads.size() * 4 * RailTrackMesh.FLOATS_PER_VERTEX, built.vertices().length);
		int coveredVertices = built.slices().stream().mapToInt(RailTrackMesh.Slice::vertexCount).sum();
		assertEquals(built.vertices().length / RailTrackMesh.FLOATS_PER_VERTEX, coveredVertices);
		assertTrue(built.slices().get(0).samplePos().x() < 1.0);
		assertTrue(built.slices().get(31).samplePos().x() > 31.0);
		for (int i = 0; i < built.vertices().length; i += RailTrackMesh.FLOATS_PER_VERTEX) {
			double wx = built.vertices()[i] + origin.x();
			double wy = built.vertices()[i + 1] + origin.y();
			double wz = built.vertices()[i + 2] + origin.z();
			assertTrue(wx >= built.min().x() - 1e-4 && wx <= built.max().x() + 1e-4);
			assertTrue(wy >= built.min().y() - 1e-4 && wy <= built.max().y() + 1e-4);
			assertTrue(wz >= built.min().z() - 1e-4 && wz <= built.max().z() + 1e-4);
		}
	}
}
