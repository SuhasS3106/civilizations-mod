package io.github.suhass3106.civilizations.sim.rail;

import java.util.Map;
import java.util.Optional;

public record FlatCrossing(int id, Arm one, Arm other) {
	public record Range(double start, double end) {
		public Range with(double s) {
			return new Range(Math.min(start, s), Math.max(end, s));
		}

		public Range grown(double margin) {
			return new Range(start - margin, end + margin);
		}

		public boolean contains(double s) {
			return start <= s && s <= end;
		}

		private boolean overlaps(Range range) {
			return start <= range.end && range.start <= end;
		}
	}

	public record Arm(int edgeId, Map<Integer, Range> lanes) {
	}

	public FlatCrossing withId(int newId) {
		return new FlatCrossing(newId, one, other);
	}

	public Section section() {
		return new Section(id, RailEdge.FIRST_TRACK, 0);
	}

	public boolean isOn(int edgeId) {
		return one.edgeId == edgeId || other.edgeId == edgeId;
	}

	public Optional<Range> range(int edgeId, int lane) {
		return Optional.ofNullable(one.edgeId == edgeId ? one.lanes.get(lane)
			: other.edgeId == edgeId ? other.lanes.get(lane) : null);
	}

	boolean isAtThePlaceOf(FlatCrossing known) {
		return known.isOn(other.edgeId) && known.range(one.edgeId, RailEdge.FIRST_TRACK)
			.flatMap(before -> range(one.edgeId, RailEdge.FIRST_TRACK).filter(before::overlaps)).isPresent();
	}
}
