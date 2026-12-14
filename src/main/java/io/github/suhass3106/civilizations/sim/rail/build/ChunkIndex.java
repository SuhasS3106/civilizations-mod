package io.github.suhass3106.civilizations.sim.rail.build;

import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.rail.ChunkSpan;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ChunkIndex {
	public static final int BAND = 12;
	private static final double STEP = 0.5;

	private ChunkIndex() {
	}

	public static List<ChunkSpan> build(RailSpline spline) {
		double length = spline.length();
		List<ChunkSpan> done = new ArrayList<>();
		Map<ChunkKey, Double> openSince = new LinkedHashMap<>();
		Map<ChunkKey, Double> lastSeen = new LinkedHashMap<>();
		int steps = (int) Math.ceil(length / STEP);
		for (int k = 0; k <= steps; k++) {
			double s = Math.min(length, k * STEP);
			Set<ChunkKey> touched = touched(spline, s);
			Iterator<Map.Entry<ChunkKey, Double>> open = openSince.entrySet().iterator();
			while (open.hasNext()) {
				Map.Entry<ChunkKey, Double> entry = open.next();
				if (!touched.contains(entry.getKey())) {
					done.add(new ChunkSpan(entry.getKey(), entry.getValue(), lastSeen.get(entry.getKey())));
					open.remove();
				}
			}
			for (ChunkKey chunk : touched) {
				openSince.putIfAbsent(chunk, s);
				lastSeen.put(chunk, s);
			}
		}
		openSince.forEach((chunk, sMin) -> done.add(new ChunkSpan(chunk, sMin, lastSeen.get(chunk))));
		done.sort(Comparator.comparingDouble(ChunkSpan::sMin)
			.thenComparingInt(span -> span.chunk().x())
			.thenComparingInt(span -> span.chunk().z()));
		return done;
	}

	public static void reindex(RailEdge edge) {
		edge.chunkIndex.clear();
		edge.chunkIndex.addAll(build(edge.spline()));
		edge.stampedTo.keySet().removeIf(entry -> entry >= edge.chunkIndex.size());
		edge.stampedTo.replaceAll((entry, s) -> Math.min(s, edge.chunkIndex.get(entry).sMax()));
	}

	public static Vec3d right(RailSpline spline, double s) {
		Vec3d tangent = spline.tangentAt(s);
		Vec3d flat = new Vec3d(tangent.x(), 0, tangent.z()).normalize();
		if (flat.length() == 0) {
			return new Vec3d(0, 0, 1);
		}
		return flat.cross(Vec3d.UP);
	}

	private static Set<ChunkKey> touched(RailSpline spline, double s) {
		Vec3d centre = spline.sampleAt(s);
		Vec3d right = right(spline, s);
		Set<ChunkKey> chunks = new HashSet<>();
		for (double o = -BAND; o <= BAND; o += STEP) {
			Vec3d p = centre.add(right.scale(o));
			chunks.add(ChunkKey.ofBlock((int) Math.floor(p.x()), (int) Math.floor(p.z())));
		}
		return chunks;
	}
}
