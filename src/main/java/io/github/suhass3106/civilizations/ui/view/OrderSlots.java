package io.github.suhass3106.civilizations.ui.view;

import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class OrderSlots {
	public static final int TOTAL_SLOTS = 9;
	public static final int COMMON_SLOTS = 5;
	public static final int MAX_GROUPS = 6;
	public static final List<String> BASE_SLOTS = List.of(
		Order.MOVE,
		Order.HOLD,
		Order.ATTACK,
		Order.RETREAT,
		"follow"
	);

	private OrderSlots() {
	}

	public static List<String> slotsFor(List<String> extraOrders) {
		List<String> slots = new ArrayList<>(TOTAL_SLOTS);
		slots.addAll(BASE_SLOTS);
		for (String extra : extraOrders) {
			if (slots.size() >= TOTAL_SLOTS) {
				break;
			}
			if (!slots.contains(extra)) {
				slots.add(extra);
			}
		}
		while (slots.size() < TOTAL_SLOTS) {
			slots.add("");
		}
		return List.copyOf(slots);
	}

	public static List<String> activeSlots(List<List<String>> selectedSquadSlots, List<String> unitIds) {
		if (selectedSquadSlots.isEmpty()) {
			return slotsFor(List.of());
		}
		boolean mixed = unitIds.stream().distinct().count() > 1;
		if (mixed) {
			return slotsFor(List.of());
		}
		return selectedSquadSlots.getFirst();
	}

	public static boolean isFieldOrderAvailable(int slotIndex, double distance, double commandRange) {
		if (slotIndex >= 2 && slotIndex <= 4 && commandRange > 0 && distance > commandRange) {
			return false;
		}
		return true;
	}

	public static final class Selection {
		private final List<Integer> squadIds = new ArrayList<>();
		private final Map<Integer, List<Integer>> groups = new LinkedHashMap<>();
		private int activeIndex;
		private Optional<Integer> targetSquadId = Optional.empty();
		private Optional<Vec3d> lastTargetPlace = Optional.empty();

		public List<Integer> squadIds() {
			return List.copyOf(squadIds);
		}

		public void select(List<Integer> ids) {
			squadIds.clear();
			squadIds.addAll(ids);
			activeIndex = 0;
		}

		public void prune(Set<Integer> aliveSquadIds) {
			squadIds.removeIf(id -> !aliveSquadIds.contains(id));
			groups.values().forEach(list -> list.removeIf(id -> !aliveSquadIds.contains(id)));
		}

		public boolean assignGroup(int groupIndex, List<Integer> ids) {
			if (groupIndex < 0 || groupIndex >= MAX_GROUPS) {
				return false;
			}
			groups.put(groupIndex, new ArrayList<>(ids));
			return true;
		}

		public int groupCount() {
			return groups.size();
		}

		public Optional<Integer> wheel(List<Integer> available, int delta) {
			if (available.isEmpty()) {
				return Optional.empty();
			}
			activeIndex = Math.floorMod(activeIndex + delta, available.size());
			int chosen = available.get(activeIndex);
			squadIds.clear();
			squadIds.add(chosen);
			return Optional.of(chosen);
		}

		public void setTarget(int squadId, Vec3d place) {
			targetSquadId = Optional.of(squadId);
			lastTargetPlace = Optional.of(place);
		}

		public Optional<Vec3d> resolveTarget(Map<Integer, Vec3d> visibleTargets) {
			if (targetSquadId.isPresent()) {
				Vec3d live = visibleTargets.get(targetSquadId.get());
				if (live != null) {
					lastTargetPlace = Optional.of(live);
					return Optional.of(live);
				}
				targetSquadId = Optional.empty();
			}
			return lastTargetPlace;
		}
	}

	public static final class RaisedMapState {
		private boolean open;
		private final Selection selection;

		public RaisedMapState(Selection selection) {
			this.selection = selection;
		}

		public boolean isOpen() {
			return open;
		}

		public void toggle() {
			open = !open;
		}

		public void onDamage() {
			open = false;
		}

		public void onOpenScreen() {
			open = false;
		}

		public Selection selection() {
			return selection;
		}
	}
}
