package io.github.suhass3106.civilizations.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.kingdom.KingdomSettings;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import io.github.suhass3106.civilizations.sim.reputation.ReputationEvent;
import java.lang.reflect.Field;
import java.lang.reflect.RecordComponent;
import org.junit.jupiter.api.Test;

class CivConfigModelTest {
	private static Object read(Object owner, String name) throws ReflectiveOperationException {
		Field field = owner.getClass().getField(name);
		return field.get(owner);
	}

	private static void assertFieldsMatchRecord(Object model, Record record) throws ReflectiveOperationException {
		for (RecordComponent component : record.getClass().getRecordComponents()) {
			Object expected = component.getAccessor().invoke(record);
			Object actual = read(model, component.getName());
			if (expected instanceof Record nested) {
				assertFieldsMatchRecord(actual, nested);
			} else {
				assertEquals(expected, actual, component.getName());
			}
		}
	}

	@Test
	void everySimConfigDefaultMatchesTheModelDefault() throws ReflectiveOperationException {
		assertFieldsMatchRecord(new CivConfigModel(), SimConfig.defaults());
	}

	@Test
	void railDefaultsMatchTheRecord() throws ReflectiveOperationException {
		assertFieldsMatchRecord(new CivConfigModel(), RailSettings.defaults());
	}

	@Test
	void kingdomDefaultsMatchTheRecord() throws ReflectiveOperationException {
		assertFieldsMatchRecord(new CivConfigModel(), KingdomSettings.defaults());
	}

	@Test
	void reputationDefaultsMatchSpecStart() {
		CivConfigModel.Reputation reputation = new CivConfigModel().reputation;
		ReputationAmounts amounts = new ReputationAmounts(
			reputation.trade,
			reputation.golemRepair,
			reputation.surfaceMobKill,
			reputation.hurtVillager,
			reputation.killVillager,
			reputation.killGolem,
			reputation.takeFromContainer);
		assertEquals(10, amounts.amount(ReputationEvent.TRADE));
		assertEquals(7, amounts.amount(ReputationEvent.GOLEM_REPAIR));
		assertEquals(10, amounts.amount(ReputationEvent.SURFACE_MOB_KILL));
		assertEquals(-10, amounts.amount(ReputationEvent.HURT_VILLAGER));
		assertEquals(-50, amounts.amount(ReputationEvent.KILL_VILLAGER));
		assertEquals(-30, amounts.amount(ReputationEvent.KILL_GOLEM));
		assertEquals(-5, amounts.amount(ReputationEvent.TAKE_FROM_CONTAINER));
	}

	@Test
	void everyEventReadsItsOwnValue() {
		ReputationAmounts amounts = new ReputationAmounts(1, 2, 3, 4, 5, 6, 7);
		assertEquals(1, amounts.amount(ReputationEvent.TRADE));
		assertEquals(2, amounts.amount(ReputationEvent.GOLEM_REPAIR));
		assertEquals(3, amounts.amount(ReputationEvent.SURFACE_MOB_KILL));
		assertEquals(4, amounts.amount(ReputationEvent.HURT_VILLAGER));
		assertEquals(5, amounts.amount(ReputationEvent.KILL_VILLAGER));
		assertEquals(6, amounts.amount(ReputationEvent.KILL_GOLEM));
		assertEquals(7, amounts.amount(ReputationEvent.TAKE_FROM_CONTAINER));
	}
}
