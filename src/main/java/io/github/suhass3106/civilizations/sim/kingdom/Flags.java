package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.FlagSite;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class Flags {
	public static final int MIN_DISTANCE = 400;
	public static final int SETTLERS = 5;
	public static final int KING_SOURCE_MIN_ADULTS = 10;
	public static final long FIRST_CAPACITY = 512;
	private static final int PREVIEW_RADIUS_CHUNKS = 2;

	public record PlantOrder(PlayerRef player, Integer flagKingdomId, Pos pos, Integer sourceVillageId,
			int perSlot, long seed) {
	}

	private Flags() {
	}

	public static FlagPreview preview(Pos pos) {
		Set<Long> chunks = new HashSet<>();
		int cx = Math.floorDiv(pos.x(), 16);
		int cz = Math.floorDiv(pos.z(), 16);
		for (int dx = -PREVIEW_RADIUS_CHUNKS; dx <= PREVIEW_RADIUS_CHUNKS; dx++) {
			for (int dz = -PREVIEW_RADIUS_CHUNKS; dz <= PREVIEW_RADIUS_CHUNKS; dz++) {
				chunks.add(((long) (cx + dx) << 32) | ((cz + dz) & 0xffffffffL));
			}
		}
		return new FlagPreview(chunks, Map.of());
	}

	public static FlagResult plant(CivWorldState state, PlantOrder order) {
		Optional<Kingdom> bound = order.flagKingdomId() == null
			? Optional.empty()
			: Kingdoms.byId(state, order.flagKingdomId());
		if (order.flagKingdomId() != null && (bound.isEmpty()
				|| order.player() != null && !bound.get().rulers.contains(order.player()))) {
			return new FlagResult.Refused("Only the ruler of this kingdom can plant its flag.");
		}
		if (tooClose(state, order.pos())) {
			return new FlagResult.Refused("A flag must stand 400 blocks from every settlement and flag.");
		}
		Optional<Kingdom> ruled = bound.isPresent() ? bound : Kingdoms.ruledBy(state, order.player());
		Optional<Village> source = Optional.empty();
		if (ruled.isPresent()) {
			source = source(state, ruled.get(), order.sourceVillageId());
			if (source.isEmpty()) {
				return new FlagResult.Refused("No settlement of yours has 10 adults to send.");
			}
		}
		Kingdom kingdom = ruled.orElseGet(() -> {
			Kingdom created = Kingdoms.create(state, "Kingdom " + (state.kingdoms.size() + 1), 0);
			created.rulers.add(order.player());
			return created;
		});
		Village village = new Village(Kingdoms.nextVillageId(state), "Flag " + order.seed(), order.pos(), order.seed());
		List<Citizen> settlers = source.isPresent()
			? takeAdults(source.get(), village, SETTLERS)
			: newSettlers(village, order.seed());
		state.villages.add(village);
		settlers.forEach(village.citizens::add);
		fund(village, order.perSlot());
		Kingdoms.addVillage(state, kingdom, village);
		state.flags.add(new FlagSite(state.flags.size() + 1, order.pos().x(), order.pos().z(), village.id));
		return new FlagResult.Planted(village.id, preview(order.pos()));
	}

	private static boolean tooClose(CivWorldState state, Pos pos) {
		List<Pos> places = new ArrayList<>();
		state.villages.forEach(v -> places.add(v.centre));
		state.flags.forEach(f -> places.add(new Pos(f.x(), pos.y(), f.z())));
		long limit = (long) MIN_DISTANCE * MIN_DISTANCE;
		return places.stream().anyMatch(p -> {
			long dx = p.x() - pos.x();
			long dz = p.z() - pos.z();
			return dx * dx + dz * dz < limit;
		});
	}

	private static Optional<Village> source(CivWorldState state, Kingdom kingdom, Integer sourceId) {
		return kingdom.villageIds.stream()
			.filter(id -> sourceId == null || id == sourceId)
			.map(id -> Villages.byId(state, id))
			.flatMap(Optional::stream)
			.filter(v -> v.citizens.stream().filter(Citizen::livingAdult).count() >= KING_SOURCE_MIN_ADULTS)
			.findFirst();
	}

	private static List<Citizen> takeAdults(Village source, Village target, int count) {
		List<Citizen> taken = new ArrayList<>();
		for (Citizen c : new ArrayList<>(source.citizens)) {
			if (taken.size() == count) {
				break;
			}
			if (c.livingAdult()) {
				source.citizens.remove(c);
				Citizen moved = c.copyWithId(target.newId());
				moved.homeBuildingId = null;
				moved.workplaceId = null;
				moved.workplaceOverride = null;
				moved.railEdgeId = null;
				moved.job = Job.IDLE;
				moved.jobOverride = null;
				taken.add(moved);
			}
		}
		return taken;
	}

	private static List<Citizen> newSettlers(Village village, long seed) {
		List<Citizen> settlers = new ArrayList<>();
		for (int i = 0; i < SETTLERS; i++) {
			settlers.add(new Citizen(village.newId(), "Settler " + (seed + i), false, false));
		}
		return settlers;
	}

	private static void fund(Village village, int perSlot) {
		village.treasury.deposit(perSlot * 10L);
		village.food += perSlot * 15L;
		village.stockpile.setCapacity(FIRST_CAPACITY);
		village.stockpile.add(Goods.METAL, perSlot * 2L);
		village.stockpile.add(Goods.WOOD, perSlot * 3L);
	}
}
