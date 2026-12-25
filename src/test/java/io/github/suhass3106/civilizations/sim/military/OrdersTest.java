package io.github.suhass3106.civilizations.sim.military;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.military.Order.Giver;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OrdersTest {
	private static final MilitaryCatalog CATALOG = TestCatalogs.real();
	private static final PlayerRef RULER = new PlayerRef(new UUID(1, 0));
	private static final PlayerRef GENERAL = new PlayerRef(new UUID(2, 0));
	private static final PlayerRef CAPTAIN = new PlayerRef(new UUID(3, 0));
	private static final PlayerRef MEMBER = new PlayerRef(new UUID(4, 0));
	private static final PlayerRef STRANGER = new PlayerRef(new UUID(5, 0));

	private final ArmyScene scene = new ArmyScene();
	private final Kingdom arden = scene.kingdom("Arden", 24);
	private final Kingdom brenn = scene.kingdom("Brenn", 6);
	private final Squad first = scene.squad(arden, 8);
	private final Squad second = scene.squad(arden, 8);

	OrdersTest() {
		arden.rulers.add(RULER);
		brenn.rulers.add(STRANGER);
		appoint(GENERAL, Role.GENERAL, Optional.empty());
		appoint(CAPTAIN, Role.CAPTAIN, Armies.ofSquad(scene.state, first.id).map(a -> a.id));
		appoint(MEMBER, Role.MEMBER, Optional.empty());
	}

	private void appoint(PlayerRef player, Role role, Optional<Integer> army) {
		Roles.appoint(scene.state, new Appointment(arden.id, player, role, army));
	}

	private Orders.Result give(PlayerRef player, Squad squad, String type, long tick) {
		Kingdom own = Roles.kingdomOf(scene.state, player).orElseThrow();
		return give(Orders.giver(scene.state, own.id, player), squad, type, tick);
	}

	private Orders.Result give(Giver giver, Squad squad, String type, long tick) {
		return Orders.give(scene.state, CATALOG, giver, squad.id,
			Order.of(type, new OrderTarget.Place(ArmyScene.PLACE), Giver.NOBODY, tick));
	}

	private static void refused(String reason, Orders.Result result) {
		assertEquals(new Orders.Refused(reason), result);
	}

	private static void accepted(Orders.Result result) {
		assertInstanceOf(Orders.Accepted.class, result);
	}

	private Optional<String> refusal(PlayerRef giver, PlayerRef player, Squad squad) {
		return Roles.refusal(scene.state, arden.id, giver, player,
			Armies.ofSquad(scene.state, squad.id).map(army -> army.id));
	}

	@Test
	void onlyTheRulerGivesRoles() {
		PlayerRef newcomer = new PlayerRef(new UUID(6, 0));
		assertEquals(Optional.empty(), refusal(RULER, newcomer, first));
		assertEquals(Optional.empty(), refusal(RULER, MEMBER, first));
		assertEquals(Optional.of(Roles.NOT_THE_RULER), refusal(GENERAL, newcomer, first));
		assertEquals(Optional.of(Roles.IS_A_RULER), refusal(RULER, RULER, first));
		assertEquals(Optional.of(Roles.IS_A_RULER), refusal(RULER, STRANGER, first));
	}

	@Test
	void roleNeedsAnOwnArmyAndAPlayerWithoutAnotherKingdom() {
		PlayerRef newcomer = new PlayerRef(new UUID(6, 0));
		assertEquals(Optional.of(Roles.NO_ARMY), refusal(RULER, newcomer, scene.squad(brenn, 2)));
		Roles.appoint(scene.state, new Appointment(brenn.id, newcomer, Role.MEMBER, Optional.empty()));
		assertEquals(Optional.of(Roles.SERVES_ANOTHER_KINGDOM), refusal(RULER, newcomer, first));
		Roles.dismiss(scene.state, newcomer);
		assertEquals(Optional.empty(), refusal(RULER, newcomer, first));
	}

	@Test
	void memberCannotOrderASquad() {
		refused(Orders.NO_RIGHT, give(MEMBER, first, "move", 1));
		assertEquals(Order.HOLD, first.order.type());
	}

	@Test
	void captainOrdersOnlyTheirArmy() {
		accepted(give(CAPTAIN, first, "move", 1));
		assertEquals(Role.CAPTAIN, first.order.giver().role());
		refused(Orders.NO_RIGHT, give(CAPTAIN, second, "move", 1));
	}

	@Test
	void captainOfADisbandedArmyBecomesAMember() {
		Armies.disband(scene.state, Armies.ofSquad(scene.state, first.id).orElseThrow().id);
		assertEquals(Role.MEMBER, Roles.of(scene.state, arden.id, CAPTAIN));
	}

	@Test
	void higherRoleWinsInTheSameTick() {
		accepted(give(GENERAL, first, "move", 5));
		refused(Orders.HIGHER_ROLE, give(CAPTAIN, first, "retreat", 5));
		accepted(give(RULER, first, "attack", 5));
		assertEquals("attack", first.order.type());
		accepted(give(CAPTAIN, first, "retreat", 6));
	}

	@Test
	void newestOrderWinsForTheSameRole() {
		accepted(give(RULER, first, "move", 5));
		accepted(give(RULER, first, "retreat", 5));
		assertEquals("retreat", first.order.type());
	}

	@Test
	void brokenSquadRefusesOrders() {
		first.members.forEach(m -> m.state = SoldierState.BROKEN);
		refused(Orders.BROKEN, give(RULER, first, "move", 1));
		first.members.getFirst().state = SoldierState.READY;
		accepted(give(RULER, first, "move", 1));
	}

	@Test
	void playerOfAnotherKingdomIsRefused() {
		refused(Orders.OTHER_KINGDOM, give(STRANGER, first, "move", 1));
		refused(Orders.NO_RIGHT, give(new Giver(arden.id, Optional.of(STRANGER), Role.RULER), first, "move", 1));
	}

	@Test
	void orderOutsideTheOrderSetIsRefusedWithAReason() {
		refused(Orders.NOT_IN_ORDER_SET, give(RULER, first, "blockade", 1));
		refused(Orders.UNKNOWN_ORDER, give(RULER, first, "dance", 1));
		first.unitId = "othermod:knight";
		refused(Orders.NOT_IN_ORDER_SET, give(RULER, first, "move", 1));
	}

	@Test
	void orderWithTheWrongTargetIsRefused() {
		refused(Orders.WRONG_TARGET, Orders.give(scene.state, CATALOG, Giver.king(arden.id), first.id,
			Order.of("move", new OrderTarget.CraftTarget(1), Giver.NOBODY, 1)));
	}

	@Test
	void kingOrdersTheirOwnSquads() {
		accepted(give(Giver.king(arden.id), first, "move", 1));
		refused(Orders.OTHER_KINGDOM, give(Giver.king(brenn.id), first, "move", 1));
	}
}
