package io.github.suhass3106.civilizations.ui.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.construction.BuildingCountRequirement;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.sim.construction.CoinsCost;
import io.github.suhass3106.civilizations.sim.construction.ConstructionJob;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.JobStage;
import io.github.suhass3106.civilizations.sim.construction.LevelDefinition;
import io.github.suhass3106.civilizations.sim.construction.GoodsCost;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.sim.economy.EnergySources;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.construction.WorkKind;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RealmViewsTest {
	static final SimConfig CONFIG = SimConfig.defaults();

	static final List<BuildingDefinition> DEFINITIONS = List.of(
		new BuildingDefinition(Building.HOUSE, "housing", List.of(
			new LevelDefinition("house", List.of(new CoinsCost(30)), List.of(), new Effects(4, 0, 0, 0, false, 0))), 1),
		new BuildingDefinition(Building.TOWN_HALL, "government", List.of(
			new LevelDefinition("hall", List.of(new CoinsCost(50)), List.of(), new Effects(0, 0, 0, 40, true, 0, 2)),
			new LevelDefinition("hall2", List.of(new CoinsCost(100)),
				List.of(new BuildingCountRequirement(Building.HOUSE, 2)), new Effects(0, 0, 0, 60, true, 0, 5))), 2));

	static Village village() {
		Village v = new Village(1, "Ashford", new Pos(0, 64, 0), 42L);
		v.buildRadius = 40;
		v.treasury.deposit(200);
		return v;
	}

	static Building house(Village v) {
		Building b = new Building(v.newId(), Building.HOUSE, 1, new Pos(5, 64, 5), 0,
			Set.of(new Pos(5, 64, 5), new Pos(6, 64, 6)), 4, 0);
		v.buildings.add(b);
		return b;
	}

	static Building townHall(Village v) {
		Building b = new Building(v.newId(), Building.TOWN_HALL, 1, new Pos(0, 64, 0), 0,
			Set.of(new Pos(0, 64, 0)), 0, 0);
		v.buildings.add(b);
		return b;
	}

	static ViewPart.MapPart map() {
		return new ViewPart.MapPart(1, -10, -10, 3, new byte[9]);
	}

	static RealmView view(Village v) {
		return RealmViews.build(v, "medieval", CONFIG, DEFINITIONS, true, List.of(), map(), 3, new ViewPart.LinesPart(List.of(), List.of(),
			new ViewPart.RailTerms(2, 4096, 256, 8), List.of()));
	}

	@Test
	void buildChangesNothing() {
		Village v = village();
		Building b = house(v);
		townHall(v);
		Citizen c = new Citizen(v.newId(), "A", false, false);
		c.job = Job.BUILDER;
		v.citizens.add(c);
		v.jobTargets.put(Job.BUILDER, 1);
		v.constructionQueue.add(new ConstructionJob(9, ConstructionJob.Type.UPGRADE, b, Effects.NONE,
			List.of(new WorkItem(WorkKind.PLACE, new Pos(1, 65, 1), "minecraft:stone", 1.0))));
		v.log("civilizations:house finished");
		Village before = v.copy();
		view(v);
		assertTrue(before.sameContent(v));
	}

	@Test
	void growthRowShowsNeed() {
		Village v = village();
		v.autoGrowth = true;
		v.need = io.github.suhass3106.civilizations.sim.growth.Need.BEDS;
		v.growthJobId = 4;
		ViewPart.GrowthRow row = view(v).build().growth();
		assertTrue(row.on());
		assertEquals(Optional.of(io.github.suhass3106.civilizations.sim.growth.Need.BEDS), row.need());
		assertEquals(Optional.of(4), row.jobId());
		assertEquals(CONFIG.growthReserve(), row.reserve());
	}

	@Test
	void growthRowChangeIsADelta() {
		Village v = village();
		RealmView before = view(v);
		v.autoGrowth = true;
		List<ViewPart> changed = ViewDiff.changed(before, view(v));
		assertEquals(1, changed.size());
		assertTrue(changed.get(0) instanceof ViewPart.BuildPart);
	}

	@Test
	void headerNumbers() {
		Village v = village();
		Building b = house(v);
		Citizen c = new Citizen(v.newId(), "A", false, false);
		v.citizens.add(c);
		v.constructionQueue.add(new ConstructionJob(9, ConstructionJob.Type.BUILD, b, Effects.NONE,
			List.of(new WorkItem(WorkKind.PLACE, new Pos(1, 65, 1), "minecraft:stone", 1.0))));
		v.log("first");
		v.log("last");
		ViewPart.Header header = view(v).header();
		assertEquals(200, header.coins());
		assertEquals(1, header.living());
		assertEquals(4, header.beds());
		assertEquals(40, header.radius());
		assertEquals(Optional.of(JobStage.BUILDING), header.stage());
		assertEquals("last", header.chronicle().getLast());
	}

	@Test
	void deadCitizensAreNotListed() {
		Village v = village();
		Citizen alive = new Citizen(v.newId(), "A", false, false);
		Citizen dead = new Citizen(v.newId(), "D", false, false);
		dead.dead = true;
		v.citizens.add(dead);
		v.citizens.add(alive);
		List<ViewPart.CitizenRow> rows = view(v).citizens().rows();
		assertEquals(1, rows.size());
		assertEquals(alive.id, rows.get(0).id());
	}

	@Test
	void rowShowsWhetherTheCitizenCanTrade() {
		Village v = village();
		Citizen plain = new Citizen(v.newId(), "P", false, false);
		Citizen trader = new Citizen(v.newId(), "T", false, false);
		trader.profession = "minecraft:mason";
		v.citizens.add(plain);
		v.citizens.add(trader);
		List<ViewPart.CitizenRow> rows = view(v).citizens().rows();
		assertFalse(rows.get(0).canTrade());
		assertTrue(rows.get(1).canTrade());
	}

	@Test
	void viewShowsAllCosts() {
		Village v = village();
		v.stockpile.add(Goods.WOOD, 50);
		List<BuildingDefinition> definitions = List.of(new BuildingDefinition(Building.HOUSE, "housing", List.of(
			new LevelDefinition("house", List.of(new CoinsCost(30), new GoodsCost(Goods.WOOD, 60),
				new GoodsCost(Goods.METAL, 20)), List.of(), new Effects(4, 0, 0, 0, false, 0))), 1));
		RealmView view = RealmViews.build(v, "medieval", CONFIG, definitions, true, List.of(), map(), 3,
			new ViewPart.LinesPart(List.of(), List.of(), new ViewPart.RailTerms(2, 4096, 256, 8), List.of()));
		assertEquals(List.of(
			new ViewPart.CostRow(Goods.COINS, 30, 200),
			new ViewPart.CostRow(Goods.WOOD, 60, 50),
			new ViewPart.CostRow(Goods.METAL, 20, 0)),
			view.build().catalogue().getFirst().cost());
	}

	@Test
	void anOutpostShowsTheGoodsOfItsParent() {
		CivWorldState state = new CivWorldState();
		Village parent = village();
		Village outpost = new Village(2, "Outpost 2", new Pos(500, 64, 0), 42L);
		outpost.kind = VillageKind.OUTPOST;
		outpost.parentId = parent.id;
		state.villages.addAll(List.of(parent, outpost));
		RealmView view = RealmViews.build(state, outpost, "medieval", CONFIG, DEFINITIONS, true, List.of(), map(), 3,
			new ViewPart.LinesPart(List.of(), List.of(), new ViewPart.RailTerms(2, 4096, 256, 8), List.of()),
			new ViewPart.TerritoryPart(0, 0, 0, new byte[0], List.of(), List.of()),
			new ViewPart.KingdomsPart(List.of()),
			new ViewPart.SettlementsPart(List.of(), new ViewPart.Rect(0, 0, 0, 0)),
			new ViewPart.SightPart(0, 0, 0, new byte[0]), List.of(), ViewPart.ResearchPart.EMPTY,
			EnergySources.WOOD_ONLY);
		assertTrue(houseEntry(view).affordable());
		assertEquals(List.of(new ViewPart.CostRow(Goods.COINS, 30, 200)), houseEntry(view).cost());
	}

	@Test
	void houseAffordability() {
		Village poor = village();
		poor.treasury.withdraw(171);
		assertEquals(29, poor.treasury.balance());
		assertFalse(houseEntry(view(poor)).affordable());
		Village exact = village();
		exact.treasury.withdraw(170);
		assertEquals(30, exact.treasury.balance());
		assertTrue(houseEntry(view(exact)).affordable());
	}

	private static ViewPart.CatalogueEntry houseEntry(RealmView view) {
		return view.build().catalogue().stream().filter(e -> e.id().equals(Building.HOUSE)).findFirst().orElseThrow();
	}

	@Test
	void busyBuildingIsMarked() {
		Village v = village();
		Building hall = townHall(v);
		v.constructionQueue.add(new ConstructionJob(9, ConstructionJob.Type.UPGRADE, hall, Effects.NONE, List.of()));
		assertTrue(view(v).build().buildings().get(0).busy());
	}

	@Test
	void upgradeShowsMissingRequirement() {
		Village v = village();
		townHall(v);
		house(v);
		ViewPart.BuildingRow row = view(v).build().buildings().stream()
			.filter(b -> b.definitionId().equals(Building.TOWN_HALL)).findFirst().orElseThrow();
		assertEquals(List.of(new ViewPart.RequirementRow(Building.HOUSE, 2, 1)), row.next().orElseThrow().requirements());
		assertFalse(row.upgradable());
		house(v);
		ViewPart.BuildingRow after = view(v).build().buildings().stream()
			.filter(b -> b.definitionId().equals(Building.TOWN_HALL)).findFirst().orElseThrow();
		assertTrue(after.upgradable());
	}

	@Test
	void upgradeShowsItsStaff() {
		Village v = village();
		Building hall = townHall(v);
		v.buildingEffects.put(hall.id(), new Effects(0, 0, 0, 40, true, 0, 2));
		Citizen staff = new Citizen(v.newId(), "S", false, false);
		staff.job = Job.STAFF;
		staff.workplaceId = hall.id();
		v.citizens.add(staff);

		ViewPart.BuildingRow row = view(v).build().buildings().stream()
			.filter(b -> b.definitionId().equals(Building.TOWN_HALL)).findFirst().orElseThrow();
		assertEquals(1, row.staffWorking());
		assertEquals(2, row.staffRequired());
		assertEquals(5, row.next().orElseThrow().staff());
	}

	@Test
	void territoryAndKingdomsPartsRoundTripInView() {
		Village v = village();
		ViewPart.TerritoryPart territory = new ViewPart.TerritoryPart(-32, -32, 1, new byte[] {0},
			List.of(), List.of());
		ViewPart.KingdomsPart kingdoms = new ViewPart.KingdomsPart(List.of());
		RealmView built = RealmViews.build(v, "medieval", CONFIG, DEFINITIONS, true, List.of(), map(), 3,
			new ViewPart.LinesPart(List.of(), List.of(), new ViewPart.RailTerms(2, 4096, 256, 8), List.of()),
			territory, kingdoms);
		assertEquals(territory, built.territory());
		assertEquals(kingdoms, built.kingdoms());
		assertEquals(18, built.parts().size());
	}
}
