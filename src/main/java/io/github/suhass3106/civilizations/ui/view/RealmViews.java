package io.github.suhass3106.civilizations.ui.view;

import io.github.suhass3106.civilizations.sim.ApprovalBreakdown;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.DailyAccount;
import io.github.suhass3106.civilizations.sim.DailyStep;
import io.github.suhass3106.civilizations.sim.DayAccount;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Mood;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Staffing;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.construction.BuildingCountRequirement;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.sim.construction.ConstructionJob;
import io.github.suhass3106.civilizations.sim.construction.Cost;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.JobStage;
import io.github.suhass3106.civilizations.sim.construction.LevelDefinition;
import io.github.suhass3106.civilizations.sim.construction.Requirement;
import io.github.suhass3106.civilizations.sim.construction.ResearchRequirement;
import io.github.suhass3106.civilizations.sim.economy.EnergySources;
import io.github.suhass3106.civilizations.sim.economy.Power;
import io.github.suhass3106.civilizations.sim.kingdom.Banner;
import io.github.suhass3106.civilizations.sim.kingdom.Claims;
import io.github.suhass3106.civilizations.sim.kingdom.Complexes;
import io.github.suhass3106.civilizations.sim.kingdom.KingdomSettings;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.placement.PlacementValidator;
import io.github.suhass3106.civilizations.sim.reputation.Standing;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

public final class RealmViews {
	private RealmViews() {
	}

	public static RealmView build(Village village, String era, SimConfig config, Collection<BuildingDefinition> definitions,
			boolean seatIsBell, List<ViewPart.Marker> citizenMarkers, ViewPart.MapPart map, long day,
			ViewPart.LinesPart lines) {
		return build(village, era, config, definitions, seatIsBell, citizenMarkers, map, day, lines,
			new ViewPart.TerritoryPart(0, 0, 0, new byte[0], List.of(), List.of()),
			new ViewPart.KingdomsPart(List.of()));
	}

	public static RealmView build(Village village, String era, SimConfig config, Collection<BuildingDefinition> definitions,
			boolean seatIsBell, List<ViewPart.Marker> citizenMarkers, ViewPart.MapPart map, long day,
			ViewPart.LinesPart lines, ViewPart.TerritoryPart territory, ViewPart.KingdomsPart kingdoms) {
		return build(new CivWorldState(), village, era, config, definitions, seatIsBell, citizenMarkers, map, day,
			lines, territory, kingdoms, new ViewPart.SettlementsPart(List.of(), new ViewPart.Rect(
				village.centre.x(), village.centre.z(), village.centre.x(), village.centre.z())),
			new ViewPart.SightPart(0, 0, 0, new byte[0]), List.of(), ViewPart.ResearchPart.EMPTY,
			EnergySources.WOOD_ONLY);
	}

	public static RealmView build(CivWorldState state, Village village, String era, SimConfig config,
			Collection<BuildingDefinition> definitions, boolean seatIsBell, List<ViewPart.Marker> citizenMarkers,
			ViewPart.MapPart map, long day, ViewPart.LinesPart lines, ViewPart.TerritoryPart territory,
			ViewPart.KingdomsPart kingdoms, ViewPart.SettlementsPart settlements, ViewPart.SightPart sight,
			List<ViewPart.LandRow> lands, ViewPart.ResearchPart research, EnergySources energySources) {
		return build(state, village, era, config, definitions, seatIsBell, citizenMarkers, map, day, lines, territory,
			kingdoms, settlements, sight, lands, research, energySources, ViewPart.PlansPart.EMPTY);
	}

	public static RealmView build(CivWorldState state, Village village, String era, SimConfig config,
			Collection<BuildingDefinition> definitions, boolean seatIsBell, List<ViewPart.Marker> citizenMarkers,
			ViewPart.MapPart map, long day, ViewPart.LinesPart lines, ViewPart.TerritoryPart territory,
			ViewPart.KingdomsPart kingdoms, ViewPart.SettlementsPart settlements, ViewPart.SightPart sight,
			List<ViewPart.LandRow> lands, ViewPart.ResearchPart research, EnergySources energySources,
			ViewPart.PlansPart plans) {
		Map<String, BuildingDefinition> byId = new HashMap<>();
		definitions.forEach(d -> byId.put(d.id(), d));
		return new RealmView(
			header(state, village, era, config),
			citizens(village, config),
			buildPart(village, Claims.payer(state, village).orElse(village), config, definitions, byId),
			treasury(village, config, seatIsBell, day),
			new ViewPart.ApprovalPart(village.approval.value(), ApprovalBreakdown.of(village.approval, config),
				config.strikeThreshold(), config.emigrationThreshold()),
			markers(village, citizenMarkers),
			map,
			lines,
			territory,
			kingdoms, ResourcesViews.resources(state, village, config, lands, energySources), settlements, sight,
			research, RadarViews.radar(state, Kingdoms.of(state, village.id).map(kingdom -> kingdom.id).orElse(0)),
			plans, ViewPart.DamagePart.EMPTY, ViewPart.AirPart.EMPTY);
	}

