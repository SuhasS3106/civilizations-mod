package io.github.suhass3106.civilizations.sim.rail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.rail.train.Service;
import io.github.suhass3106.civilizations.sim.rail.train.TrainState;
import io.github.suhass3106.civilizations.sim.military.Wars;
import java.util.List;
import org.junit.jupiter.api.Test;

class SharedLineUseTest {
	private final DealScene scene = new DealScene();
	private final RailEdge edge = scene.open();

	@Test
	void aPartnerBuysATrainAtItsOwnEndOfTheLine() {
		TrainState train = scene.rails.train(scene.theirs, edge);

		assertEquals(scene.theirs, scene.state.rail.villageOf(train.atNode));
		assertEquals(scene.own, train.service.nextStop());
	}

	@Test
	void aStationThatItsOwnerClosesLeavesThePartnerTrain() {
		TrainState train = scene.rails.train(scene.theirs, edge);
		RailDeal deal = scene.deal(edge);
		assertTrue(RailDeals.mayStop(scene.state, scene.theirs, scene.own));

		RailDeals.setOpen(scene.state, deal.id, 1, scene.own, false);

		assertFalse(RailDeals.mayStop(scene.state, scene.theirs, scene.own));
		assertEquals(new Service(List.of(scene.theirs), 0), train.service);
	}

	@Test
	void soldiersNeedTheDealAndTheHostAnswersForEachWar() {
		RailDeal deal = scene.deal(edge);
		assertFalse(RailDeals.carriesSoldiers(scene.state, edge, 1));
		deal.soldiers = true;
		assertTrue(RailDeals.carriesSoldiers(scene.state, edge, 1));

		Village third = scene.village(scene.rails.station(2000, 0, 1));
		var enemy = scene.kingdom(3, third.id);
		Wars.declare(scene.state, scene.us, enemy, "test", 0);

		assertFalse(RailDeals.carriesSoldiers(scene.state, edge, 1));
		int war = scene.state.military.wars.getFirst().id;
		RailDeals.answerPassage(scene.state, deal.id, 2, war, true);
		assertTrue(RailDeals.carriesSoldiers(scene.state, edge, 1));
		assertTrue(RailDeals.gavePassageAgainst(scene.state, 3, 2));
	}
}
