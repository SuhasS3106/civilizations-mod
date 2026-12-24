package io.github.suhass3106.civilizations.military.body;

public enum Detail {
	FULL(32, 10),
	GROUP(96, 20),
	DISTANT(Double.POSITIVE_INFINITY, 40);

	private final double farthest;
	private final int decisionTicks;

	Detail(double farthest, int decisionTicks) {
		this.farthest = farthest;
		this.decisionTicks = decisionTicks;
	}

	public static Detail at(double distanceToPlayer) {
		for (Detail detail : values()) {
			if (distanceToPlayer < detail.farthest) {
				return detail;
			}
		}
		return DISTANT;
	}

	public double farthest() {
		return farthest;
	}

	public int decisionTicks(boolean inContact) {
		return inContact ? FULL.decisionTicks : decisionTicks;
	}
}
