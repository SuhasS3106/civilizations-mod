package io.github.suhass3106.civilizations.sim.military.march;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.economy.Link;
import io.github.suhass3106.civilizations.sim.economy.LinkKind;
import io.github.suhass3106.civilizations.sim.economy.LinkState;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SupplyTest {
	private static final MilitaryCatalog CATALOG = TestCatalogs.real();
	private static final long DAY = Simulation.DAY_TICKS;
	private static final double FAR = 50_000;

	private final ArmyScene scene = new ArmyScene();
	private final CivWorldState state = scene.state;
	private final Kingdom arden = scene.kingdom("Arden", 30);
	private final Squad squad = scene.squad(arden, 10);
	private final Army army = state.military.armies.getFirst();

	private void putArmy(double x) {
		squad.members.forEach(soldier -> soldier.position = new Vec3d(x, 64, 0));
	}

	private void hungryDays(int days) {
		for (int i = 0; i < days * 10; i++) {
			Supply.step(state, CATALOG, DAY / 10);
		}
	}

	@Test
	void armyNearItsSettlementHasSupply() {
		Village home = scene.capital(arden);
		home.food = 100;
		putArmy(home.centre.x());
		hungryDays(5);
		assertEquals(0, army.hungryTicks);
		assertEquals(10, squad.members.size());
	}

	private Craft wagon() {
		Craft wagon = new Craft(900, "Wagon", "civilizations:supply_wagon", arden.id,
			CraftMotion.at(new Vec3d(FAR, 64, 0), 0));
		wagon.crew.put("driver", squad.members.getFirst().id);
		state.military.crafts.add(wagon);
		return wagon;
	}

	@Test
	void aWagonFeedsTheArmyLonger() {
		wagon();
		Village home = scene.capital(arden);
		home.food = 100;
		putArmy(home.centre.x());
		hungryDays(1);
		assertEquals(13, army.supplyDays, 1e-9);
		putArmy(FAR);
		hungryDays(12);
		assertEquals(0, army.hungryTicks);
		hungryDays(2);
		assertTrue(army.hungryTicks > 0);
	}

	@Test
	void aLostWagonTakesItsFoodWithIt() {
		Craft wagon = wagon();
		army.supplyDays = 13;
		putArmy(FAR);
		state.military.crafts.remove(wagon);
		hungryDays(2);
		assertTrue(army.hungryTicks > 0);
	}

	@Test
	void oneDayWithoutSupplySlowsTheArmy() {
		putArmy(FAR);
		hungryDays(2);
		assertTrue(army.hungryTicks > 0);
		army.march = March.straight(new Vec3d(FAR, 64, 0), new Vec3d(FAR + 1000, 64, 0), 1);
		Marches.advance(state, CATALOG, 100);
		assertEquals(10, army.march.done(), 1e-6);
	}

	@Test
	void threeDaysWithoutSupplyCauseDesertion() {
		putArmy(FAR);
		hungryDays(3);
		assertEquals(10, squad.members.size());
		hungryDays(2);
		assertTrue(squad.members.size() < 10);
	}

	@Test
	void cutLinkStopsTheSupply() {
		Village near = scene.capital(arden);
		Village depot = scene.village(arden, 10);
		depot.food = 100;
		near.food = 0;
		depot.buildings.add(new Building(1, Supply.DEPOT, 1, depot.centre, 0, Set.of(), 0, 0));
		Link link = new Link(near.id, depot.id, LinkKind.ROAD, LinkState.WORKING, 1000);
		state.links.add(link);
		near.buildRadius = 80;
		squad.members.forEach(s -> s.position = new Vec3d(near.centre.x(), 64, near.centre.z()));
		assertEquals(depot, Supply.source(state, army).orElseThrow());
		link.state = LinkState.BROKEN;
		assertTrue(Supply.source(state, army).isEmpty());
	}

	@Test
	void armyArrivesAndHolds() {
		putArmy(FAR);
		Marches.start(state, army.id, March.straight(new Vec3d(FAR, 64, 0), new Vec3d(FAR + 100, 64, 0), 1),
			Order.Giver.NOBODY);
		assertEquals(Order.MOVE, squad.order.type());
		Marches.advance(state, CATALOG, 1000);
		assertNull(army.march);
		assertEquals(Order.HOLD, squad.order.type());
		assertEquals(FAR + 100, squad.members.getFirst().position.x(), 2);
	}
}
