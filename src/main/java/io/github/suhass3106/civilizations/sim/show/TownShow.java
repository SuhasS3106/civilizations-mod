package io.github.suhass3106.civilizations.sim.show;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.war.Sieges;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.CraftOrder;
import io.github.suhass3106.civilizations.sim.military.Alarm;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Healing;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import io.github.suhass3106.civilizations.sim.military.news.Radar;
import io.github.suhass3106.civilizations.sim.military.siege.Posts;
import io.github.suhass3106.civilizations.sim.military.siege.Stage;
import io.github.suhass3106.civilizations.sim.military.siege.StructureHealth;
import io.github.suhass3106.civilizations.sim.military.siege.StructureId;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.military.type.UnitType.Domain;
import io.github.suhass3106.civilizations.sim.rail.DirectedEdge;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.train.TrainState;
import io.github.suhass3106.civilizations.sim.research.Research;
import io.github.suhass3106.civilizations.sim.research.ResearchState;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

public final class TownShow {
	public static final int SIGNAL_ARM_UP = 1;
	public static final int PLATFORM_BELL = 2;
	public static final int TRAIN_DOCKED = 4;
	public static final int MISSILES = 8;
	private static final double WATCHED_DISTANCE = 512;
	private static final double AT_THE_PORTAL = 24;
	private static final long RADIO_TICKS = 100;
	private static final double TOWN_CAMP_RATIO = 0.5;
	private static final Set<String> WATCHES_FOR_THE_ENEMY = Set.of("anti_air_post", "coast_battery", "missile_site",
		"radar_station");

	private final CivWorldState state;
	private final MilitaryCatalog catalog;
	private final Village village;
	private final long dayTime;
	private final Optional<Kingdom> kingdom;
	private final boolean alarm;
	private final boolean siege;
	private final Map<Integer, Integer> workers = new HashMap<>();
	private final Set<Integer> homes = new HashSet<>();
	private List<Soldier> soldiers;
	private Collection<Radar.Contact> contacts;

	public TownShow(CivWorldState state, MilitaryCatalog catalog, Village village, long dayTime) {
		this.state = state;
		this.catalog = catalog;
		this.village = village;
		this.dayTime = dayTime;
		this.kingdom = Kingdoms.of(state, village.id);
		this.alarm = Alarm.active(state, village.id);
		this.siege = Sieges.isClosed(state, village.id);
		village.citizens.forEach(this::count);
	}

	private void count(Citizen citizen) {
		if (citizen.dead) {
			return;
		}
		if (citizen.homeBuildingId != null) {
			homes.add(citizen.homeBuildingId);
		}
		if (citizen.child || citizen.striking) {
			return;
		}
		Integer workplace = switch (citizen.job) {
			case STAFF, GUNSMITH -> citizen.workplaceId;
			case CAMP_WORKER -> citizen.workplaceOverride;
			default -> null;
		};
		if (workplace != null && citizen.livingAdult()) {
			workers.merge(workplace, 1, Integer::sum);
		}
	}

	public boolean alarm() {
		return alarm;
	}

	public BuildingShow of(Building building) {
		Stage stage = StructureHealth.stage(state, StructureId.building(village.id, building.id()));
		if (stage != Stage.WHOLE) {
			return BuildingShow.damaged(stage);
		}
		return BuildingShow.of(alarm && !WATCHES_FOR_THE_ENEMY.contains(name(building)), pace(building), pose(building));
	}

	private int pace(Building building) {
		return switch (name(building)) {
			case "refinery", "gunpowder_factory", "steelworks", "power_station", "fuel_works", "electronics_factory",
				"arsenal" -> madeGoods(building) ? staffPace(building) : 0;
			case "lumber_camp", "mining_camp", "coal_mine", "oil_well" -> madeGoods(building) ? campPace(building) : 0;
			case "dock", "shipyard", "siege_workshop", "vehicle_works", "aircraft_works" ->
				hasAnOrder(building) ? staffPace(building) : 0;
			case "town_hall", "train_station", "warehouse", "supply_depot", "telegraph_office", "stable", "gunsmith_shop" ->
				staffPace(building);
			case "house", "bunkhouse" -> fullIf(homes.contains(building.id()) && WorkHours.isAtHome(dayTime));
			case "library", "university", "laboratory" -> fullIf(researches());
			case "hospital" -> fullIf(wounded() > 0);
			case "army_camp", "field_camp" -> fullIf(!soldiers().isEmpty());
			case "town_square" -> fullIf(WorkHours.isDay(dayTime) && !siege);
			case "radar_station" -> fullIf(!contacts().isEmpty());
			case "anti_air_post" -> fullIf(nearest(building, Domain.AIR).isPresent());
			case "coast_battery" -> fullIf(nearest(building, Domain.SEA).isPresent());
			case "missile_site" -> fullIf(aimsAtATarget(building));
			case "balloon_site" -> fullIf(crafts(building).anyMatch(craft -> !craft.mission.manoeuvre().goesOut()
				&& craft.mission.manoeuvre().flies()));
			case "airfield", "jet_airfield", "helicopter_pad" ->
				fullIf(crafts(building).anyMatch(craft -> craft.mission.manoeuvre().usesTheRunway()));
			case "radio_mast" -> fullIf(hasNewOrder());
			case "portal_building" -> fullIf(squadsAt(building) > 0);
			default -> 0;
		};
	}

