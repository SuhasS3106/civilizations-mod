package io.github.suhass3106.civilizations.sim.placement;

@FunctionalInterface
public interface PathGround {
	enum Kind {
		LAND,
		WATER,
		BLOCKED
	}

	record Column(Kind kind, int y, int depth) {
		public static final Column BLOCKED = new Column(Kind.BLOCKED, 0, 0);

		public static Column land(int y) {
			return new Column(Kind.LAND, y, 0);
		}

		public static Column water(int y, int depth) {
			return new Column(Kind.WATER, y, depth);
		}
	}

	Column at(int x, int z);
}
