package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizens;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.FlagSite;
import io.github.suhass3106.civilizations.sim.Homes;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.JobAssigner;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.NameGenerator;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class Flags {
	public static final int MIN_DISTANCE = 400;
	public static final int SETTLERS = 5;
	public static final int KING_SOURCE_MIN_ADULTS = 10;
	public static final long FIRST_CAPACITY = 512;

	public record PlantOrder(PlayerRef player, Integer flagKingdomId, Pos pos, Integer sourceVillageId,
			int perSlot, long seed, VillageKind kind, int buildRadius) {
		public PlantOrder(PlayerRef player, Integer flagKingdomId, Pos pos, Integer sourceVillageId, int perSlot,
				long seed) {
			this(player, flagKingdomId, pos, sourceVillageId, perSlot, seed, VillageKind.SETTLEMENT,
				SimConfig.defaults().initialBuildRadius());
		}

		private boolean paysForItself() {
			return kind.has(VillageKind.Trait.PAYS_FOR_ITSELF);
		}
	}

	private Flags() {
	}

	public static Optional<FlagRefusal> refusal(CivWorldState state, PlantOrder order) {
		if (order.flagKingdomId() != null && Kingdoms.byId(state, order.flagKingdomId())
				.filter(bound -> order.player() == null || bound.rulers.contains(order.player())).isEmpty()) {
			return Optional.of(FlagRefusal.NOT_THE_RULER);
		}
		Optional<FlagRefusal> badPlace = order.paysForItself() ? settlementRefusal(state, order)
			: dependentRefusal(state, order);
		return badPlace.or(() -> planter(state, order).filter(kingdom -> source(state, kingdom, order).isEmpty())
			.map(kingdom -> FlagRefusal.NOT_ENOUGH_SETTLERS));
	}

	private static Optional<FlagRefusal> settlementRefusal(CivWorldState state, PlantOrder order) {
		return tooClose(places(state), order.pos()) ? Optional.of(FlagRefusal.TOO_CLOSE) : Optional.empty();
	}

	private static Optional<FlagRefusal> dependentRefusal(CivWorldState state, PlantOrder order) {
		if (planter(state, order).isEmpty()) {
			return Optional.of(FlagRefusal.NO_KINGDOM);
		}
		return state.villages.stream()
			.anyMatch(village -> village.centre.horizontalDistance(order.pos()) <= village.buildRadius)
			? Optional.of(FlagRefusal.IN_A_BUILDING_AREA) : Optional.empty();
	}

	public static Optional<Kingdom> planter(CivWorldState state, PlantOrder order) {
		return order.flagKingdomId() == null
			? Kingdoms.ruledBy(state, order.player()) : Kingdoms.byId(state, order.flagKingdomId());
	}

	public static FlagResult plant(CivWorldState state, PlantOrder order) {
		Optional<FlagRefusal> refusal = refusal(state, order);
		if (refusal.isPresent()) {
			return new FlagResult.Refused(refusal.get());
		}
		Optional<Kingdom> ruled = planter(state, order);
		Optional<Village> source = ruled.flatMap(kingdom -> source(state, kingdom, order));
		Kingdom kingdom = ruled.orElseGet(() -> {
			Kingdom created = Kingdoms.create(state, "Kingdom " + (state.kingdoms.size() + 1),
				freeColour(state));
			created.banner = Banner.fromSeed(order.seed(), created.colour);
			created.rulers.add(order.player());
			return created;
		});
		Village village = new Village(Kingdoms.nextVillageId(state), name(order), order.pos(), order.seed());
		village.kind = order.kind();
		village.buildRadius = order.buildRadius();
		village.autoGrowth = order.kind().has(VillageKind.Trait.GROWS_ALONE);
		village.stockpile.setCapacity(FIRST_CAPACITY);
		if (source.isPresent()) {
			sendAdults(source.get(), village, SETTLERS);
		} else {
			newSettlers(village, order.seed()).forEach(village.citizens::add);
		}
		state.villages.add(village);
		if (order.paysForItself()) {
			village.jobTargets.put(Job.BUILDER, SETTLERS / 2);
			fund(village, order.perSlot());
			if (order.player() == null) {
				starterBuildings(village);
			}
		} else {
			village.jobTargets.put(Job.BUILDER, SETTLERS);
			village.parentId = source.orElseThrow().id;
		}
		Kingdoms.addVillage(state, kingdom, village);
		state.flags.add(new FlagSite(state.flags.size() + 1, order.pos().x(), order.pos().z(), village.id,
			Optional.ofNullable(order.player()), false));
		return new FlagResult.Planted(village.id);
	}

	private static String name(PlantOrder order) {
		String name = KingdomNames.settlement(order.seed());
		return order.kind().has(VillageKind.Trait.HAS_CIVILIANS) ? name : "Fort " + name;
	}

	private static int freeColour(CivWorldState state) {
		List<Integer> palette = KingdomNames.palette();
		return palette.stream()
			.filter(colour -> state.kingdoms.stream().noneMatch(k -> k.colour == colour))
			.findFirst()
			.orElse(palette.get(state.kingdoms.size() % palette.size()));
	}

	public static List<Pos> places(CivWorldState state) {
		List<Pos> places = new ArrayList<>();
		state.villages.forEach(v -> places.add(v.centre));
		state.flags.forEach(f -> places.add(new Pos(f.x(), 0, f.z())));
		return places;
	}

	static boolean tooClose(List<Pos> places, Pos pos) {
		long limit = (long) MIN_DISTANCE * MIN_DISTANCE;
		return places.stream().anyMatch(p -> {
			long dx = p.x() - pos.x();
			long dz = p.z() - pos.z();
			return dx * dx + dz * dz < limit;
		});
	}

	private static Optional<Village> source(CivWorldState state, Kingdom kingdom, PlantOrder order) {
		return kingdom.villageIds.stream()
			.filter(id -> order.sourceVillageId() == null || id.equals(order.sourceVillageId()))
			.map(id -> Villages.byId(state, id))
			.flatMap(Optional::stream)
			.filter(v -> v.kind.has(VillageKind.Trait.HAS_CIVILIANS))
			.filter(v -> v.citizens.stream().filter(Citizen::civilianAdult).count() >= KING_SOURCE_MIN_ADULTS)
			.min(Comparator.comparingDouble(v -> v.centre.horizontalDistance(order.pos())));
	}

	private static void sendAdults(Village source, Village target, int count) {
		source.citizens.stream().filter(Citizen::civilianAdult).limit(count).toList()
			.forEach(citizen -> Citizens.move(citizen, source, target).job = Job.IDLE);
	}

	private static List<Citizen> newSettlers(Village village, long seed) {
		NameGenerator names = new NameGenerator(seed);
		List<Citizen> settlers = new ArrayList<>();
		for (int i = 0; i < SETTLERS; i++) {
			int id = village.newId();
			settlers.add(new Citizen(id, names.forCitizen(id), false, false));
		}
		return settlers;
	}

	private static void starterBuildings(Village village) {
		Effects houseEffects = new Effects(3, 0, 0, 0, false, 0);
		Effects fieldEffects = new Effects(0, 2, 12, 0, false, 0);
		Pos firstHouse = new Pos(village.centre.x() + 4, village.centre.y(), village.centre.z());
		Pos secondHouse = new Pos(village.centre.x() - 4, village.centre.y(), village.centre.z());
		Pos field = new Pos(village.centre.x(), village.centre.y(), village.centre.z() + 4);
		addBuilding(village, Building.HOUSE, firstHouse, houseEffects);
		addBuilding(village, Building.HOUSE, secondHouse, houseEffects);
		addBuilding(village, Building.WHEAT_FIELD, field, fieldEffects);
		village.jobTargets.put(Job.FARMER, 2);
		Homes.assign(village);
		JobAssigner.assign(village);
	}

	private static void addBuilding(Village village, String definition, Pos origin, Effects effects) {
		int id = village.newId();
		village.buildings.add(new Building(id, definition, 1, origin, 0, Set.of(origin),
			effects.beds(), effects.jobSlots()));
		village.buildingEffects.put(id, effects);
	}

	private static void fund(Village village, int perSlot) {
		village.treasury.deposit(perSlot * 10L);
		village.food += perSlot * 15L;
		village.stockpile.add(Goods.METAL, perSlot * 2L);
		village.stockpile.add(Goods.WOOD, perSlot * 3L);
	}
}
