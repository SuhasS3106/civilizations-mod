package io.github.suhass3106.civilizations.sim.military;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import org.junit.jupiter.api.Test;

class PayTest {
	private final ArmyScene scene = new ArmyScene();
	private final Kingdom arden = scene.kingdom("Arden", 40);

	private void days(int count) {
		for (int i = 0; i < count; i++) {
			Pay.daily(scene.state);
		}
	}

	@Test
	void soldierCostsOneCrown() {
		scene.squad(arden, 8);
		WarChest.deposit(scene.state, arden.id, 100);
		days(1);
		assertEquals(92, WarChest.balance(scene.state, arden.id));
	}

	@Test
	void crewCostsTwo() {
		Squad squad = scene.squad(arden, 8);
		Craft craft = new Craft(scene.state.military.newId(), "Ram", "ram", arden.id, CraftMotion.at(ArmyScene.PLACE, 0));
		craft.crew.put("driver", squad.members.getFirst().id);
		scene.state.military.crafts.add(craft);
		assertEquals(9, Pay.dailyCost(scene.state, arden.id));
	}

	@Test
	void moraleFallsAfterTwoDays() {
		Squad squad = scene.squad(arden, 8);
		double before = squad.morale;
		days(2);
		assertEquals(before, squad.morale);
		days(1);
		assertEquals(before - Pay.ANGER, squad.morale);
	}

	@Test
	void soldiersGoHomeAfterFiveDays() {
		scene.squad(arden, 8);
		days(5);
		assertEquals(8, scene.capital(arden).citizens.stream().filter(Citizen::soldier).count());
		days(1);
		assertEquals(0, scene.capital(arden).citizens.stream().filter(Citizen::soldier).count());
	}

	@Test
	void partPayGoesToTheOldestSquadsFirst() {
		Squad first = scene.squad(arden, 8);
		Squad second = scene.squad(arden, 8);
		WarChest.deposit(scene.state, arden.id, 10);
		days(1);
		assertEquals(0, first.unpaidDays);
		assertEquals(1, second.unpaidDays);
		assertEquals(2, WarChest.balance(scene.state, arden.id));
	}

	@Test
	void chestNeverGoesBelowZero() {
		WarChest.deposit(scene.state, arden.id, 5);
		assertFalse(WarChest.withdraw(scene.state, arden.id, 6));
		assertTrue(WarChest.withdraw(scene.state, arden.id, 5));
		assertEquals(0, WarChest.balance(scene.state, arden.id));
	}
}