	private int pose(Building building) {
		return switch (name(building)) {
			case "town_hall" -> wars() + (kingdom.filter(Kingdom::playerRuled).isPresent() ? 1 : 0);
			case "town_square" -> siege ? 1 : 0;
			case "warehouse", "supply_depot", "rail_depot" ->
				(int) Math.min(village.stockpile.total(), Integer.MAX_VALUE);
			case "library", "university", "laboratory" -> research().map(r -> r.finished.size()).orElse(0);
			case "hospital" -> wounded();
			case "army_camp", "field_camp" -> trains() ? 1 : 0;
			case "stable" -> hasHorses() ? 1 : 0;
			case "oil_well" -> village.stockpile.total() >= village.stockpile.capacity() ? 1 : 0;
			case "dock", "shipyard", "siege_workshop", "vehicle_works", "aircraft_works" -> finishedCraft(building);
			case "train_station" -> station(building);
			case "telegraph_office" -> state.military.townEvents.count(village.id, TownEvents.Kind.TELEGRAM);
			case "portal_guard" -> state.military.townEvents.count(village.id, TownEvents.Kind.PORTAL_MOVED);
			case "portal_building" -> squadsAt(building);
			case "radar_station" -> nearest(building, List.of(Domain.values()), Double.MAX_VALUE)
				.map(place -> Bearing.pose(building, place, contacts().size())).orElse(0);
			case "anti_air_post" -> nearest(building, Domain.AIR).map(place -> Bearing.pose(building, place, 1)).orElse(0);
			case "coast_battery" -> nearest(building, Domain.SEA).map(place -> Bearing.pose(building, place, 1)).orElse(0);
			case "missile_site" -> missiles(building);
			default -> 0;
		};
	}

	private static String name(Building building) {
		return building.definitionId().substring(building.definitionId().indexOf(':') + 1);
	}

	private static int fullIf(boolean works) {
		return works ? BuildingShow.FULL_PACE : 0;
	}

	private boolean madeGoods(Building building) {
		return village.workedBuildings.contains(building.id());
	}

	private int staffPace(Building building) {
		int needed = effects(building).workers();
		return needed <= 0 ? 0 : hours(building, (double) workers.getOrDefault(building.id(), 0) / needed);
	}

	private int campPace(Building building) {
		if (village.kind != VillageKind.OUTPOST) {
			return hours(building, TOWN_CAMP_RATIO);
		}
		return hours(building, (double) workers.getOrDefault(building.id(), 0) / Math.max(1, effects(building).jobSlots()));
	}

	private int hours(Building building, double ratio) {
		return WorkHours.staffWorks(dayTime, building.id()) ? BuildingShow.pace(ratio) : 0;
	}

	private Effects effects(Building building) {
		return village.buildingEffects.getOrDefault(building.id(), Effects.NONE);
	}

	private boolean hasAnOrder(Building building) {
		return state.military.records.craftOrders.stream().anyMatch(order -> isFrom(order, building));
	}

	private boolean isFrom(CraftOrder order, Building building) {
		return order.villageId() == village.id && order.buildingId() == building.id();
	}

	private int finishedCraft(Building building) {
		return (int) state.military.crafts.stream()
			.filter(craft -> !craft.isAPost() && Objects.equals(craft.homeVillageId, village.id))
			.filter(craft -> unit(craft.typeId).filter(unit -> unit.cost().madeIn().equals(building.definitionId())).isPresent())
			.count();
	}

	private Optional<UnitType> unit(String id) {
		return catalog.unit(id);
	}

	private Optional<ResearchState> research() {
		return kingdom.flatMap(own -> Research.of(state, own.id));
	}

	private boolean researches() {
		return research().filter(r -> !r.active.isEmpty() && r.waitingFor.isEmpty()).isPresent();
	}

	private int wars() {
		return kingdom.map(own -> (int) state.military.wars.stream()
			.filter(war -> war.attackers.contains(own.id) || war.defenders.contains(own.id)).count()).orElse(0);
	}

	private boolean trains() {
		return !alarm && WorkHours.isDay(dayTime)
			&& state.military.training.stream().anyMatch(training -> training.villageId() == village.id);
	}

