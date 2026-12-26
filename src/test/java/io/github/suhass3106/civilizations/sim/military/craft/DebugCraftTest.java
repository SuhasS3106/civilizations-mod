package io.github.suhass3106.civilizations.sim.military.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import org.junit.jupiter.api.Test;

class DebugCraftTest {
	private static final MilitaryCatalog CATALOG = TestCatalogs.withTestPack(error -> { });

	@Test
	void jetIsReadyWithoutWorkshopOrGoods() {
		ArmyScene scene = new ArmyScene();
		Kingdom kingdom = scene.kingdom("Arden", 10);
		UnitType jet = CATALOG.unit("civilizations:jet_fighter").orElseThrow();
		CraftMotion place = CraftMotion.at(new Vec3d(20, 64, 20), 90);

		Craft craft = DebugCraft.give(scene.state, jet, kingdom, place);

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
