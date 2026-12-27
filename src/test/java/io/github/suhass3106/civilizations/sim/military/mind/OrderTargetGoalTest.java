package io.github.suhass3106.civilizations.sim.military.mind;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.OrderTarget;
import io.github.suhass3106.civilizations.sim.military.OrderTargets;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.SquadReport;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class OrderTargetGoalTest {
	private static final double NEAR = 4;
	private static final PlayerRef PLAYER = new PlayerRef(new UUID(0, 9));
	private static final Vec3d PLAYER_PLACE = new Vec3d(0, 0, 70);
	private static final SquadGround OPEN = new SquadGround() {
		@Override
		public boolean canStand(Vec3d place) {
			return true;
		}

		@Override
		public boolean narrow(Vec3d place) {
			return false;
		}

		@Override
		public double height(Vec3d place) {
			return 0;
		}
	};

	private final CivWorldState state = new CivWorldState();
	private Army army;
	private Squad squad;

	@BeforeEach
	void squadAtTheOrigin() {
		army = Armies.create(state, 1, "First");
		squad = squadAt(new Vec3d(0, 0, 0), 1);
	}

	private Squad squadAt(Vec3d place, int citizen) {
		Squad created = Armies.addSquad(state, army, "civilizations:swordsman", place);
		Soldier soldier = new Soldier(new SoldierId(1, citizen), "civilizations:swordsman");
		soldier.position = place;
		created.members.add(soldier);
		return created;
	}

	private void assertGoesTo(OrderTarget target, Vec3d place) {
		squad.order = Order.of(Order.MOVE, target, Order.Giver.NOBODY, 0);
		SquadMind mind = new SquadMind(new EnemyClaims(), new Vec3d(0, 0, -60));
		mind.goal(OrderTargets.position(state, target,
			player -> player.equals(PLAYER) ? Optional.of(PLAYER_PLACE) : Optional.empty()));
		SquadPlan plan = mind.plan(squad, new KnownEnemies(), OPEN, 0);
		Vec3d wanted = plan.places().get(squad.members.getFirst().id);
		assertTrue(wanted.subtract(place).horizontalLength() <= NEAR, target + " gives " + wanted);
		assertEquals(SquadReport.State.MOVING, squad.report.state());
	}

	@Test
	void squadGoesToADifferentSquad() {
		Squad friend = squadAt(new Vec3d(30, 0, 40), 2);
		assertGoesTo(new OrderTarget.SquadTarget(friend.id), new Vec3d(30, 0, 40));
	}

	@Test
	void squadFollowsItsCraftThatAPlayerSteersAway() {
		Craft ram = new Craft(5, "Ram", "civilizations:ram", 1, CraftMotion.at(new Vec3d(5, 0, 0), 0));
		state.military.crafts.add(ram);
		squad.crafts.add(ram.id);
		assertEquals(Optional.empty(), OrderTargets.steeredCraft(state, squad));
		ram.motion = CraftMotion.at(new Vec3d(20, 0, 0), 0);
		assertEquals(Optional.of(new Vec3d(20, 0, 0)), OrderTargets.steeredCraft(state, squad));
	}

	@Test
	void squadGoesToACraft() {
		state.military.crafts.add(new Craft(5, "Ram", "civilizations:ram", 1, CraftMotion.at(new Vec3d(-50, 0, 10), 0)));
		assertGoesTo(new OrderTarget.CraftTarget(5), new Vec3d(-50, 0, 10));
	}

	@Test
	void squadGoesToASettlementAndToItsStructure() {
		Village village = new Village(1, "Town", new Pos(100, 0, 200), 1L);
		village.buildings.add(new Building(7, Building.TOWN_HALL, 1, new Pos(110, 0, 260), 0, Set.of(), 0, 0));
		state.villages.add(village);
		assertGoesTo(new OrderTarget.Settlement(1), new Vec3d(100, 0, 200));
		assertGoesTo(new OrderTarget.Structure(1, 7), new Vec3d(110, 0, 260));
	}

	@Test
	void squadGoesToAPlayer() {
		assertGoesTo(new OrderTarget.PlayerTarget(PLAYER), PLAYER_PLACE);
	}
}