	private List<Soldier> soldiers() {
		if (soldiers == null) {
			soldiers = kingdom.stream().flatMap(own -> state.military.armies.stream().filter(army -> army.kingdomId == own.id))
				.flatMap(TownShow::members).filter(soldier -> Healing.isInside(village, soldier.position)).toList();
		}
		return soldiers;
	}

	private static Stream<Soldier> members(Army army) {
		return army.squads.stream().flatMap(squad -> squad.members.stream());
	}

	private int wounded() {
		return (int) soldiers().stream().filter(soldier -> soldier.state == SoldierState.WOUNDED).count();
	}

	private boolean hasHorses() {
		return soldiers().stream().anyMatch(soldier -> soldier.horseHealthPart > 0
			&& unit(soldier.unitId).filter(type -> type.movement().mount().isPresent()).isPresent());
	}

	private Collection<Radar.Contact> contacts() {
		if (contacts == null) {
			contacts = kingdom.map(own -> Radar.contacts(state, own.id)).orElse(List.of());
		}
		return contacts;
	}

	private Optional<Vec3d> nearest(Building building, Domain domain) {
		return nearest(building, List.of(domain), WATCHED_DISTANCE);
	}

	private Optional<Vec3d> nearest(Building building, List<Domain> domains, double reach) {
		Vec3d from = Bearing.middle(building);
		return contacts().stream().filter(contact -> domains.contains(contact.domain())).map(Radar.Contact::place)
			.filter(place -> place.subtract(from).horizontalLength() <= reach)
			.min(Comparator.comparingDouble(place -> place.subtract(from).horizontalLength()));
	}

	private Optional<Craft> post(Building building) {
		return state.military.crafts.stream().filter(craft -> Objects.equals(craft.postId, building.id())
			&& Objects.equals(craft.homeVillageId, village.id)).findFirst();
	}

	private int missiles(Building building) {
		return post(building).map(craft -> unit(craft.typeId).stream().flatMap(type -> type.weapons().stream())
			.flatMap(id -> catalog.weapon(id).stream()).filter(weapon -> weapon.guided()).findFirst()
			.map(weapon -> Math.min(MISSILES - 1, craft.heavyAmmunition / Math.max(1, weapon.ammunitionPerShot()))).orElse(0))
			.orElse(0);
	}

	private boolean aimsAtATarget(Building building) {
		return missiles(building) > 0 && nearest(building, Domain.AIR).isPresent()
			&& post(building).filter(craft -> Posts.isManned(state, craft)).isPresent();
	}

	private Stream<Craft> crafts(Building airfield) {
		return state.military.crafts.stream().filter(craft -> Objects.equals(craft.homeVillageId, village.id)
			&& craft.mission != null && craft.mission.airfieldId() == airfield.id());
	}

	private boolean hasNewOrder() {
		return kingdom.stream().flatMap(own -> state.military.armies.stream().filter(army -> army.kingdomId == own.id))
			.flatMap(army -> army.squads.stream())
			.anyMatch(squad -> squad.order != null && squad.order.tick() > 0
				&& state.lastTick - squad.order.tick() < RADIO_TICKS);
	}

	private int squadsAt(Building portal) {
		Vec3d middle = Bearing.middle(portal);
		return kingdom.stream().flatMap(own -> state.military.armies.stream().filter(army -> army.kingdomId == own.id))
			.filter(army -> army.march != null && !army.march.gates().isEmpty())
			.flatMap(army -> army.squads.stream())
			.mapToInt(squad -> squad.members.stream().limit(1)
				.anyMatch(soldier -> soldier.position.subtract(middle).horizontalLength() <= AT_THE_PORTAL) ? 1 : 0).sum();
	}

	private int station(Building building) {
		int pose = 0;
		for (TrainState train : state.rail.trains) {
			pose |= signals(train, building);
		}
		return pose;
	}

	private int signals(TrainState train, Building building) {
		return switch (train.phase) {
			case DOCKED -> state.rail.nodes.stream().anyMatch(node -> node.id() == train.atNode
				&& node.villageId() == village.id && node.stationBuildingId() == building.id()) ? TRAIN_DOCKED : 0;
			case DEPARTING -> !train.route.isEmpty() && isPlatform(train.route.getFirst(), building)
				? PLATFORM_BELL | TRAIN_DOCKED : 0;
			case ARRIVING -> comesTo(train, building) ? TRAIN_DOCKED : 0;
			case ACCELERATING, CRUISING, BRAKING -> comesTo(train, building) ? SIGNAL_ARM_UP : 0;
		};
	}

	private boolean comesTo(TrainState train, Building building) {
		return !train.route.isEmpty() && isPlatform(train.route.getLast(), building);
	}

	private boolean isPlatform(DirectedEdge part, Building building) {
		return state.rail.edge(part.edgeId())
			.filter(rail -> rail.stationVillageId == village.id && rail.stationBuildingId == building.id()).isPresent();
	}
}
