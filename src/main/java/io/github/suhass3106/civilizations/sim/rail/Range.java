package io.github.suhass3106.civilizations.sim.rail;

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

	public boolean overlaps(Range range) {
		return start <= range.end && range.start <= end;
	}
}
