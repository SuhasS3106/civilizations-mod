package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.military.SoldierId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public record SeatPlan(List<String> seats, Map<String, Occupant> taken) {
	public sealed interface Occupant permits Nobody, Npc, Human {
	}

	public record Nobody() implements Occupant {
	}

	public record Npc(SoldierId id) implements Occupant {
	}

	public record Human(UUID id) implements Occupant {
	}

	public enum Kind {
		MOVED,
		SWAPPED,
		ASKS,
		REFUSED
	}

	public record Change(Kind kind, SeatPlan plan, Optional<SoldierId> getsOut) {
	}

	private static final Nobody NOBODY = new Nobody();

	public SeatPlan {
		seats = List.copyOf(seats);
		taken = Map.copyOf(taken);
	}

	public Occupant occupant(String seat) {
		return taken.getOrDefault(seat, NOBODY);
	}

	public Optional<String> seatOf(UUID player) {
		for (String seat : seats) {
			if (occupant(seat) instanceof Human(UUID id) && id.equals(player)) {
				return Optional.of(seat);
			}
		}
		return Optional.empty();
	}

	public Optional<UUID> humanIn(String seat) {
		return occupant(seat) instanceof Human(UUID id) ? Optional.of(id) : Optional.empty();
	}

	public Map<String, SoldierId> npcs() {
		Map<String, SoldierId> result = new LinkedHashMap<>();
		for (String seat : seats) {
			if (occupant(seat) instanceof Npc(SoldierId id)) {
				result.put(seat, id);
			}
		}
		return result;
	}

	public Change enter(UUID player) {
		if (seats.isEmpty() || seatOf(player).isPresent()) {
			return refused();
		}
		for (String seat : seats) {
			if (occupant(seat) instanceof Nobody) {
				return move(player, seat);
			}
		}
		for (String seat : seats) {
			if (occupant(seat) instanceof Npc) {
				return move(player, seat);
			}
		}
		return refused();
	}

	public Change move(UUID player, String seat) {
		if (!seats.contains(seat)) {
			return refused();
		}
		Optional<String> from = seatOf(player);
		if (from.isPresent() && from.get().equals(seat)) {
			return refused();
		}
		return switch (occupant(seat)) {
			case Nobody ignored -> {
				Map<String, Occupant> next = new LinkedHashMap<>(taken);
				from.ifPresent(next::remove);
				next.put(seat, new Human(player));
				yield new Change(Kind.MOVED, new SeatPlan(seats, next), Optional.empty());
			}
			case Npc(SoldierId soldier) -> {
				Map<String, Occupant> next = new LinkedHashMap<>(taken);
				from.ifPresent(next::remove);
				next.put(seat, new Human(player));
				Optional<SoldierId> getsOut;
				if (from.isPresent()) {
					next.put(from.get(), new Npc(soldier));
					getsOut = Optional.empty();
				} else {
					Optional<String> free = firstFree(next);
					if (free.isPresent()) {
						next.put(free.get(), new Npc(soldier));
						getsOut = Optional.empty();
					} else {
						getsOut = Optional.of(soldier);
					}
				}
				yield new Change(Kind.SWAPPED, new SeatPlan(seats, next), getsOut);
			}
			case Human ignored -> new Change(Kind.ASKS, this, Optional.empty());
		};
	}

	public SeatPlan swap(UUID requester, String targetSeat) {
		if (!seats.contains(targetSeat) || !(occupant(targetSeat) instanceof Human(UUID target))) {
			return this;
		}
		Optional<String> from = seatOf(requester);
		Map<String, Occupant> next = new LinkedHashMap<>(taken);
		from.ifPresent(next::remove);
		next.put(targetSeat, new Human(requester));
		if (from.isPresent()) {
			next.put(from.get(), new Human(target));
		} else {
			Optional<String> free = firstFree(next).or(() -> firstWithASoldier(next));
			if (free.isEmpty()) {
				return this;
			}
			next.put(free.get(), new Human(target));
		}
		return new SeatPlan(seats, next);
	}

	public SeatPlan leave(UUID player) {
		Optional<String> from = seatOf(player);
		if (from.isEmpty()) {
			return this;
		}
		Map<String, Occupant> next = new LinkedHashMap<>(taken);
		next.remove(from.get());
		return new SeatPlan(seats, next);
	}

	public Optional<String> next(UUID player) {
		if (seats.size() <= 1) {
			return Optional.empty();
		}
		int start = seatOf(player).map(seats::indexOf).orElse(-1);
		for (int offset = 1; offset <= seats.size(); offset++) {
			int index = (start + offset) % seats.size();
			if (index == start) {
				continue;
			}
			String candidate = seats.get(index);
			if (!(occupant(candidate) instanceof Human)) {
				return Optional.of(candidate);
			}
		}
		return Optional.empty();
	}

	private Optional<String> firstFree(Map<String, Occupant> map) {
		for (String seat : seats) {
			if (map.getOrDefault(seat, NOBODY) instanceof Nobody) {
				return Optional.of(seat);
			}
		}
		return Optional.empty();
	}

	private Optional<String> firstWithASoldier(Map<String, Occupant> map) {
		return seats.stream().filter(seat -> map.get(seat) instanceof Npc).findFirst();
	}

	private Change refused() {
		return new Change(Kind.REFUSED, this, Optional.empty());
	}
}
