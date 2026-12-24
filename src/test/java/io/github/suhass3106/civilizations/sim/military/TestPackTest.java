package io.github.suhass3106.civilizations.sim.military;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.persist.StateCodecs;
import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.military.battle.BattleScene;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.type.Behaviour;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.OrderType;
import io.github.suhass3106.civilizations.sim.military.type.TargetKind;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class TestPackTest {
	private final List<String> errors = new ArrayList<>();
	private final MilitaryCatalog catalog = TestCatalogs.withTestPack(errors::add);
	private final ArmyScene scene = new ArmyScene();
	private final Kingdom kingdom = scene.kingdom("Arden", 40);

	private Squad create(UnitType unit) {
		Army army = Armies.create(scene.state, kingdom.id, unit.id());
		Squad squad = Armies.addSquad(scene.state, army, unit.id(), ArmyScene.PLACE);
		int members = unit.isCraft() ? unit.crew().minimum() : unit.squad().minimum();
		scene.capital(kingdom).citizens.stream().filter(Citizen::civilianAdult).limit(members).toList()
			.forEach(c -> Armies.enlist(scene.state, squad.id, new SoldierId(kingdom.capitalId, c.id), unit.id())
				.orElseThrow());
		if (unit.isCraft()) {
			Craft craft = new Craft(scene.state.military.newId(), unit.id(), unit.id(), kingdom.id,
				CraftMotion.at(ArmyScene.PLACE, 0));
			unit.parts().keySet().forEach(part -> craft.partHealth.put(part, 1.0));
			for (int i = 0; i < members; i++) {
				craft.crew.put(unit.crew().seats().get(i), squad.members.get(i).id);
			}
			scene.state.military.crafts.add(craft);
			squad.crafts.add(craft.id);
		}
		return squad;
	}

	private OrderTarget target(OrderType type) {
		TargetKind kind = type.targets().stream().sorted().findFirst().orElseThrow();
		return switch (kind) {
			case PLACE -> new OrderTarget.Place(ArmyScene.PLACE);
			case AREA -> new OrderTarget.Area(ArmyScene.PLACE, 16);
			case SQUAD -> new OrderTarget.SquadTarget(1);
			case CRAFT -> new OrderTarget.CraftTarget(1);
			case SETTLEMENT -> new OrderTarget.Settlement(kingdom.capitalId);
			case STRUCTURE -> new OrderTarget.Structure(kingdom.capitalId, 1);
			case ROUTE -> new OrderTarget.Route(List.of(ArmyScene.PLACE, Vec3d.ZERO));
			case PLAYER -> new OrderTarget.PlayerTarget(new PlayerRef(new UUID(1, 1)));
		};
	}

	private CivWorldState saveAndLoad() {
		JsonElement saved = StateCodecs.STATE.encodeStart(JsonOps.INSTANCE, scene.state).getOrThrow();
		return StateCodecs.strict(StateCodecs.STATE).parse(JsonOps.INSTANCE, saved).getOrThrow();
	}

	@Test
	void eachTestUnitTakesEachOrderOfItsSetAndSurvivesASave() {
		for (UnitType unit : TestCatalogs.testUnits()) {
			Squad squad = create(unit);
			long tick = 0;
			for (String order : unit.squad().orderSet()) {
				OrderTarget target = target(catalog.order(order).orElseThrow());
				assertInstanceOf(Orders.Accepted.class, Orders.give(scene.state, catalog, Order.Giver.king(kingdom.id),
					squad.id, Order.of(order, target, Order.Giver.NOBODY, ++tick)), unit.id() + " " + order);
				assertEquals(scene.state, saveAndLoad());
			}
		}
		assertEquals(4, scene.state.military.armies.size());
		assertEquals(List.of(), UnknownTypes.replace(scene.state, catalog));
	}

	@Test
	void testCraftsFightAFarBattle() {
		BattleScene battles = new BattleScene(scene);
		Kingdom enemy = scene.kingdom("Brenn", 60);
		Army own = Armies.create(scene.state, kingdom.id, "Own");
		Army other = Armies.create(scene.state, enemy.id, "Other");
		for (String unit : List.of("testpack:test_tank", "testpack:test_aircraft", "testpack:test_ship")) {
			battles.craft(own, unit, 40);
			battles.craft(other, unit, 40);
		}
		Battles.start(scene.state, BattleScene.RULES, own, other, ArmyScene.PLACE, 0);
		Battles.advance(scene.state, BattleScene.RULES, 200);
		assertTrue(scene.state.military.crafts.size() < 6, "crafts left: " + scene.state.military.crafts.size());
		assertEquals(scene.state, saveAndLoad());
	}

	@Test
	void unitWithAnUnknownBehaviourHolds() {
		assertEquals(Behaviour.HOLDS, catalog.behaviour("testpack:test_dreamer"));
	}

	@Test
	void saveLoadsWithoutThePack() {
		TestCatalogs.testUnits().forEach(this::create);
		CivWorldState loaded = saveAndLoad();
		UnknownTypes.replace(loaded, TestCatalogs.real());
		assertTrue(Armies.squads(loaded).allMatch(s -> s.inactive && s.members.isEmpty()));
		assertTrue(loaded.villages.getFirst().citizens.stream().noneMatch(Citizen::soldier));
		assertEquals(40, loaded.villages.getFirst().citizens.size());
		assertTrue(loaded.military.crafts.stream().allMatch(c -> c.crew.isEmpty()));
	}
}
