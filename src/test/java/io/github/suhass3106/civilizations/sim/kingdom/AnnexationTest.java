package io.github.suhass3106.civilizations.sim.kingdom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.military.Wars;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AnnexationTest {
	private static final Pos CENTRE = new Pos(0, 64, 0);
	private static final PlayerRef RULER = new PlayerRef(new UUID(0, 1));
	private static final PlayerRef OTHER = new PlayerRef(new UUID(0, 2));

	private static Village village(CivWorldState state, Kingdom k, long treasury) {
		Village v = new Village(Kingdoms.nextVillageId(state), "V", CENTRE, 1);
		v.treasury.deposit(treasury);
		state.villages.add(v);
		Kingdoms.addVillage(state, k, v);
		return v;
	}

	private static Kingdom ruledKingdom(CivWorldState state, PlayerRef ruler, long capitalTreasury) {
		Kingdom k = Kingdoms.create(state, "Mine", 0);
		k.rulers.add(ruler);
		village(state, k, capitalTreasury);
		return k;
	}

	private static Kingdom npcKingdom(CivWorldState state, int villages) {
		Kingdom k = Kingdoms.create(state, "Target", 0);
		for (int i = 0; i < villages; i++) {
			village(state, k, 0);
		}
		return k;
	}

	private static AnnexRefusal refusal(AnnexResult result) {
		return assertInstanceOf(AnnexResult.Refused.class, result).reason();
	}

	@Test
	void noKingdomRefuses() {
		CivWorldState state = new CivWorldState();
		Kingdom target = npcKingdom(state, 1);
		assertEquals(AnnexRefusal.NO_KINGDOM, refusal(Annexation.annex(state, RULER, target)));
	}

	@Test
	void playerRuledTargetRefuses() {
		CivWorldState state = new CivWorldState();
		ruledKingdom(state, RULER, 1000);
		Kingdom target = npcKingdom(state, 1);
		target.rulers.add(OTHER);
		assertEquals(AnnexRefusal.PLAYER_RULED, refusal(Annexation.annex(state, RULER, target)));
	}

	@Test
	void annexationIsRefusedInAWar() {
		CivWorldState state = new CivWorldState();
		Kingdom mine = ruledKingdom(state, RULER, 1000);
		Kingdom target = npcKingdom(state, 1);
		Wars.declare(state, target, mine, "land", 0);
		assertEquals(AnnexRefusal.WAR, refusal(Annexation.annex(state, RULER, target)));
	}

	@Test
	void annexationIsRefusedWhenHostile() {
		CivWorldState state = new CivWorldState();
		Kingdom mine = ruledKingdom(state, RULER, 1000);
		Kingdom target = npcKingdom(state, 1);
		mine.relations.put(target.id, Relations.HOSTILE_AT);
		assertEquals(AnnexRefusal.HOSTILE, refusal(Annexation.annex(state, RULER, target)));
	}

	@Test
	void lowReputationRefuses() {
		CivWorldState state = new CivWorldState();
		ruledKingdom(state, RULER, 1000);
		Kingdom target = npcKingdom(state, 1);
		target.reputation.put(RULER, -1);
		assertEquals(AnnexRefusal.LOW_REPUTATION, refusal(Annexation.annex(state, RULER, target)));
	}

	@Test
	void tooPoorRefuses() {
		CivWorldState state = new CivWorldState();
		ruledKingdom(state, RULER, 399);
		Kingdom target = npcKingdom(state, 2);
		assertEquals(AnnexRefusal.TOO_POOR, refusal(Annexation.annex(state, RULER, target)));
	}

	@Test
	void emptyTargetRefuses() {
		CivWorldState state = new CivWorldState();
		ruledKingdom(state, RULER, 1000);
		Kingdom target = npcKingdom(state, 0);
		assertEquals(AnnexRefusal.WRONG_PLACE, refusal(Annexation.annex(state, RULER, target)));
	}

	@Test
	void allSettlementsJoinAndTheOldKingdomGoes() {
		CivWorldState state = new CivWorldState();
		Kingdom mine = ruledKingdom(state, RULER, 1000);
		Kingdom target = npcKingdom(state, 2);
		int[] joining = target.villageIds.stream().mapToInt(Integer::intValue).toArray();
		Annexation.annex(state, RULER, target);
		for (int id : joining) {
			assertTrue(mine.villageIds.contains(id));
		}
		assertFalse(state.kingdoms.contains(target));
	}

	@Test
	void annexedCellIsNotFoundedAgain() {
		CivWorldState state = new CivWorldState();
		Kingdom mine = ruledKingdom(state, RULER, 1000);
		Kingdom target = npcKingdom(state, 1);
		target.siteCell = "cell-7";
		Annexation.annex(state, RULER, target);
		assertTrue(mine.heldCells.contains("cell-7"));
	}

	@Test
	void paymentGoesToTheNewSettlements() {
		CivWorldState state = new CivWorldState();
		Kingdom mine = ruledKingdom(state, RULER, 1000);
		Kingdom target = npcKingdom(state, 2);
		Annexation.annex(state, RULER, target);
		long total = mine.villageIds.stream().mapToLong(id -> balance(state, id)).sum();
		assertEquals(1000, total);
		assertEquals(600, balance(state, mine.capitalId));
	}

	private static long balance(CivWorldState state, int id) {
		return state.villages.stream().filter(v -> v.id == id).findFirst().orElseThrow().treasury.balance();
	}

	@Test
	void eachAnnexationCostsMoreRelation() {
		CivWorldState state = new CivWorldState();
		Kingdom mine = ruledKingdom(state, RULER, 100000);
		Kingdom watcher = npcKingdom(state, 1);
		watcher.lastContact.put(RULER, 0L);
		Kingdom first = npcKingdom(state, 1);
		Kingdom second = npcKingdom(state, 1);
		Annexation.annex(state, RULER, first);
		assertEquals(Annexation.FIRST_EVENT, watcher.relationEvents.get(mine.id).get("annexation"));
		Annexation.annex(state, RULER, second);
		assertEquals(Annexation.FIRST_EVENT * 3, watcher.relationEvents.get(mine.id).get("annexation"));
	}

	@Test
	void danglingVillageIdsRefuseWithoutWithdrawingAndDeadCitizensDoNotCount() {
		CivWorldState state = new CivWorldState();
		Kingdom mine = ruledKingdom(state, RULER, 1000);
		Kingdom dangling = npcKingdom(state, 0);
		dangling.villageIds.add(999);
		assertEquals(AnnexRefusal.WRONG_PLACE, refusal(Annexation.annex(state, RULER, dangling)));
		assertEquals(1000, balance(state, mine.capitalId));

		Kingdom live = npcKingdom(state, 1);
		Village targetVillage = state.villages.stream().filter(v -> v.id == live.villageIds.get(0)).findFirst().orElseThrow();
		Citizen dead = new Citizen(targetVillage.newId(), "Ghost", false, false);
		dead.dead = true;
		targetVillage.citizens.add(dead);
		targetVillage.citizens.add(new Citizen(targetVillage.newId(), "Alive", false, false));
		live.villageIds.add(888);
		assertEquals(Annexation.PER_SETTLEMENT + Annexation.PER_CITIZEN, Annexation.price(state, live));
	}
}
