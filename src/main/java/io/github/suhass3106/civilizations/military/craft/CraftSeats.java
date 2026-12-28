package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.craft.Crew;
import io.github.suhass3106.civilizations.sim.military.craft.SeatPlan;
import io.github.suhass3106.civilizations.sim.military.craft.SeatPlan.Human;
import io.github.suhass3106.civilizations.sim.military.craft.SeatPlan.Npc;
import io.github.suhass3106.civilizations.sim.military.craft.SeatPlan.Occupant;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

public final class CraftSeats {
	private static final int MAX_CLIENT_SEATS = 9;

	private final CraftBody body;
	private final Map<String, UUID> humans = new LinkedHashMap<>();

	CraftSeats(CraftBody body) {
		this.body = body;
	}

	public SeatPlan plan(CivWorldState state) {
		List<String> seats = seatNames(state);
		Map<String, Occupant> taken = new LinkedHashMap<>();
		craft(state).ifPresent(craft -> {
			for (Map.Entry<String, SoldierId> entry : craft.crew.entrySet()) {
				if (seats.contains(entry.getKey())) {
					taken.put(entry.getKey(), new Npc(entry.getValue()));
				}
			}
		});
		pruneHumans();
		for (Map.Entry<String, UUID> entry : humans.entrySet()) {
			if (seats.contains(entry.getKey())) {
				taken.put(entry.getKey(), new Human(entry.getValue()));
			}
		}
		return new SeatPlan(seats, taken);
	}

	public Optional<String> seatOf(Entity entity) {
		if (entity == null) {
			return Optional.empty();
		}
		if (body.level().isClientSide()) {
			for (Map.Entry<String, Integer> entry : parseIds(body.seatIds()).entrySet()) {
				if (entry.getValue() == entity.getId()) {
					return Optional.of(entry.getKey());
				}
			}
			return Optional.empty();
		}
		for (Map.Entry<String, UUID> entry : humans.entrySet()) {
			if (entry.getValue().equals(entity.getUUID())) {
				return Optional.of(entry.getKey());
			}
		}
		return Optional.empty();
	}

	public Entity driver() {
		if (body.level().isClientSide()) {
			Integer id = parseIds(body.seatIds()).get(Crew.DRIVER);
			if (id == null) {
				return null;
			}
			for (Entity passenger : body.getPassengers()) {
				if (passenger.getId() == id) {
					return passenger;
				}
			}
			return null;
		}
		UUID id = humans.get(Crew.DRIVER);
		if (id == null) {
			return null;
		}
		for (Entity passenger : body.getPassengers()) {
			if (passenger.getUUID().equals(id)) {
				return passenger;
			}
		}
		return null;
	}

	public Optional<ServerPlayer> playerIn(String seat) {
		UUID id = humans.get(seat);
		if (id == null) {
			return Optional.empty();
		}
		for (Entity passenger : body.getPassengers()) {
			if (passenger instanceof ServerPlayer player && player.getUUID().equals(id)) {
				return Optional.of(player);
			}
		}
		return Optional.empty();
	}

	public boolean hasHumanIn(String seat) {
		return humans.containsKey(seat);
	}

	public Set<String> humanSeats() {
		pruneHumans();
		return Set.copyOf(humans.keySet());
	}

	public int capacity() {
		if (body.level().isClientSide()) {
			return MAX_CLIENT_SEATS;
		}
		if (!(body.level() instanceof ServerLevel level)) {
			return 1;
		}
		return seatNames(CivServer.get(level.getServer()).state()).size();
	}

	public void apply(SeatPlan.Change change) {
		if (!(body.level() instanceof ServerLevel level)) {
			return;
		}
		apply(CivServer.get(level.getServer()).state(), change);
	}

	public void apply(CivWorldState state, SeatPlan.Change change) {
		if (change.kind() == SeatPlan.Kind.REFUSED || change.kind() == SeatPlan.Kind.ASKS) {
			return;
		}
		applyPlan(state, change.plan());
	}

	public void applyPlan(CivWorldState state, SeatPlan plan) {
		humans.clear();
		for (String seat : plan.seats()) {
			if (plan.occupant(seat) instanceof Human(UUID id)) {
				humans.put(seat, id);
			}
		}
		craft(state).ifPresent(craft -> {
			craft.crew.clear();
			craft.crew.putAll(plan.npcs());
			craft.playerSeats = Set.copyOf(humans.keySet());
		});
		sync();
	}

	public boolean enter(ServerPlayer player) {
		if (!(body.level() instanceof ServerLevel level)) {
			return false;
		}
		CivServer civ = CivServer.get(level.getServer());
		SeatPlan.Change change = plan(civ.state()).enter(player.getUUID());
		if (change.kind() == SeatPlan.Kind.REFUSED || change.kind() == SeatPlan.Kind.ASKS) {
			return false;
		}
		if (!player.startRiding(body, true, true)) {
			return false;
		}
		apply(civ.state(), change);
		civ.markDirty();
		return true;
	}

	void remove(Entity passenger) {
		if (body.level().isClientSide() || passenger == null) {
			return;
		}
		boolean removed = humans.values().removeIf(id -> id.equals(passenger.getUUID()));
		if (removed) {
			sync();
		}
	}

	void sync() {
		if (body.level().isClientSide()) {
			return;
		}
		pruneHumans();
		StringBuilder encoded = new StringBuilder();
		for (Map.Entry<String, UUID> entry : humans.entrySet()) {
			for (Entity passenger : body.getPassengers()) {
				if (passenger.getUUID().equals(entry.getValue())) {
					if (!encoded.isEmpty()) {
						encoded.append(',');
					}
					encoded.append(entry.getKey()).append('=').append(passenger.getId());
					break;
				}
			}
		}
		body.setSeatIds(encoded.toString());
	}

	private void pruneHumans() {
		humans.values().removeIf(id -> body.getPassengers().stream().noneMatch(p -> p.getUUID().equals(id)));
	}

	private List<String> seatNames(CivWorldState state) {
		return craft(state)
			.flatMap(craft -> CivilizationsMod.MILITARY.catalog().unit(craft.typeId))
			.map(CraftSeats::orderedSeats)
			.orElseGet(() -> List.of(Crew.DRIVER));
	}

	private static List<String> orderedSeats(UnitType type) {
		List<String> seats = Crew.seats(type);
		return seats.isEmpty() ? List.of(Crew.DRIVER) : seats;
	}

	private Optional<Craft> craft(CivWorldState state) {
		return body.craftId().flatMap(id -> Crew.craft(state, id));
	}

	static Map<String, Integer> parseIds(String raw) {
		Map<String, Integer> result = new LinkedHashMap<>();
		if (raw == null || raw.isEmpty()) {
			return result;
		}
		for (String entry : raw.split(",")) {
			int sep = entry.indexOf('=');
			if (sep <= 0 || sep >= entry.length() - 1) {
				continue;
			}
			try {
				result.put(entry.substring(0, sep), Integer.parseInt(entry.substring(sep + 1)));
			} catch (NumberFormatException ignored) {
			}
		}
		return result;
	}
}
