package io.github.suhass3106.civilizations.sim.kingdom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.persist.StateCodecs;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Time;
import io.github.suhass3106.civilizations.sim.Village;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class KingdomsTest {
	private final CivWorldState state = new CivWorldState();
	private final PlayerRef player = new PlayerRef(new UUID(0, 1));

	private Village village(int id) {
		Village v = new Village(id, "V" + id, new Pos(id * 1000, 64, 0), id);
		state.villages.add(v);
		return v;
	}

	@Test
	void villageBelongsToOneKingdom() {
		Village v = village(1);
		Village stays = village(2);
		Kingdom old = Kingdoms.create(state, "Arden", 1);
		Kingdom next = Kingdoms.create(state, "Brand", 2);
		Kingdoms.addVillage(state, old, v);
		Kingdoms.addVillage(state, old, stays);
		Kingdoms.addVillage(state, next, v);
		assertEquals(List.of(2), old.villageIds);
		assertEquals(List.of(1), next.villageIds);
		assertSame(next, Kingdoms.of(state, 1).orElseThrow());
	}

	@Test
	void addingAVillageTwiceListsItOnce() {
		Village v = village(1);
		Kingdom kingdom = Kingdoms.create(state, "Arden", 1);
		Kingdoms.addVillage(state, kingdom, v);
		Kingdoms.addVillage(state, kingdom, v);
		assertEquals(List.of(1), kingdom.villageIds);
	}

	@Test
	void theFirstVillageIsTheCapitalUntilItLeaves() {
		Kingdom kingdom = Kingdoms.create(state, "Arden", 1);
		Village first = village(1);
		Kingdoms.addVillage(state, kingdom, first);
		Kingdoms.addVillage(state, kingdom, village(2));
		kingdom.npcKingId = 5;
		assertEquals(1, kingdom.capitalId);
		Kingdoms.addVillage(state, Kingdoms.create(state, "Brand", 2), first);
		assertEquals(2, kingdom.capitalId);
		assertEquals(null, kingdom.npcKingId);
	}

	@Test
	void kingdomsGetTheirOwnIds() {
		Kingdom first = Kingdoms.create(state, "Arden", 1);
		Kingdom second = Kingdoms.create(state, "Brand", 2);
		assertTrue(first.id != second.id);
		assertSame(second, Kingdoms.byId(state, second.id).orElseThrow());
		assertEquals("Brand", second.name);
		assertEquals(2, second.colour);
		assertEquals(Optional.empty(), Kingdoms.byId(state, 99));
	}

	@Test
	void npcVillageRunsInTheSimulation() {
		Village v = village(1);
		v.citizens.add(new Citizen(v.newId(), "Idle", false, false));
		v.buildings.add(new Building(v.newId(), Building.HOUSE, 1, new Pos(5, 64, 5), 0, Set.of(), 1, 0));
		Kingdoms.addVillage(state, Kingdoms.create(state, "Arden", 1), v);
		new Simulation(SimConfig.defaults()).advance(state, Time.DAY);
		assertTrue(v.ledger.getLast().taxes() > 0);
	}

	@Test
	void npcVillageIsNotRuledByAPlayer() {
		Village v = village(1);
		assertFalse(Kingdoms.playerRules(state, v));
		Kingdom kingdom = Kingdoms.create(state, "Arden", 1);
		Kingdoms.addVillage(state, kingdom, v);
		assertFalse(Kingdoms.playerRules(state, v));
		assertEquals(Optional.empty(), Kingdoms.ruledBy(state, player));
		kingdom.rulers.add(player);
		assertTrue(Kingdoms.playerRules(state, v));
		assertSame(kingdom, Kingdoms.ruledBy(state, player).orElseThrow());
	}

	@Test
	void kingdomCopyPreservesAllFields() {
		Kingdom original = new Kingdom(7);
		original.rulers.add(player);
		original.villageIds.add(11);
		original.name = "Sol";
		original.colour = 0x123456;
		original.npcKingId = 4;
		original.capitalId = 11;
		original.crownedDay = 15L;
		original.siteCell = "1:2";
		original.reputation.put(player, 25);
		original.lastContact.put(player, 9L);
		original.heroes.add(player);
		original.exiles.add(player);
		original.personality = Personality.AGGRESSIVE;
		original.lastFlagDay = 12L;
		original.heldCells.add("3:4");
		original.unrestDays = 5;
		original.pendingNotices.add("notice");
		original.relations.put(2, 40);

		Kingdom copy = original.copy();
		assertTrue(original.sameContent(copy));
		copy.heldCells.add("9:9");
		copy.pendingNotices.add("other");
		assertFalse(original.heldCells.contains("9:9"));
		assertEquals(1, original.pendingNotices.size());
	}

	@Test
	void theIdOfARemovedVillageIsNotUsedAgain() {
		Village old = village(12);
		Kingdoms.removeVillage(state, old);
		assertEquals(13, Kingdoms.nextVillageId(state));
		assertEquals(14, Kingdoms.nextVillageId(state));
	}

	@Test
	void theIdOfARemovedKingdomIsNotUsedAgain() {
		Kingdom old = Kingdoms.create(state, "Arden", 1);
		Kingdoms.remove(state, old);
		assertEquals(old.id + 1, Kingdoms.create(state, "Brand", 2).id);
	}

	@Test
	void theLastIdsAreSaved() {
		Kingdoms.create(state, "Arden", 1);
		Kingdoms.removeVillage(state, village(12));
		var saved = StateCodecs.STATE.encodeStart(JsonOps.INSTANCE, state).getOrThrow();
		assertEquals(state, StateCodecs.STATE.parse(JsonOps.INSTANCE, saved).getOrThrow());
		saved.getAsJsonObject().remove("last_village_id");
		saved.getAsJsonObject().remove("last_kingdom_id");
		CivWorldState old = StateCodecs.STATE.parse(JsonOps.INSTANCE, saved).getOrThrow();
		assertEquals(2, Kingdoms.create(old, "Brand", 2).id);
		assertEquals(1, Kingdoms.nextVillageId(old));
	}
}
