package io.github.suhass3106.civilizations.sim.military;

import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;

public sealed interface OrderTarget {
	record Place(Vec3d position) implements OrderTarget {
	}

	record Area(Vec3d centre, double radius) implements OrderTarget {
	}

	record SquadTarget(int squadId) implements OrderTarget {
	}

	record CraftTarget(int craftId) implements OrderTarget {
	}

	record Settlement(int villageId) implements OrderTarget {
	}

	record Structure(int villageId, int buildingId) implements OrderTarget {
	}

	record Route(List<Vec3d> points) implements OrderTarget {
		public Route {
			points = List.copyOf(points);
		}
	}

	record PlayerTarget(PlayerRef player) implements OrderTarget {
	}
}
