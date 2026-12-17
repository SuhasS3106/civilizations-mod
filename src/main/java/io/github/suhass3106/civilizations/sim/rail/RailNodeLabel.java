package io.github.suhass3106.civilizations.sim.rail;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public final class RailNodeLabel {
	private RailNodeLabel() {
	}

	public static String title(RailNode node) {
		return "#" + node.id() + " village " + node.villageId() + " " + node.outward().name().toLowerCase(Locale.ROOT);
	}

	public static String describe(RailNode node, double x, double z) {
		return "#" + node.id() + " village " + node.villageId() + ", track leaves "
			+ node.outward().name().toLowerCase(Locale.ROOT) + ", " + Math.round(distance(node, x, z)) + " blocks away";
	}

	public static Optional<RailNode> nearest(List<RailNode> nodes, double x, double z) {
		return nodes.stream().min(Comparator.comparingDouble(node -> distance(node, x, z)));
	}

	public static double distance(RailNode node, double x, double z) {
		return Math.hypot(node.position().x() - x, node.position().z() - z);
	}
}
