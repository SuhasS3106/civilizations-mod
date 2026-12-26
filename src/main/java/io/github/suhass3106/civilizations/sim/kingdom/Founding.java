package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.DailyStep;
import io.github.suhass3106.civilizations.sim.Homes;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.JobAssigner;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.NameGenerator;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Professions;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Staffing;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.LevelDefinition;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.military.siege.Gate;
import io.github.suhass3106.civilizations.sim.military.siege.Gates;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.Plot;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.WallPart;
import io.github.suhass3106.civilizations.sim.world.SettlementSite;
import io.github.suhass3106.civilizations.sim.world.SiteKey;
import io.github.suhass3106.civilizations.sim.world.TemplateShapes;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

public final class Founding {
	private static final double CHILDREN = 0.15;
	private static final int PEOPLE_PER_GUARD = 10;
	private static final int FOOD_DAYS = 5;
	private static final double APPROVAL = 60;

	private Founding() {
	}

	public static Optional<Kingdom> founded(CivWorldState state, SiteKey cell) {
		String text = cellText(cell);
		return state.kingdoms.stream().filter(k -> text.equals(k.siteCell)).findFirst();
	}

	private static String cellText(SiteKey cell) {
		return cell.cellX() + ":" + cell.cellZ();
	}

	public static Kingdom begin(CivWorldState state, SettlementSite capital) {
		return founded(state, capital.key()).orElseGet(() -> {
			Kingdom kingdom = Kingdoms.create(state, KingdomNames.kingdom(state, capital.seed()),
				KingdomNames.colour(capital.key().cellX(), capital.key().cellZ()));
			kingdom.banner = Banner.fromSeed(capital.seed(), kingdom.colour);
			kingdom.siteCell = cellText(capital.key());
			return kingdom;
		});
	}

	public static void addSettlement(CivWorldState state, Kingdom kingdom, SettlementPlan plan, TemplateShapes shapes,
			Function<Plot, LevelDefinition> levels, SimConfig config) {
		String key = plan.site().key().text();
		if (state.villages.stream().anyMatch(v -> key.equals(v.siteKey))) {
			return;
		}
		Village village = settle(Kingdoms.nextVillageId(state), plan, shapes, levels, config);
		state.villages.add(village);
		Kingdoms.addVillage(state, kingdom, village);
		placeGates(state, village, plan, shapes);
		if (plan.site().capital() && kingdom.npcKingId == null) {
			kingdom.npcKingId = village.citizens.stream()
				.filter(c -> c.livingAdult() && c.job == Job.IDLE).findFirst().map(c -> c.id).orElse(null);
		}
	}

	public static Kingdom found(CivWorldState state, List<SettlementPlan> plans, TemplateShapes shapes,
			Function<Plot, LevelDefinition> levels, SimConfig config) {
		SettlementSite capital = plans.getFirst().site();
		return founded(state, capital.key()).orElseGet(() -> {
			Kingdom kingdom = begin(state, capital);
			for (SettlementPlan plan : plans) {
				addSettlement(state, kingdom, plan, shapes, levels, config);
			}
			return kingdom;
		});
	}

	private static Village settle(int id, SettlementPlan plan, TemplateShapes shapes,
			Function<Plot, LevelDefinition> levels, SimConfig config) {
		SettlementSite site = plan.site();
		Village village = new Village(id, KingdomNames.settlement(site.seed()), plan.bell(), site.seed());
		village.siteKey = site.key().text();
		for (Plot plot : plan.plots()) {
			Effects effects = levels.apply(plot).effects();
			Building building = new Building(village.newId(), plot.definitionId(), plot.level(), plot.origin(),
				plot.rotation(), shapes.get(plot.templateId(), plot.rotation()).at(plot.origin()).footprint(),
				effects.beds(), effects.jobSlots(), plot.templateId());
			village.buildings.add(building);
			village.buildingEffects.put(building.id(), effects);
		}
		Simulation.applyEffects(village, config);
		populate(village, variant(site.biome()), config);
		village.guaranteedProfessions.addAll(Professions.guaranteed(site.capital(), site.seed()));
		giveWork(village, site.capital());
		Homes.assign(village);
		JobAssigner.assign(village);
		village.treasury.deposit(site.capital() ? 600 : 200);
		village.stockpile.add(Goods.WOOD, site.capital() ? 120 : 60);
		village.food = FOOD_DAYS * DailyStep.foodConsumption(village, config);
		village.approval.set(APPROVAL);
		village.autoGrowth = true;
		village.walled = !plan.wall().isEmpty();
		return village;
	}

