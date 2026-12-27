package io.github.suhass3106.civilizations.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.military.CommandTools;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords;
import io.github.suhass3106.civilizations.sim.military.Appointment;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.OrderTarget;
import io.github.suhass3106.civilizations.sim.military.Role;
import io.github.suhass3106.civilizations.sim.military.Roles;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.mind.SquadMind;
import io.github.suhass3106.civilizations.sim.military.news.PlayerPlaces;
import io.github.suhass3106.civilizations.sim.military.type.LoadedCatalog;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.ui.view.ArmyViews;
import io.github.suhass3106.civilizations.ui.view.OrderSlots;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OrderSlotsTest {
	@Test
	void mixedTypesUseOnlyFiveSlots() {
		List<String> archer = OrderSlots.slotsFor(List.of("volley", "skirmish"));
		List<String> cavalry = OrderSlots.slotsFor(List.of("charge"));
		assertEquals(9, archer.size());
		assertEquals("volley", archer.get(5));
		List<String> mixed = OrderSlots.activeSlots(List.of(archer, cavalry),
			List.of("civilizations:archer", "civilizations:cavalry"));
		assertEquals(Order.MOVE, mixed.get(0));
		assertEquals("follow", mixed.get(4));
		assertEquals("", mixed.get(5));
		assertEquals("", mixed.get(8));
	}

	@Test
	void selectionPruningWheelGroupsAndLostTargetFallback() {
		OrderSlots.Selection sel = new OrderSlots.Selection();
		sel.select(List.of(1, 2, 3));
		sel.prune(Set.of(1, 3));
		assertEquals(List.of(1, 3), sel.squadIds());
		for (int g = 0; g < OrderSlots.MAX_GROUPS; g++) {
			assertTrue(sel.assignGroup(g, List.of(1)));
		}
		assertFalse(sel.assignGroup(OrderSlots.MAX_GROUPS, List.of(1)));
		assertEquals(OrderSlots.MAX_GROUPS, sel.groupCount());
		assertEquals(Optional.of(20), sel.wheel(List.of(10, 20, 30), 1));
		sel.setTarget(99, new Vec3d(50, 64, 50));
		assertEquals(Optional.of(new Vec3d(60, 64, 60)), sel.resolveTarget(Map.of(99, new Vec3d(60, 64, 60))));
		assertEquals(Optional.of(new Vec3d(60, 64, 60)), sel.resolveTarget(Map.of()));
	}

	@Test
	void fieldRangeRaisedMapAndEraTools() {
		assertTrue(OrderSlots.isFieldOrderAvailable(0, 500, 100));
		assertFalse(OrderSlots.isFieldOrderAvailable(2, 150, 100));
		assertTrue(OrderSlots.isFieldOrderAvailable(2, 80, 100));
		OrderSlots.Selection sel = new OrderSlots.Selection();
		sel.select(List.of(5));
		OrderSlots.RaisedMapState map = new OrderSlots.RaisedMapState(sel);
		map.toggle();
		assertTrue(map.isOpen());
		map.onDamage();
		assertFalse(map.isOpen());
		assertEquals(List.of(5), map.selection().squadIds());
		map.toggle();
		map.onOpenScreen();
		assertFalse(map.isOpen());
		assertEquals("horn", CommandTools.toolForEra("medieval"));
		assertEquals("field_telephone", CommandTools.toolForEra("industrial"));
		assertEquals("radio", CommandTools.toolForEra("modern"));
		assertEquals("data_link", CommandTools.toolForEra("future"));
	}

	@Test
	void oldestReportEvictedAfterTwentyAndArmyViewsRespectsRoles() {
		CivWorldState state = new CivWorldState();
		Kingdom k = Kingdoms.create(state, "Realm", 0xFFFFFF);
		PlayerRef ruler = new PlayerRef(new UUID(0, 1));
		PlayerRef captain = new PlayerRef(new UUID(0, 2));
		PlayerRef member = new PlayerRef(new UUID(0, 3));
		k.rulers.add(ruler);
		Army a1 = Armies.create(state, k.id, "First");
		Army a2 = Armies.create(state, k.id, "Second");
		Roles.appoint(state, new Appointment(k.id, captain, Role.CAPTAIN, Optional.of(a1.id)));
		Roles.appoint(state, new Appointment(k.id, member, Role.MEMBER, Optional.empty()));
		for (int i = 1; i <= 25; i++) {
			state.military.records.addReport(new WarRecords.SavedReport(i, k.id, i * 100L, "win", 0, 5, 10, "Brenn"));
		}
		assertEquals(WarRecords.MAX_SAVED_REPORTS, state.military.records.savedReports.size());
		assertEquals(6, state.military.records.savedReports.getFirst().id());

		assertEquals(15, ArmyViews.roundSize(14));
		ArmyViews.ArmiesPart capView = ArmyViews.of(state, LoadedCatalog.EMPTY, k, captain, 5000L);
		assertTrue(capView.own().stream().filter(r -> r.id() == a1.id).findFirst().orElseThrow().canOrder());
		assertFalse(capView.own().stream().filter(r -> r.id() == a2.id).findFirst().orElseThrow().canOrder());
		ArmyViews.ArmiesPart memView = ArmyViews.of(state, LoadedCatalog.EMPTY, k, member, 5000L);
		assertTrue(memView.own().stream().noneMatch(ArmyViews.ArmyRow::canOrder));
	}

	@Test
	void squadMindResolvesAllTargetTypesAndFallback() {
		CivWorldState state = new CivWorldState();
		Village v = new Village(1, "Town", new Pos(100, 64, 200), 1L);
		v.buildings.add(new Building(7, Building.TOWN_HALL, 1, new Pos(110, 64, 210), 0, Set.of(), 0, 0));
		state.villages.add(v);
		Army a = Armies.create(state, 1, "Target");
		Squad sq = Armies.addSquad(state, a, "civilizations:swordsman", new Vec3d(30, 64, 40));
		Soldier s = new Soldier(new SoldierId(1, 1), "civilizations:swordsman");
		s.position = new Vec3d(30, 64, 40);
		sq.members.add(s);
		PlayerRef p = new PlayerRef(new UUID(0, 9));
		PlayerPlaces players = ref -> ref.equals(p) ? Optional.of(new Vec3d(5, 64, 6)) : Optional.empty();
		assertEquals(Optional.of(new Vec3d(30, 64, 40)),
			SquadMind.resolveTarget(state, new OrderTarget.SquadTarget(sq.id), players, Optional.empty()));
		assertEquals(Optional.of(new Vec3d(100, 64, 200)),
			SquadMind.resolveTarget(state, new OrderTarget.Settlement(1), players, Optional.empty()));
		assertEquals(Optional.of(new Vec3d(110, 64, 210)),
			SquadMind.resolveTarget(state, new OrderTarget.Structure(1, 7), players, Optional.empty()));
		assertEquals(Optional.of(new Vec3d(5, 64, 6)),
			SquadMind.resolveTarget(state, new OrderTarget.PlayerTarget(p), players, Optional.empty()));
		assertEquals(Optional.of(new Vec3d(99, 64, 99)),
			SquadMind.resolveTarget(state, new OrderTarget.SquadTarget(999), players, Optional.of(new Vec3d(99, 64, 99))));
	}
}
