package io.github.suhass3106.civilizations.sim.rail.plan;

import io.github.suhass3106.civilizations.sim.rail.build.RailColumns;
import java.util.stream.DoubleStream;

interface TrackClimb {
	TrackClimb ON_THE_GROUND = new OnTheGround();

	double startsAt(int ground);

	double[] heightsAfter(double height, int ground, double distance);

	int layer(double height);

	boolean needsABridge(double height, int ground);

	double extraCost(double from, double to, int ground, double distance);

	double leastTrack(double height);

	boolean arrives(double height);

	record OnTheGround() implements TrackClimb {
		private static final double FREE_GRADE = 1.0 / 16;
		private static final double MAX_GRADE = 0.10;
		private static final double SLOPE_WEIGHT = 2;
		private static final double EARTHWORK_WEIGHT = 1.5;

		@Override
		public double startsAt(int ground) {
			return ground;
		}

		@Override
		public double[] heightsAfter(double height, int ground, double distance) {
			return new double[] {ground};
		}

		@Override
		public int layer(double height) {
			return 0;
		}

		@Override
		public boolean needsABridge(double height, int ground) {
			return false;
		}

		@Override
		public double extraCost(double from, double to, int ground, double distance) {
			double rise = Math.abs(to - from);
			double grade = rise / distance;
			if (grade > MAX_GRADE) {
				return distance * SLOPE_WEIGHT * MAX_GRADE + (rise - MAX_GRADE * distance) * EARTHWORK_WEIGHT;
			}
			return grade > FREE_GRADE ? distance * SLOPE_WEIGHT * grade : 0;
		}

		@Override
		public double leastTrack(double height) {
			return 0;
		}

		@Override
		public boolean arrives(double height) {
			return true;
		}
	}

	record WithGrade(double start, double end, double grade) implements TrackClimb {
		private static final double LAYER = 4;
		private static final double SPARE_BANK = 1;
		private static final double TUNNEL_WEIGHT = 1;
		private static final double ARRIVAL_SLACK = 2;

		@Override
		public double startsAt(int ground) {
			return start;
		}

		@Override
		public double[] heightsAfter(double height, int ground, double distance) {
			double most = grade * distance;
			return DoubleStream.of(Math.clamp(ground, height - most, height + most), height, height - most, height + most)
				.distinct().toArray();
		}

		@Override
		public int layer(double height) {
			return (int) Math.floor(height / LAYER);
		}

		@Override
		public boolean needsABridge(double height, int ground) {
			return height - ground > RailColumns.HIGHEST_BANK - SPARE_BANK;
		}

		@Override
		public double extraCost(double from, double to, int ground, double distance) {
			return ground - to > RailColumns.TUNNEL_GAP ? TUNNEL_WEIGHT * distance : 0;
		}

		@Override
		public double leastTrack(double height) {
			return Math.max(0, Math.abs(end - height) - ARRIVAL_SLACK) / grade;
		}

		@Override
		public boolean arrives(double height) {
			return Math.abs(end - height) <= ARRIVAL_SLACK;
		}
	}
}
