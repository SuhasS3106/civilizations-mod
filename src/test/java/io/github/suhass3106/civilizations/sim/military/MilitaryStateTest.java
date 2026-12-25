package io.github.suhass3106.civilizations.sim.military;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.military.craft.CraftCapture;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;
import org.junit.jupiter.api.Test;

class MilitaryStateTest {
	private static final SoldierId OTHER = new SoldierId(8, 9);

	private static <T> void changes(T original, UnaryOperator<T> copy, List<Consumer<T>> changes) {
		assertEquals(original, copy.apply(original));
		assertEquals(original.hashCode(), copy.apply(original).hashCode());
		for (int i = 0; i < changes.size(); i++) {
			T before = copy.apply(original);
			T changed = copy.apply(original);
			changes.get(i).accept(changed);
			assertNotEquals(original, changed, "change " + i);
			assertEquals(before, original, "the original after change " + i);
		}
	}

	private static MilitaryState full() {
		ArmyScene scene = new ArmyScene();
		Kingdom first = scene.kingdom("Arden", 6);
		Kingdom second = scene.kingdom("Brenn", 6);
		scene.squad(first, 5);
		scene.squad(second, 5);
		MilitaryState military = scene.state.military;
		military.crafts.add(new Craft(military.newId(), "Ram", "test:ram", first.id, CraftMotion.at(ArmyScene.PLACE, 90)));
		military.battles.add(new Battle(military.newId(), new BattleSide(List.of(military.armies.get(0).id), List.of()),
			new BattleSide(List.of(military.armies.get(1).id), List.of(3)), ArmyScene.PLACE, 40, 7));
		return military;
	}

	@Test
	void copyIsEqualAndIndependent() {
		changes(full(), MilitaryState::copy, List.of(
			m -> m.lastId++,
			m -> m.armies.removeFirst(),
			m -> m.armies.getFirst().squads.getFirst().members.getFirst().healthPart = 0.5,
			m -> m.crafts.getFirst().fuel = 3,
			m -> m.battles.getFirst().near = true,
			m -> m.alarms.add(2)));
	}

	@Test
	void copyOfAnArmyIsEqualAndIndependent() {
		changes(full().armies.getFirst(), Army::copy, List.of(
			a -> a.name = "Other",
			a -> a.homeVillageId = 4,
			a -> a.general = OTHER,
			a -> a.squads.getFirst().morale = 3,
			a -> a.strategyId = "siege",
			a -> a.supplyDays = 0.5,
			a -> a.garrison = true));
	}

	@Test
	void copyOfASquadIsEqualAndIndependent() {
		changes(full().armies.getFirst().squads.getFirst(), Squad::copy, new ArrayList<>(List.of(
			s -> s.unitId = "test:other",
			s -> s.members.removeLast(),
			s -> s.crafts.add(2),
			s -> s.leader = OTHER,
			s -> s.order = Order.hold(Vec3d.ZERO),
			s -> s.report = SquadReport.cannot("no_path"),
			s -> s.morale = 1,
			s -> s.fatigue = 1,
			s -> s.formation = "line",
			s -> s.strict = true,
			s -> s.inactive = true)));
	}

	@Test
	void copyOfASoldierIsEqualAndIndependent() {
		changes(full().armies.getFirst().squads.getFirst().members.getFirst(), Soldier::copy, new ArrayList<>(List.of(
			s -> s.unitId = "test:other",
			s -> s.healthPart = 0.1,
			s -> s.position = Vec3d.UP,
			s -> s.experience = 2,
			s -> s.state = SoldierState.TRAPPED,
			s -> s.ammunition = 4,
			s -> s.protectionTicks = 5,
			s -> s.lastDamage = 6,
			s -> s.attackCooldown = 7)));
	}

	@Test
	void copyOfACraftIsEqualAndIndependent() {
		changes(full().crafts.getFirst(), Craft::copy, new ArrayList<>(List.of(
			c -> c.name = "Other",
			c -> c.kingdomId = 7,
			c -> c.motion = CraftMotion.at(Vec3d.ZERO, 0),
			c -> c.partHealth.put("engine", 0.5),
			c -> c.fuel = 1,
			c -> c.lightAmmunition = 1,
			c -> c.heavyAmmunition = 1,
			c -> c.crew.put("driver", OTHER),
			c -> c.homeVillageId = 1,
			c -> c.care = c.care.better(-0.5),
			c -> c.capture = new CraftCapture(2, 40))));
	}

	@Test
	void copyOfABattleIsEqualAndIndependent() {
		changes(full().battles.getFirst(), Battle::copy, List.of(
			b -> b.near = true,
			b -> b.sides.set(0, new BattleSide(List.of(5), List.of()))));
	}
}