	private static void placeGates(CivWorldState state, Village village, SettlementPlan plan, TemplateShapes shapes) {
		for (WallPart part : plan.wall()) {
			if (!part.templateId().contains("gate")) {
				continue;
			}
			var footprint = shapes.get(part.templateId(), part.rotation()).at(part.origin()).footprint();
			int minX = footprint.stream().mapToInt(Pos::x).min().orElse(part.origin().x());
			int maxX = footprint.stream().mapToInt(Pos::x).max().orElse(part.origin().x());
			int minZ = footprint.stream().mapToInt(Pos::z).min().orElse(part.origin().z());
			int maxZ = footprint.stream().mapToInt(Pos::z).max().orElse(part.origin().z());
			boolean alongX = part.rotation() % 2 == 0;
			int width = Math.clamp(alongX ? maxX - minX + 1 : maxZ - minZ + 1, 1, Gate.LARGEST_SIDE);
			int height = Math.clamp(4, 1, Gate.LARGEST_SIDE);
			int midX = (minX + maxX) / 2;
			int midZ = (minZ + maxZ) / 2;
			Pos corner = alongX ? new Pos(minX, part.origin().y(), midZ) : new Pos(midX, part.origin().y(), minZ);
			Gates.place(state, village.id, corner, alongX, width, height);
		}
	}

	private static void populate(Village village, String variant, SimConfig config) {
		int people = village.buildings.stream().mapToInt(Building::beds).sum();
		long adults = people - Math.round(CHILDREN * people);
		NameGenerator names = new NameGenerator(village.seed);
		for (int i = 0; i < people; i++) {
			int id = village.newId();
			Citizen citizen = new Citizen(id, names.forCitizen(id), i >= adults, false);
			citizen.childDaysLeft = citizen.child ? config.childGrowthDays() : 0;
			citizen.variant = variant;
			village.citizens.add(citizen);
		}
	}

	private static void giveWork(Village village, boolean capital) {
		int adults = (int) village.citizens.stream().filter(Citizen::livingAdult).count();
		int traders = Math.min(adults, village.guaranteedProfessions.size());
		for (int i = 0; i < traders; i++) {
			village.citizens.get(i).profession = village.guaranteedProfessions.get(i);
		}
		int guards = Math.ceilDiv(village.citizens.size(), PEOPLE_PER_GUARD);
		int left = Math.max(0, adults - traders - guards);
		int farmers = Math.min(left, village.buildings.stream().filter(Building::isField).mapToInt(Building::jobSlots).sum());
		int staff = Math.min(left - farmers, Staffing.required(village));
		int builders = Math.min(left - farmers - staff, capital ? 6 : 2);
		village.jobTargets.put(Job.TRADER, traders);
		village.jobTargets.put(Job.FARMER, farmers);
		village.jobTargets.put(Job.GUARD, guards);
		village.jobTargets.put(Job.STAFF, staff);
		village.jobTargets.put(Job.BUILDER, builders);
	}

	private static String variant(String biome) {
		String name = biome.substring(biome.indexOf(':') + 1);
		if (name.startsWith("snowy")) {
			return "minecraft:snow";
		}
		for (String variant : List.of("savanna", "desert", "taiga")) {
			if (name.startsWith(variant)) {
				return "minecraft:" + variant;
			}
		}
		return "minecraft:plains";
	}
}
