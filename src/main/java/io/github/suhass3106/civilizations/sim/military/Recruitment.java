package io.github.suhass3106.civilizations.sim.military;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Citizens;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.kingdom.Complexes;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.war.Peace;
import io.github.suhass3106.civilizations.sim.military.air.AirDrop;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.research.Research;
import io.github.suhass3106.civilizations.sim.research.Topic;
import io.github.suhass3106.civilizations.sim.research.TopicTree;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public final class Recruitment {
	public static final int TRAINING_DAYS = 2;
	public static final double LARGEST_PART = 0.24;
	public static final String NO_KINGDOM = "no_kingdom";
	public static final String UNKNOWN_UNIT = "unknown_unit";
	public static final String LOCKED = "locked";
	public static final String LIMITED = "limited";
	public static final String NO_CAMP = "no_camp";
	public static final String CAMP_FULL = "camp_full";
	public static final String TOO_MANY = "too_many";
	public static final String NO_PEOPLE = "no_people";
	public static final String NO_GOODS = "no_goods";
	private static final String LEATHER = "minecraft:leather";
	private static final String LEATHER_PREFIX = "leather_";
	private static final List<String> ARMOUR_SLOTS = List.of("head", "chest", "legs", "feet");

	public sealed interface Result {
	}

	public record Accepted(Training training) implements Result {
	}

	public record Refused(String reasonKey) implements Result {
	}

	private Recruitment() {
	}

	public static Result order(CivWorldState state, MilitaryCatalog catalog, TopicTree topics, int villageId,
			String unitId, int count) {
		Optional<Village> village = Villages.byId(state, villageId);
		Optional<Kingdom> kingdom = Kingdoms.of(state, villageId);
		Optional<UnitType> unit = catalog.unit(unitId);
		if (village.isEmpty() || kingdom.isEmpty()) {
			return new Refused(NO_KINGDOM);
		}
		if (unit.isEmpty() || count < 1) {
			return new Refused(UNKNOWN_UNIT);
		}
		Village home = Complexes.home(state, village.get());
		List<Citizen> able = able(home);
		int trainedHere = trainedIn(state, catalog, village.get(), unit.get().cost().madeIn());
		Optional<String> refusal = refusal(state, topics, kingdom.get(), village.get(), unit.get(), count, able.size(),
			trainedHere);
		if (refusal.isPresent()) {
			return new Refused(refusal.get());
		}
		equipment(unit.get()).forEach((good, amount) ->
			village.get().stockpile.remove(good, (long) amount * count));
		List<Citizen> recruits = able.subList(0, count).stream()
			.map(citizen -> home == village.get() ? citizen : Citizens.move(citizen, home, village.get())).toList();
		recruits.forEach(Recruitment::leaveTheJob);
		int days = Math.max(1, (int) Math.round(TRAINING_DAYS / MilitaryDistrict.trainingBonus(village.get())));
		Training training = new Training(state.military.newId(), villageId, unitId,
			recruits.stream().map(c -> c.id).toList(), days);
		state.military.training.add(training);
		return new Accepted(training);
	}

	private static Optional<String> refusal(CivWorldState state, TopicTree topics, Kingdom kingdom, Village village,
			UnitType unit, int count, int able, int trainedHere) {
		int places = places(village, unit.cost().madeIn());
		if (isLocked(state, topics, kingdom.id, unit.id())) {
			return Optional.of(LOCKED);
		}
		if (Peace.isLimited(state, kingdom.id)) {
			return Optional.of(LIMITED);
		}
		if (places == 0) {
			return Optional.of(NO_CAMP);
		}
		if (trainedHere + count > places) {
			return Optional.of(CAMP_FULL);
		}
		if (soldiers(state, kingdom) + count > largestArmy(state, kingdom)) {
			return Optional.of(TOO_MANY);
		}
		if (able < count) {
			return Optional.of(NO_PEOPLE);
		}
		return Complexes.gather(state, village, equipment(unit), count) ? Optional.empty() : Optional.of(NO_GOODS);
	}

	public static Map<String, Integer> equipment(UnitType unit) {
		if (unit.isCraft()) {
			return Map.of();
		}
		Map<String, Integer> goods = new HashMap<>(unit.cost().goods());
		goods.remove(LEATHER);
		int leatherParts = leatherArmourParts(unit);
		if (leatherParts > 0) {
			goods.merge(Goods.FABRIC, leatherParts, Integer::sum);
		}
		return Map.copyOf(goods);
	}

	private static int leatherArmourParts(UnitType unit) {
		int parts = 0;
		for (String slot : ARMOUR_SLOTS) {
			String item = unit.equipment().get(slot);
			if (item != null && item.contains(LEATHER_PREFIX)) {
				parts++;
			}
		}
		return parts;
	}

	public static boolean isLocked(CivWorldState state, TopicTree topics, int kingdomId, String thing) {
		List<Topic> unlocking = topics.all().stream().filter(topic -> topic.unlocks().contains(thing)).toList();
		Set<String> finished = Research.finished(state, kingdomId);
		return !unlocking.isEmpty() && unlocking.stream().noneMatch(topic -> finished.contains(topic.id()));
	}

	public static int places(Village village, String buildingId) {
		return village.buildings.stream()
			.filter(building -> building.definitionId().equals(buildingId))
			.map(Building::id)
			.map(village.buildingEffects::get)
			.filter(Objects::nonNull)
			.mapToInt(Effects::soldiers)
			.sum();
	}

	public static int largestArmy(CivWorldState state, Kingdom kingdom) {
		long people = kingdom.villageIds.stream()
			.flatMap(id -> Villages.byId(state, id).stream())
			.flatMap(village -> village.citizens.stream())
			.filter(citizen -> !citizen.dead)
			.count();
		return (int) Math.floor(people * LARGEST_PART);
	}

	public static int soldiers(CivWorldState state, Kingdom kingdom) {
		return kingdom.villageIds.stream().mapToInt(id -> soldiersOf(state, id)).sum();
	}

	private static int trainedIn(CivWorldState state, MilitaryCatalog catalog, Village village, String buildingId) {
		Map<Integer, String> units = new HashMap<>();
		state.military.armies.stream().flatMap(army -> army.squads.stream()).flatMap(squad -> squad.members.stream())
			.filter(soldier -> soldier.id.villageId() == village.id)
			.forEach(soldier -> units.put(soldier.id.citizenId(), soldier.unitId));
		state.military.training.stream().filter(training -> training.villageId() == village.id)
			.forEach(training -> training.citizens().forEach(id -> units.put(id, training.unitId())));
		return (int) village.citizens.stream()
			.filter(Citizen::soldier)
			.filter(citizen -> Optional.ofNullable(units.get(citizen.id)).flatMap(catalog::unit)
				.filter(unit -> !unit.cost().madeIn().equals(buildingId)).isEmpty())
			.count();
	}

	private static int soldiersOf(CivWorldState state, int villageId) {
		return Villages.byId(state, villageId)
			.map(village -> (int) village.citizens.stream().filter(Citizen::soldier).count())
			.orElse(0);
	}

	private static List<Citizen> able(Village village) {
		return village.citizens.stream()
			.filter(c -> c.civilianAdult() && !c.nitwit && c.job != Job.GUARD)
			.sorted(Comparator.comparing((Citizen c) -> c.job != Job.IDLE).thenComparing(c -> c.profession != null)
				.thenComparingInt(c -> c.id))
			.toList();
	}

	private static void leaveTheJob(Citizen citizen) {
		citizen.job = Job.SOLDIER;
		citizen.striking = false;
		citizen.workplaceId = null;
		citizen.railEdgeId = null;
	}

	public static void daily(CivWorldState state, MilitaryCatalog catalog) {
		for (Training training : List.copyOf(state.military.training)) {
			state.military.training.remove(training);
			Optional<Village> village = Villages.byId(state, training.villageId());
			Optional<UnitType> unit = catalog.unit(training.unitId());
			if (village.isEmpty()) {
				continue;
			}
			List<Integer> here = village.get().citizens.stream()
				.filter(c -> c.soldier() && training.citizens().contains(c.id)).map(c -> c.id).toList();
			if (unit.isEmpty() || places(village.get(), unit.get().cost().madeIn()) == 0) {
				stop(village.get(), unit, here.size());
			} else if (training.daysLeft() > 1) {
				state.military.training.add(training.with(here, training.daysLeft() - 1));
			} else {
				join(state, catalog, village.get(), unit.get(), here);
			}
		}
		Armies.removeDeadLinks(state);
	}

	private static void stop(Village village, Optional<UnitType> unit, int recruits) {
		Map<String, Integer> goods = unit.map(Recruitment::equipment).orElse(Map.of());
		goods.forEach((good, amount) -> village.stockpile.giveBack(good, (long) amount * recruits));
	}

	private static void join(CivWorldState state, MilitaryCatalog catalog, Village village, UnitType unit,
			List<Integer> recruits) {
		Optional<Kingdom> kingdom = Kingdoms.of(state, village.id);
		if (kingdom.isEmpty() || recruits.isEmpty()) {
			return;
		}
		Vec3d place = musterPlace(village, unit.cost().madeIn());
		Army army = homeArmy(state, catalog, village, kingdom.get(), unit);
		List<Integer> left = new ArrayList<>(recruits);
		while (!left.isEmpty()) {
			Squad squad = squadWithRoom(state, army, unit, place);
			SoldierId id = new SoldierId(village.id, left.removeFirst());
			village.citizens.stream().filter(c -> c.id == id.citizenId()).findFirst().ifPresent(c -> c.job = Job.IDLE);
			Armies.enlist(state, squad.id, id, unit.id()).ifPresent(soldier -> {
				soldier.position = place;
				soldier.ammunition = (int) unit.supply().ammunitionPerDay();
			});
		}
	}

	private static Army homeArmy(CivWorldState state, MilitaryCatalog catalog, Village village, Kingdom kingdom,
			UnitType unit) {
		return state.military.armies.stream()
			.filter(army -> army.squads.stream().allMatch(squad -> AirDrop.jumps(catalog, squad) == AirDrop.jumps(unit)))
			.filter(army -> !army.garrison && army.march == null && army.kingdomId == kingdom.id
				&& Objects.equals(army.homeVillageId, village.id) && isAtHome(army, village))
			.findFirst()
			.orElseGet(() -> {
				Army army = Armies.create(state, kingdom.id, village.name);
				army.homeVillageId = village.id;
				return army;
			});
	}

	private static boolean isAtHome(Army army, Village village) {
		return army.squads.stream().flatMap(squad -> squad.members.stream())
			.allMatch(soldier -> Healing.isInside(village, soldier.position));
	}

	private static Squad squadWithRoom(CivWorldState state, Army army, UnitType unit, Vec3d place) {
		int most = Math.min(Squad.MAX_SOLDIERS, unit.squad().maximum());
		return army.squads.stream()
			.filter(squad -> squad.unitId.equals(unit.id()) && squad.members.size() < most)
			.findFirst()
			.orElseGet(() -> Armies.addSquad(state, army, unit.id(), place));
	}

	private static Vec3d musterPlace(Village village, String camp) {
		return village.buildings.stream()
			.filter(building -> building.definitionId().equals(camp))
			.map(Building::origin)
			.findFirst()
			.map(origin -> new Vec3d(origin.x() + 0.5, origin.y(), origin.z() + 0.5))
			.orElseGet(() -> new Vec3d(village.centre.x() + 0.5, village.centre.y(), village.centre.z() + 0.5));
	}
}
