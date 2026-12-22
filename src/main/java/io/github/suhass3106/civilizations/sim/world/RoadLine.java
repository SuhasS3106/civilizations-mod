package io.github.suhass3106.civilizations.sim.world;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.world.RoadPlan.Part;
import io.github.suhass3106.civilizations.sim.world.RoadPlan.RoadColumn;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

final class RoadLine {
	private static final int ROUNDS = 3;
	private static final double CORNER = 0.25;
	private static final double SAMPLES_PER_BLOCK = 2;
	private static final double GRADE = 0.5;
	private static final int MAX_FILL = 3;
	private static final int SHORT_GAP = 6;
	private static final int PATH_HALF = 1;
	private static final int BRIDGE_HALF = 2;
	private static final int PILLAR_STEP = 8;
	private static final int TUNNEL_DEPTH = 9;
	private static final int LAMP_STEP = 10;

	private final List<GroundPad> pads;
	private final WorldSampler sampler;
	private final GroundShape ground;
	private final List<Pos> stations;
	private final int[] heights;
	private final boolean[] bridges;
	private final boolean[] tunnels;

	private record Nearest(int station, int squared, int side) {
	}

	private RoadLine(List<Pos> corners, List<GroundPad> pads, WorldSampler sampler) {
		this.pads = pads;
		this.sampler = sampler;
		this.ground = new GroundShape(pads, sampler::naturalY);
		this.stations = stations(smooth(corners));
		this.heights = new int[stations.size()];
		this.bridges = new boolean[stations.size()];
		this.tunnels = new boolean[stations.size()];
	}

	static Optional<RoadPlan> build(SettlementSite from, SettlementSite to, List<Pos> corners, List<GroundPad> pads,
			WorldSampler sampler) {
		RoadLine line = new RoadLine(corners, pads, sampler);
		if (Math.abs(from.surfaceY() - to.surfaceY()) > GRADE * (line.stations.size() - 1)) {
			return Optional.empty();
		}
		line.level(from.surfaceY(), to.surfaceY());
		return Optional.of(new RoadPlan(from.key(), to.key(), line.centre(), line.columns()));
	}

	private static List<double[]> smooth(List<Pos> corners) {
		List<double[]> points = corners.stream().map(corner -> new double[] {corner.x(), corner.z()}).toList();
		for (int round = 0; round < ROUNDS; round++) {
			List<double[]> next = new ArrayList<>();
			next.add(points.getFirst());
			for (int i = 1; i < points.size(); i++) {
				next.add(between(points.get(i - 1), points.get(i), CORNER));
				next.add(between(points.get(i - 1), points.get(i), 1 - CORNER));
			}
			next.add(points.getLast());
			points = next;
		}
		return points;
	}

	private static double[] between(double[] a, double[] b, double share) {
		return new double[] {a[0] + (b[0] - a[0]) * share, a[1] + (b[1] - a[1]) * share};
	}

	private static List<Pos> stations(List<double[]> points) {
		List<Pos> stations = new ArrayList<>();
		for (int i = 1; i < points.size(); i++) {
			double[] a = points.get(i - 1);
			double[] b = points.get(i);
			int samples = (int) Math.ceil(Math.hypot(b[0] - a[0], b[1] - a[1]) * SAMPLES_PER_BLOCK);
			for (int sample = 0; sample <= samples; sample++) {
				double[] at = between(a, b, samples == 0 ? 0 : sample / (double) samples);
				Pos station = new Pos((int) Math.round(at[0]), 0, (int) Math.round(at[1]));
				if (stations.isEmpty() || !stations.getLast().equals(station)) {
					stations.add(station);
				}
			}
		}
		return stations;
	}

