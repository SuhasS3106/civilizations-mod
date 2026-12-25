package io.github.suhass3106.civilizations.sim.economy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.persist.DefinitionCodecs;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Staffing;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.Works;
import io.github.suhass3106.civilizations.ui.view.ResourcesViews;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RecipeStepTest {
	private static final int FIRST = 4;
	private static final int SECOND = 7;
	private static final long RESERVE = 64;
	private static final Recipe STEEL = new Recipe(Map.of(Goods.METAL, 1L, Goods.COAL, 1L), 0, Goods.STEEL, 1, 24);
	private static final Recipe POWER = new Recipe(Map.of(Goods.COAL, 10L), 0, Goods.ENERGY, 160, 1);
	private static final Recipe WIRE = new Recipe(Map.of(Goods.WOOD, 1L), 0, Goods.POWDER, 1, 24);
	private static final EnergySources COAL_BURNS = EnergySources.of(
		List.of(new EnergySource(Goods.WOOD, 1), new EnergySource(Goods.COAL, 8)));

	private static Village village(int staff) {
		Village v = new Village(1, "Ashford", new Pos(0, 64, 0), 3L);
		v.stockpile.setCapacity(10_000);
		for (int i = 0; i < staff; i++) {
			Citizen c = new Citizen(v.newId(), "S", false, false);
			c.job = Job.STAFF;
			v.citizens.add(c);
		}
		return v;
	}

	private static void add(Village v, int id, Effects effects) {
		v.buildings.add(new Building(id, "civilizations:factory_" + id, 1, new Pos(8, 64, 8), 0, Set.of(), 0, 2));
		v.buildingEffects.put(id, effects);
		Staffing.assign(v);
	}

	private static Effects factory(Recipe... recipes) {
		return new Effects(0, 2, 0, 0, false, 0, 2, null, 0, 0).with(Works.factory(recipes));
	}

	private static Village steelworks(int staff, long metal, long coal) {
		Village v = village(staff);
		v.stockpile.add(Goods.METAL, metal);
		v.stockpile.add(Goods.COAL, coal);
		add(v, FIRST, factory(STEEL));
		return v;
	}

	private static long count(Village v, String good) {
		return v.stockpile.count(good);
	}

	@Test
	void steelNeedsMetalAndCoal() {
		Village v = steelworks(2, 100, 10);
		RecipeStep.run(v, COAL_BURNS);
		assertEquals(10, count(v, Goods.STEEL));
		assertEquals(90, count(v, Goods.METAL));
		assertEquals(0, count(v, Goods.COAL));
		RecipeStep.run(v, COAL_BURNS);
		assertEquals(10, count(v, Goods.STEEL));
	}

	@Test
	void lessStaffMakesLessSteel() {
		Village v = steelworks(1, 100, 100);
		RecipeStep.run(v, COAL_BURNS);
		assertEquals(12, count(v, Goods.STEEL));
	}

	@Test
	void twoFactoriesNeverUseTheSameCoal() {
		Village v = steelworks(4, 100, 30);
		add(v, SECOND, factory(STEEL));
		assertEquals(List.of(24L, 6L), RecipeStep.plan(v, COAL_BURNS).stream().map(RecipeStep.Made::times).toList());
		RecipeStep.run(v, COAL_BURNS);
		assertEquals(30, count(v, Goods.STEEL));
		assertEquals(0, count(v, Goods.COAL));
	}

	@Test
	void fullWarehouseStopsTheRecipe() {
		Village v = village(2);
		Recipe two = new Recipe(Map.of(Goods.WOOD, 1L), 0, Goods.POWDER, 3, 24);
		v.stockpile.add(Goods.WOOD, 100);
		v.stockpile.setCapacity(105);
		add(v, FIRST, factory(two));
		RecipeStep.run(v, COAL_BURNS);
		assertEquals(6, count(v, Goods.POWDER));
		assertEquals(98, count(v, Goods.WOOD));
	}

	@Test
	void secondRecipeUsesTheRestOfTheWork() {
		Village v = village(2);
		v.stockpile.add(Goods.METAL, 6);
		v.stockpile.add(Goods.COAL, 6);
		v.stockpile.add(Goods.WOOD, 100);
		add(v, FIRST, factory(STEEL, WIRE));
		RecipeStep.run(v, COAL_BURNS);
		assertEquals(6, count(v, Goods.STEEL));
		assertEquals(18, count(v, Goods.POWDER));
	}

	@Test
	void powerStationGivesEnergyToTheTown() {
		Village v = village(2);
		v.stockpile.add(Goods.COAL, 5000);
		add(v, FIRST, factory(POWER));
		RecipeStep.run(v, COAL_BURNS);
		assertEquals(160, v.energy);
		assertEquals(4990, count(v, Goods.COAL));
	}

	@Test
	void recipeWithEnergyBurnsFuel() {
		Village v = village(2);
		v.stockpile.add(Goods.COAL, 10);
		v.stockpile.add(Goods.WOOD, 100);
		add(v, FIRST, factory(new Recipe(Map.of(Goods.WOOD, 1L), 16, Goods.POWDER, 1, 24)));
		RecipeStep.run(v, COAL_BURNS);
		assertEquals(5, count(v, Goods.POWDER));
		assertEquals(0, count(v, Goods.COAL));
		assertEquals(0, v.energy);
	}

	@Test
	void resourcesScreenShowsSteel() {
		Village v = steelworks(2, 100, 10);
		CivWorldState state = new CivWorldState();
		state.villages.add(v);
		ViewPart.ResourcesPart part = ResourcesViews.resources(state, v, SimConfig.defaults(), List.of(), COAL_BURNS);
		assertEquals(10, part.flow(Goods.STEEL).net());
		assertEquals(-10, part.flow(Goods.COAL).net());
		assertEquals(-10, part.flow(Goods.METAL).net());
	}

	@Test
	void coalGivesEnergy() {
		Village v = village(2);
		v.stockpile.add(Goods.COAL, 2);
		assertEquals(16, COAL_BURNS.inStock(v));
	}

	@Test
	void furnaceUsesWoodWhenCoalIsKeptForSteel() {
		Village v = steelworks(4, 0, 24);
		v.stockpile.add(Goods.ORE, 10);
		v.stockpile.add(Goods.WOOD, 100);
		add(v, SECOND, new Effects(0, 2, 0, 0, false, 0, 2, null, 0, 24));
		FactoryStep.run(v, RESERVE, COAL_BURNS);
		assertEquals(24, count(v, Goods.COAL));
		assertEquals(90, count(v, Goods.WOOD));
		assertEquals(10, count(v, Goods.METAL));
	}

	@Test
	void refineryResultDoesNotChange() {
		Village v = village(2);
		v.stockpile.add(Goods.ORE, 10);
		v.stockpile.add(Goods.WOOD, 100);
		add(v, FIRST, new Effects(0, 2, 0, 0, false, 0, 2, null, 0, 24));
		FactoryStep.run(v, RESERVE, COAL_BURNS);
		assertEquals(10, count(v, Goods.METAL));
		assertEquals(90, count(v, Goods.WOOD));
		assertTrue(RecipeStep.plan(v, COAL_BURNS).isEmpty());
	}

	@Test
	void unknownGoodInARecipeIsReported() {
		String json = "{\"recipes\": [{\"uses\": {\"civilizations:cole\": 1}, \"makes\": \"civilizations:steel\","
			+ " \"times_per_day\": 1}]}";
		String error = DefinitionCodecs.EFFECTS.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).error()
			.orElseThrow().message();
		assertTrue(error.contains("civilizations:cole"), error);
	}
}
