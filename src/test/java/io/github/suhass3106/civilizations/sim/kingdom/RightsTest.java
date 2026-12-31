package io.github.suhass3106.civilizations.sim.kingdom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.rail.train.RailRules;
import io.github.suhass3106.civilizations.sim.rail.train.Service;
import io.github.suhass3106.civilizations.sim.rail.train.TrainState;
import io.github.suhass3106.civilizations.sim.military.Appointment;
import io.github.suhass3106.civilizations.sim.military.Role;
import io.github.suhass3106.civilizations.sim.military.Roles;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RightsTest {
	private static PlayerRef player(int id, String name) {
		return new PlayerRef(new UUID(0, id));
	}

	@Test
	void singlePlayerHasAllRights() {
		CivWorldState state = new CivWorldState();
		Kingdom k = Kingdoms.create(state, "Solo", 0xFFFFFF);
		PlayerRef ruler = player(1, "Ada");
		k.rulers.add(ruler);
		for (Right right : Right.values()) {
			assertTrue(Rights.has(state, k.id, ruler, right));
		}
	}

	@Test
	void defaultRightsOfEachRole() {
		assertTrue(Rights.defaults(Role.RULER).containsAll(java.util.EnumSet.allOf(Right.class)));
		assertTrue(Rights.defaults(Role.GENERAL).contains(Right.ORDER_ALL));
		assertTrue(Rights.defaults(Role.GENERAL).contains(Right.RECRUIT));
		assertTrue(Rights.defaults(Role.GENERAL).contains(Right.SUPPLIES));
		assertFalse(Rights.defaults(Role.GENERAL).contains(Right.ROLES));
		assertTrue(Rights.defaults(Role.CAPTAIN).contains(Right.ORDER_OWN));
		assertTrue(Rights.defaults(Role.CAPTAIN).contains(Right.SUPPLIES));
		assertFalse(Rights.defaults(Role.CAPTAIN).contains(Right.ORDER_ALL));
		assertEquals(java.util.Set.of(Right.BUILD), Rights.defaults(Role.MEMBER));
	}

	@Test
	void aMemberDrivesATrainOnlyWithTheRight() {
		CivWorldState state = new CivWorldState();
		Kingdom k = Kingdoms.create(state, "Realm", 0xFFFFFF);
		k.villageIds.add(5);
		PlayerRef ruler = player(1, "Ada");
		PlayerRef member = player(2, "Ben");
		k.rulers.add(ruler);
		Roles.appoint(state, new Appointment(k.id, member, Role.MEMBER, Optional.empty()));
		TrainState train = new TrainState(1, 5, Service.NONE, 1, java.util.List.of());
		assertTrue(RailRules.canDrive(state, train, ruler.id()));
		assertFalse(RailRules.canDrive(state, train, member.id()));
		assertTrue(Rights.set(state, k.id, ruler, Role.MEMBER, Right.TRAINS, true));
		assertTrue(RailRules.canDrive(state, train, member.id()));
	}

	@Test
	void rulerRemovesARightAndCannotLockItselfOut() {
		CivWorldState state = new CivWorldState();
		Kingdom k = Kingdoms.create(state, "Realm", 0xFFFFFF);
		PlayerRef ruler = player(1, "Ada");
		PlayerRef general = player(2, "Ben");
		k.rulers.add(ruler);
		Roles.appoint(state, new Appointment(k.id, general, Role.GENERAL, Optional.empty()));
		assertTrue(Rights.has(state, k.id, general, Right.RECRUIT));
		assertTrue(Rights.set(state, k.id, ruler, Role.GENERAL, Right.RECRUIT, false));
		assertFalse(Rights.has(state, k.id, general, Right.RECRUIT));
		assertFalse(Rights.set(state, k.id, ruler, Role.RULER, Right.ROLES, false));
		assertFalse(Rights.set(state, k.id, ruler, Role.RULER, Right.INVITE, false));
		assertTrue(Rights.has(state, k.id, ruler, Right.ROLES));
		assertTrue(Rights.has(state, k.id, ruler, Right.INVITE));
	}

	@Test
	void memberOfOneKingdomOnlyAndLastRulerGivesCrown() {
		CivWorldState state = new CivWorldState();
		Kingdom k1 = Kingdoms.create(state, "One", 0xFFFFFF);
		Kingdom k2 = Kingdoms.create(state, "Two", 0x000000);
		PlayerRef ruler1 = player(1, "Ada");
		PlayerRef ruler2 = player(2, "Bea");
		PlayerRef captain = player(3, "Cal");
		PlayerRef general = player(4, "Dan");
		k1.rulers.add(ruler1);
		k2.rulers.add(ruler2);
		assertTrue(Members.invite(state, k1.id, ruler1, captain, 100));
		assertTrue(Members.accept(state, k1.id, captain, 200, 1000L));
		assertEquals(Members.COUNCIL, k1.governance);
		assertFalse(Members.invite(state, k2.id, ruler2, captain, 300));
		Roles.appoint(state, new Appointment(k1.id, captain, Role.CAPTAIN, Optional.empty()));
		Roles.appoint(state, new Appointment(k1.id, general, Role.GENERAL, Optional.empty()));
		assertTrue(Members.leave(state, k1.id, ruler1));
		assertEquals(java.util.List.of(general), k1.rulers);
	}

	@Test
	void eachOperationalRightCanBeGrantedAndRevoked() {
		CivWorldState state = new CivWorldState();
		Kingdom k = Kingdoms.create(state, "Check", 0xFFFFFF);
		PlayerRef ruler = player(1, "Ada");
		PlayerRef member = player(2, "Ben");
		k.rulers.add(ruler);
		Roles.appoint(state, new Appointment(k.id, member, Role.MEMBER, Optional.empty()));
		Right[] checked = {
			Right.BUILD, Right.TAXES, Right.RESEARCH, Right.TRAINS,
			Right.RECRUIT, Right.DIPLOMACY, Right.SUPPLIES
		};
		for (Right right : checked) {
			assertTrue(Rights.set(state, k.id, ruler, Role.MEMBER, right, true));
			assertTrue(Rights.has(state, k.id, member, right));
			assertTrue(Rights.set(state, k.id, ruler, Role.MEMBER, right, false));
			assertFalse(Rights.has(state, k.id, member, right));
		}
	}
}