	private void level(int fromY, int toY) {
		int count = stations.size();
		double[] groundY = new double[count];
		double[] lower = new double[count];
		for (int i = 0; i < count; i++) {
			groundY[i] = groundY(stations.get(i));
			double dryY = Math.max(groundY[i], sampler.seaLevel());
			lower[i] = i == 0 ? dryY : Math.min(dryY, lower[i - 1] + GRADE);
		}
		for (int i = count - 2; i >= 0; i--) {
			lower[i] = Math.min(lower[i], lower[i + 1] + GRADE);
		}
		straightenTunnels(groundY, lower);
		for (int i = 0; i < count; i++) {
			double fromStart = GRADE * i;
			double fromEnd = GRADE * (count - 1 - i);
			double wanted = Math.max(lower[i], sampler.seaLevel() + 1);
			heights[i] = (int) Math.round(Math.clamp(wanted, Math.max(fromY - fromStart, toY - fromEnd),
				Math.min(fromY + fromStart, toY + fromEnd)));
			bridges[i] = needsBridge(stations.get(i), groundY[i], heights[i]);
			tunnels[i] = onNoPad(stations.get(i).x(), stations.get(i).z()) && groundY[i] >= heights[i] + TUNNEL_DEPTH;
		}
		closeShortGaps();
	}

	private static void straightenTunnels(double[] groundY, double[] roadY) {
		int start = 0;
		while (start < roadY.length) {
			int end = start;
			while (end < roadY.length && groundY[end] >= roadY[end] + TUNNEL_DEPTH) {
				end++;
			}
			double from = roadY[start];
			double to = roadY[Math.max(start, end - 1)];
			for (int i = start + 1; i < end - 1; i++) {
				roadY[i] = from + (to - from) * (i - start) / (end - 1 - start);
			}
			start = end + 1;
		}
	}

	private double groundY(Pos at) {
		return ground.at(at.x(), at.z()).map(GroundShape.Column::surfaceY)
			.orElseGet(() -> (double) sampler.naturalY(at.x(), at.z()));
	}

	private boolean needsBridge(Pos at, double groundY, int roadY) {
		return onNoPad(at.x(), at.z()) && (groundY < roadY - MAX_FILL || groundY < sampler.seaLevel() - 1
			|| sampler.land(at.x(), at.z()) == Land.RIVER);
	}

	private boolean onNoPad(int x, int z) {
		return pads.stream().allMatch(pad -> pad.distance(x, z) > 0);
	}

	private void closeShortGaps() {
		int lastBridge = -1;
		for (int i = 0; i < bridges.length; i++) {
			if (!bridges[i]) {
				continue;
			}
			if (lastBridge >= 0 && i - lastBridge <= SHORT_GAP) {
				for (int gap = lastBridge + 1; gap < i; gap++) {
					bridges[gap] = true;
				}
			}
			lastBridge = i;
		}
	}

	private List<RoadColumn> centre() {
		List<RoadColumn> centre = new ArrayList<>();
		for (int i = 0; i < stations.size(); i++) {
			centre.add(new RoadColumn(stations.get(i).x(), stations.get(i).z(), heights[i], part(i, 0)));
		}
		return centre;
	}

	private List<RoadColumn> columns() {
		Map<Pos, Nearest> nearest = new LinkedHashMap<>();
		for (int i = 0; i < stations.size(); i++) {
			for (int dx = -BRIDGE_HALF; dx <= BRIDGE_HALF; dx++) {
				for (int dz = -BRIDGE_HALF; dz <= BRIDGE_HALF; dz++) {
					nearest.merge(stations.get(i).offset(dx, 0, dz),
						new Nearest(i, dx * dx + dz * dz, Math.max(Math.abs(dx), Math.abs(dz))),
						(old, next) -> next.squared() < old.squared() ? next : old);
				}
			}
		}
		List<RoadColumn> columns = new ArrayList<>();
		nearest.forEach((at, station) -> {
			int half = bridges[station.station()] || tunnels[station.station()] ? BRIDGE_HALF : PATH_HALF;
			if (station.side() <= half && onNoPad(at.x(), at.z())) {
				columns.add(new RoadColumn(at.x(), at.z(), heights[station.station()],
					part(station.station(), station.side())));
			}
		});
		return columns;
	}

	private Part part(int station, int side) {
		if (!bridges[station]) {
			return tunnels[station] ? tunnelPart(station, side) : Part.PATH;
		}
		if (side == BRIDGE_HALF) {
			return Part.RAIL;
		}
		return side == 0 && station % PILLAR_STEP == 0 ? Part.PILLAR : Part.DECK;
	}

	private static Part tunnelPart(int station, int side) {
		if (side == BRIDGE_HALF) {
			return Part.TUNNEL_WALL;
		}
		return side == 0 && station % LAMP_STEP == 0 ? Part.TUNNEL_LAMP : Part.TUNNEL;
	}
}