	public static ViewPart.KingdomsPart kingdoms(CivWorldState state, PlayerRef viewer, Set<Integer> knownIds,
			KingdomSettings settings) {
		List<ViewPart.KingdomRow> rows = new ArrayList<>();
		for (Kingdom k : state.kingdoms) {
			if (!knownIds.contains(k.id)) {
				continue;
			}
			int rep = k.reputation.getOrDefault(viewer, 0);
			long fine = rep < 0 ? (long) -rep * settings.finePerPoint() : 0L;
			rows.add(new ViewPart.KingdomRow(k.id, k.name, k.colour, k.banner, rep, Standing.of(rep, settings),
				k.villageIds.size(), fine));
		}
		rows.sort(Comparator.comparing(ViewPart.KingdomRow::name).thenComparingInt(ViewPart.KingdomRow::id));
		return new ViewPart.KingdomsPart(rows);
	}

	private static ViewPart.Header header(CivWorldState state, Village village, String era, SimConfig config) {
		int living = (int) village.citizens.stream().filter(c -> !c.dead).count();
		int beds = village.buildings.stream().mapToInt(Building::beds).sum();
		Optional<JobStage> stage = village.constructionQueue.stream().findFirst().map(JobStage::of);
		long delta = DailyStep.foodProduction(village, config) - DailyStep.foodConsumption(village, config);
		Optional<Kingdom> kingdom = Kingdoms.of(state, village.id);
		int kingdomId = kingdom.map(k -> k.id).orElse(0);
		String kingdomName = kingdom.map(k -> k.name).orElse(village.name);
		int kingdomColour = kingdom.map(k -> k.colour).orElse(0xA6ACAF);
		Banner banner = kingdom.map(k -> k.banner).orElse(Banner.EMPTY);
		List<ViewPart.SettlementRow> settlements = kingdom.map(k -> k.villageIds.stream()
			.map(id -> Villages.byId(state, id))
			.flatMap(Optional::stream)
			.map(v -> new ViewPart.SettlementRow(v.id, v.name, v.id == k.capitalId))
			.toList()).orElseGet(() -> List.of(new ViewPart.SettlementRow(village.id, village.name, true)));
		return new ViewPart.Header(village.id, village.name, kingdomId, kingdomName, kingdomColour, banner, settlements,
			era, village.treasury.balance(), village.approval.value(), village.food, delta, living, beds,
			village.buildRadius, stage, List.copyOf(village.chronicle), complexSize(village, config));
	}

	private static ViewPart.ComplexSize complexSize(Village village, SimConfig config) {
		if (!Complexes.isComplex(village)) {
			return ViewPart.ComplexSize.NO_COMPLEX;
		}
		return village.buildRadius < config.complex().enlargedRadius() ? ViewPart.ComplexSize.SMALL
			: ViewPart.ComplexSize.LARGE;
	}

	private static ViewPart.CitizensPart citizens(Village village, SimConfig config) {
		List<ViewPart.CitizenRow> rows = village.citizens.stream()
			.filter(c -> !c.dead)
			.sorted(Comparator.comparingInt(c -> c.id))
			.map(c -> row(c, village, config))
			.toList();
		return new ViewPart.CitizensPart(copyTargets(village), rows);
	}

	private static Map<Job, Integer> copyTargets(Village village) {
		Map<Job, Integer> targets = new EnumMap<>(Job.class);
		targets.putAll(village.jobTargets);
		return targets;
	}

	private static ViewPart.CitizenRow row(Citizen c, Village village, SimConfig config) {
		return new ViewPart.CitizenRow(c.id, c.name, c.job, Optional.ofNullable(c.jobOverride), c.child, c.striking,
			Mood.of(c, village, config), Optional.ofNullable(c.homeBuildingId),
			c.profession != null);
	}

