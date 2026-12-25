package io.github.suhass3106.civilizations.sim.military.tactic;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.Squad;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class VehicleGroupTest {
	private final ArmyScene scene = new ArmyScene();
	private final Army army = Armies.create(scene.state, scene.kingdom("Own", 1).id, "Army");
	private final Squad tanks = squad("tank");
	private final Squad guns = squad("field_gun");
	private final Squad soldiers = squad("assault_infantry");

	private Squad squad(String unit) {
		return Armies.addSquad(scene.state, army, "civilizations:" + unit, ArmyScene.PLACE);
	}

	private Map<Integer, String> divide(Set<String> groups) {
		return Groups.divide(List.of(tanks, guns, soldiers), groups, TestCatalogs.real());
	}

	@Test
	void breakthroughGivesTheTanksTheirOwnGroup() {
		assertEquals(Map.of(tanks.id, "vehicles", guns.id, "artillery", soldiers.id, "all"),
			divide(Set.of("vehicles", "all")));
	}

	@Test
	void otherStrategiesKeepTheTanksBehindTheFront() {
		assertEquals("artillery", divide(Set.of("all")).get(tanks.id));
	}
}
