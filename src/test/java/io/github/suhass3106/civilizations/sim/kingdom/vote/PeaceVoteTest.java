package io.github.suhass3106.civilizations.sim.kingdom.vote;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.Appointment;
import io.github.suhass3106.civilizations.sim.military.Role;
import io.github.suhass3106.civilizations.sim.military.Roles;
import io.github.suhass3106.civilizations.sim.military.Wars;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PeaceVoteTest {
	private final CivWorldState state = new CivWorldState();
	private final PlayerRef ada = new PlayerRef(new UUID(0, 1));
	private final PlayerRef ben = new PlayerRef(new UUID(0, 2));
	private final Kingdom own = kingdom("Arden", 1);
	private final Kingdom enemy = kingdom("Brenn", 2);

	private Kingdom kingdom(String name, int villageId) {
		Kingdom kingdom = Kingdoms.create(state, name, villageId);
		Village capital = new Village(villageId, name, new Pos(1000 * villageId, 64, 0), villageId);
		state.villages.add(capital);
		Kingdoms.addVillage(state, kingdom, capital);
		kingdom.capitalId = villageId;
		return kingdom;
	}

	private void councilAtWar() {
		own.rulers.add(ada);
		Roles.appoint(state, new Appointment(own.id, ben, Role.MEMBER, Optional.empty()));
		Wars.declare(state, own, enemy, "test", 0);
	}

	private Vote openPeaceVote() {
		return ((Votes.Opened) Votes.open(state, own.id, ada, Vote.Subject.PEACE, enemy.id, Optional.empty(), List.of(),
			0, 0)).vote();
	}

	@Test
	void acceptedVoteOffersPeaceToTheKing() {
		councilAtWar();
		Votes.cast(state, openPeaceVote().id(), ben, Ballot.YES);
		assertEquals(1, Votes.step(state, 1, 0).size());
		assertFalse(Wars.atWar(state, own.id, enemy.id));
	}

	@Test
	void acceptedVoteSendsTheOfferToAPlayer() {
		councilAtWar();
		enemy.rulers.add(new PlayerRef(new UUID(0, 3)));
		Votes.cast(state, openPeaceVote().id(), ben, Ballot.YES);
		Votes.step(state, 1, 0);
		assertTrue(Wars.atWar(state, own.id, enemy.id));
		assertEquals(1, state.military.records.offers.size());
		assertEquals(enemy.id, state.military.records.offers.getFirst().to());
	}

	@Test
	void refusedVoteKeepsTheWar() {
		councilAtWar();
		Vote vote = openPeaceVote();
		Votes.cast(state, vote.id(), ada, Ballot.NO);
		Votes.cast(state, vote.id(), ben, Ballot.NO);
		Votes.step(state, 1, 0);
		assertTrue(Wars.atWar(state, own.id, enemy.id));
	}

	@Test
	void peaceWithoutAWarIsRefused() {
		own.rulers.add(ada);
		assertEquals(new Votes.Refused("no_war"), Votes.open(state, own.id, ada, Vote.Subject.PEACE, enemy.id,
			Optional.empty(), List.of(), 0, 0));
	}
}
