package io.github.suhass3106.civilizations.sim.military.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class DebugCraftTest {
	private static final MilitaryCatalog CATALOG = TestCatalogs.withTestPack(error -> { });

	@Test
	void jetWithoutAKingdomBurnsFuelAndGetsSuppliesWhenItStands() {
		ArmyScene scene = new ArmyScene();
		UnitType jet = CATALOG.unit("civilizations:jet_fighter").orElseThrow();
		Craft craft = DebugCraft.give(scene.state, jet, Optional.empty(), flying(0));
		CraftLife.step(scene.state, CATALOG, 20);
		craft.steered = true;
		craft.motion = flying(40);
		craft.heavyAmmunition = 0;
		CraftLife.step(scene.state, CATALOG, 20);

		assertEquals(jet.supply().tank() - 0.8, craft.fuel, 1.0E-9);
		assertEquals(0, craft.heavyAmmunition);

		craft.motion = CraftMotion.at(new Vec3d(0, 64, 40), 0);
		CraftLife.step(scene.state, CATALOG, 20);

		assertEquals(jet.supply().tank(), craft.fuel);
		assertEquals(16, craft.heavyAmmunition);
	}

	@Test
	void cleanupKeepsAJetWithoutAKingdom() {
		ArmyScene scene = new ArmyScene();
		UnitType jet = CATALOG.unit("civilizations:jet_fighter").orElseThrow();
		Craft forEverybody = DebugCraft.give(scene.state, jet, Optional.empty(), flying(0));
		Craft ofALostKingdom = DebugCraft.give(scene.state, jet, Optional.empty(), flying(0));
		ofALostKingdom.kingdomId = 999;

		Armies.removeDeadLinks(scene.state);

		assertEquals(List.of(forEverybody), scene.state.military.crafts);
	}

	private static CraftMotion flying(double z) {
		return new CraftMotion(new Vec3d(0, 100, z), 0, 0, 0, 2);
	}

	@Test
	void jetIsReadyWithoutWorkshopOrGoods() {
		ArmyScene scene = new ArmyScene();
		Kingdom kingdom = scene.kingdom("Arden", 10);
		UnitType jet = CATALOG.unit("civilizations:jet_fighter").orElseThrow();
		CraftMotion place = CraftMotion.at(new Vec3d(20, 64, 20), 90);

		Craft craft = DebugCraft.give(scene.state, jet, Optional.of(kingdom), place);

		assertEquals(List.of(craft), scene.state.military.crafts);
		assertEquals(kingdom.id, craft.kingdomId);
		assertEquals(place, craft.motion);
		assertEquals(jet.supply().tank(), craft.fuel);
		assertEquals(16, craft.heavyAmmunition);
		assertEquals(120, craft.lightAmmunition);
		assertTrue(craft.care.isReady());
		assertTrue(jet.parts().keySet().stream().allMatch(part -> CraftParts.health(craft, part) == 1));
	}
}