	private static ViewPart.BuildPart buildPart(Village village, Village funds, SimConfig config,
			Collection<BuildingDefinition> definitions, Map<String, BuildingDefinition> byId) {
		List<ViewPart.CatalogueEntry> catalogue = definitions.stream()
			.filter(d -> !d.id().equals(Building.LOADING_PLATFORM))
			.sorted(Comparator.comparing(BuildingDefinition::id))
			.flatMap(d -> d.level(1).stream().map(level -> entry(village, funds, d, level)))
			.toList();
		List<ViewPart.JobRow> jobs = village.constructionQueue.stream().map(RealmViews::jobRow).toList();
		List<ViewPart.BuildingRow> buildings = village.buildings.stream()
			.sorted(Comparator.comparingInt(Building::id))
			.map(b -> buildingRow(village, funds, b, byId.get(b.definitionId())))
			.toList();
		ViewPart.GrowthRow growth = new ViewPart.GrowthRow(village.autoGrowth, Optional.ofNullable(village.need),
			Optional.ofNullable(village.growthJobId), config.growthReserve());
		return new ViewPart.BuildPart(catalogue, jobs, buildings, growth);
	}

	private static ViewPart.CatalogueEntry entry(Village village, Village funds, BuildingDefinition definition,
			LevelDefinition level) {
		return new ViewPart.CatalogueEntry(definition.id(), definition.category(), costRows(funds, level),
			requirements(PlacementValidator.whoNeedsTheBuildings(village, funds, level), level), affordable(funds, level),
			level.effects());
	}

	private static ViewPart.JobRow jobRow(ConstructionJob job) {
		return new ViewPart.JobRow(job.id, job.type.name(), job.target.definitionId(), job.target.level(),
			JobStage.of(job), job.nextIndex(), job.items().size());
	}

	private static ViewPart.BuildingRow buildingRow(Village village, Village funds, Building building,
			BuildingDefinition definition) {
		boolean busy = village.constructionQueue.stream().anyMatch(j -> j.target.id() == building.id());
		Optional<LevelDefinition> nextLevel = definition == null
			? Optional.empty()
			: definition.level(building.level() + 1);
		Optional<ViewPart.NextLevel> next = nextLevel.map(level ->
			new ViewPart.NextLevel(costRows(funds, level), requirements(village, level), affordable(funds, level),
				level.effects().workers()));
		boolean upgradable = !busy
			&& nextLevel.isPresent()
			&& PlacementValidator.requirementsMet(village, nextLevel.get())
			&& affordable(funds, nextLevel.get());
		Effects currentEffects = village.buildingEffects.get(building.id());
		int staffRequired = currentEffects != null ? currentEffects.workers()
			: definition == null ? 0 : definition.level(building.level()).map(l -> l.effects().workers()).orElse(0);
		int staffWorking = Staffing.working(village, building.id());
		return new ViewPart.BuildingRow(building.id(), building.definitionId(), building.level(), busy,
			staffWorking, staffRequired, next, upgradable, Power.problem(village, building));
	}

	private static List<ViewPart.CostRow> costRows(Village village, LevelDefinition level) {
		return level.cost().stream()
			.map(c -> new ViewPart.CostRow(c.good(), c.amount(), c.available(village)))
			.toList();
	}

	private static boolean affordable(Village village, LevelDefinition level) {
		return Cost.canPayAll(level.cost(), village);
	}

	private static List<ViewPart.RequirementRow> requirements(Village village, LevelDefinition level) {
		return level.requires().stream().map(r -> requirementRow(village, r)).toList();
	}

	private static ViewPart.RequirementRow requirementRow(Village village, Requirement requirement) {
		return switch (requirement) {
			case BuildingCountRequirement count -> new ViewPart.RequirementRow(count.building(), count.min(),
				(int) village.buildings.stream().filter(b -> b.definitionId().equals(count.building())).count());
			case ResearchRequirement research ->
				new ViewPart.RequirementRow(ViewPart.RequirementRow.TOPIC + research.topic(), 1, 0);
		};
	}

	private static ViewPart.TreasuryPart treasury(Village village, SimConfig config, boolean seatIsBell, long day) {
		DayAccount forecast = DailyAccount.compute(village, config, day + 1);
		return new ViewPart.TreasuryPart(village.treasury.balance(), village.taxRate, forecast,
			List.copyOf(village.ledger), new TreeMap<>(village.stockpile.counts()), village.stockpile.capacity(),
			config.emeraldRate(), seatIsBell);
	}

	private static ViewPart.MarkersPart markers(Village village, List<ViewPart.Marker> citizenMarkers) {
		List<ViewPart.Outline> outlines = new ArrayList<>();
		village.buildings.stream().sorted(Comparator.comparingInt(Building::id))
			.forEach(b -> outlines.add(Outlines.of(b, false)));
		village.constructionQueue.forEach(j -> outlines.add(Outlines.of(j.target, true)));
		return new ViewPart.MarkersPart(village.centre, village.buildRadius, List.copyOf(outlines),
			List.copyOf(citizenMarkers));
	}
}
