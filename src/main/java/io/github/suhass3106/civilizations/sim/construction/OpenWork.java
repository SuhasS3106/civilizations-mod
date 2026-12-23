package io.github.suhass3106.civilizations.sim.construction;

import io.github.suhass3106.civilizations.sim.Pos;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class OpenWork {
	public static final int STAGES = 3;
	private static final Comparator<Pos> COLUMN_ORDER = Comparator.comparingInt(Pos::x).thenComparingInt(Pos::z);

	public record Item(WorkItem work, int stage) {
	}

	private OpenWork() {
	}

	public static List<Item> of(List<WorkItem> backlog) {
		List<Item> open = new ArrayList<>();
		Set<Pos> earlier = new HashSet<>();
		Set<Pos> current = new HashSet<>();
		int stage = 0;
		WorkItem previous = null;
		for (WorkItem work : backlog) {
			if (previous != null && startsStage(previous, work)) {
				stage++;
				if (stage >= STAGES) {
					break;
				}
				earlier.addAll(current);
				current.clear();
			}
			boolean firstOfColumn = current.add(column(work.pos()));
			if ((firstOfColumn || !groundWork(work)) && !waits(work.pos(), earlier)) {
				open.add(new Item(work, stage));
			}
			previous = work;
		}
		return open;
	}

	private static boolean startsStage(WorkItem previous, WorkItem next) {
		if (previous.kind() != next.kind() || COLUMN_ORDER.compare(previous.pos(), next.pos()) > 0) {
			return true;
		}
		return !groundWork(next) && previous.pos().y() != next.pos().y();
	}

	private static boolean groundWork(WorkItem work) {
		return work.kind() == WorkKind.CLEAR || work.kind() == WorkKind.LEVEL;
	}

	private static boolean waits(Pos pos, Set<Pos> earlier) {
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				if (earlier.contains(new Pos(pos.x() + dx, 0, pos.z() + dz))) {
					return true;
				}
			}
		}
		return false;
	}

	private static Pos column(Pos pos) {
		return new Pos(pos.x(), 0, pos.z());
	}
}
