package io.github.suhass3106.civilizations.sim.military.news;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.economy.Link;
import io.github.suhass3106.civilizations.sim.economy.LinkKind;
import io.github.suhass3106.civilizations.sim.economy.LinkState;
import io.github.suhass3106.civilizations.sim.military.Appointment;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.Role;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.rail.RailScene;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MessagesTest {
	private static final MilitaryCatalog CATALOG = TestCatalogs.real();
	private static final PlayerRef RULER = new PlayerRef(new UUID(0, 1));
	private static final PlayerRef OTHER_RULER = new PlayerRef(new UUID(0, 2));
	private static final int STEP = 20;

	private final ArmyScene scene = new ArmyScene();
	private final CivWorldState state = scene.state;
	private final Kingdom arden = scene.kingdom("Arden", 10);
	private final Village capital = scene.capital(arden);
	private final Village town = scene.village(arden, 10);
	private final Map<PlayerRef, Vec3d> places = new HashMap<>();
	private long tick;

	MessagesTest() {
		arden.rulers.add(RULER);
	}

	private Message send() {
		return Messages.send(state, CATALOG, arden.id, 0, NewsRoute.middle(town), "battle_won", List.of("Brenn"), tick)
			.orElseThrow();
	}

	private void run(long ticks) {
		for (long done = 0; done < ticks; done += STEP) {
			tick += STEP;
			Messages.advance(state, CATALOG, player -> Optional.ofNullable(places.get(player)), tick, STEP);
		}
	}

	private long untilDelivered() {
		long start = tick;
		while (arden.pendingNotices.isEmpty()) {
			assertTrue(tick - start < 100_000, "the message did not arrive");
			run(STEP);
		}
		return tick - start;
	}

	private Citizen carrier() {
		int id = state.military.messages.getFirst().carrier().orElseThrow().citizenId();
		return town.citizens.stream().filter(citizen -> citizen.id == id).findFirst().orElseThrow();
	}

	@Test
	void messageArrivesInsideTheCapital() {
		long expected = send().travelTicks();
		assertTrue(expected > 1000);
		assertEquals(expected, untilDelivered(), STEP);
		assertTrue(state.military.messages.isEmpty());
	}

	@Test
	void messageArrivesIn32Blocks() {
		Vec3d near = NewsRoute.middle(town).add(new Vec3d(20, 0, 0));
		places.put(RULER, near);
		send();
		assertEquals(STEP, untilDelivered());
	}

	@Test
	void messengerFollowsAPlayerInTheKingdom() {
		Village third = scene.village(arden, 5);
		places.put(RULER, NewsRoute.middle(third));
		send();
		run(STEP);
		assertEquals(NewsRoute.middle(third), state.military.messages.getFirst().march().end());
	}

	@Test
	void playerOutsideTheKingdomMeansTheCapital() {
		places.put(RULER, new Vec3d(-90_000, 64, 0));
		send();
		run(STEP);
		assertEquals(NewsRoute.middle(capital), state.military.messages.getFirst().march().end());
	}

	@Test
	void logoutSendsTheMessengerToTheCapital() {
		Village third = scene.village(arden, 5);
		places.put(RULER, NewsRoute.middle(third));
		send();
		run(STEP);
		places.clear();
		run(STEP);
		assertEquals(NewsRoute.middle(capital), state.military.messages.getFirst().march().end());
	}

	@Test
	void roadAndTrainMakeItFaster() {
		long open = send().travelTicks();
		Link link = new Link(town.id, capital.id, LinkKind.ROAD, LinkState.WORKING, 1000);
		state.links.add(link);
		long road = send().travelTicks();
		RailScene rail = new RailScene(state);
		rail.station(capital, 1);
		rail.station(town, 1);
		int between = rail.station((capital.centre.x() + town.centre.x()) / 2, 0, 1);
		rail.line(capital.id, between);
		var line = rail.line(between, town.id);
		long train = send().travelTicks();
		assertTrue(road < open);
		assertTrue(train < road);
		line.gaps.add(10.0);
		assertEquals(road, send().travelTicks());
	}

	@Test
	void deadMessengerLosesTheMessageAndASecondOneGoes() {
		long travel = send().travelTicks();
		run(STEP);
		carrier().dead = true;
		run(travel + STEP * 2);
		assertTrue(arden.pendingNotices.isEmpty());
		run(travel);
		Message second = state.military.messages.getFirst();
		assertTrue(second.secondTry());
		assertFalse(second.lost());
		untilDelivered();
	}

	@Test
	void secondDeadMessengerIsTheLast() {
		long travel = send().travelTicks();
		run(STEP);
		carrier().dead = true;
		run(2 * travel + STEP * 2);
		carrier().dead = true;
		run(3 * travel);
		assertTrue(state.military.messages.isEmpty());
		assertTrue(arden.pendingNotices.isEmpty());
	}

	@Test
	void builderCarriesAMessageOnlyWhenNobodyElseCan() {
		town.citizens.getFirst().job = Job.BUILDER;
		assertNotEquals(town.citizens.getFirst().id, send().carrier().orElseThrow().citizenId());
	}

	@Test
	void foundMessageArrivesWhenAPlayerBringsItToASettlement() {
		Message written = send();
		run(STEP);
		carrier().dead = true;
		run(STEP);
		assertFalse(Messages.handOver(state, written, OTHER_RULER, new Vec3d(-90_000, 64, 0)));
		assertTrue(arden.pendingNotices.isEmpty());
		assertTrue(Messages.handOver(state, written, OTHER_RULER, NewsRoute.middle(town)));
		assertEquals(1, arden.pendingNotices.size());
		assertTrue(state.military.messages.isEmpty());
	}

	@Test
	void rulerReadsAFoundMessageAtEachPlace() {
		assertTrue(Messages.handOver(state, send(), RULER, new Vec3d(-90_000, 64, 0)));
	}

	@Test
	void aCouncilMemberGetsTheNewsOfTheRuler() {
		state.military.appointments.add(new Appointment(arden.id, OTHER_RULER, Role.MEMBER, Optional.empty()));
		assertTrue(Messages.handOver(state, send(), OTHER_RULER, new Vec3d(-90_000, 64, 0)));
		assertEquals(1, NewsNotice.take(OTHER_RULER, arden.pendingNotices).size());
		assertEquals(1, NewsNotice.take(RULER, arden.pendingNotices).size());
	}

	@Test
	void enemyCannotDeliverAMessage() {
		Kingdom brenn = scene.kingdom("Brenn", 10);
		brenn.rulers.add(OTHER_RULER);
		Wars.declare(state, brenn, arden, "test", 0);
		assertFalse(Messages.handOver(state, send(), OTHER_RULER, NewsRoute.middle(town)));
	}

	@Test
	void olderReportDoesNotReplaceANewerOne() {
		send();
		Report newer = new Report(town.id, 1_000_000, Map.of(), 1, 1, 1);
		state.military.reports.put(town.id, newer);
		untilDelivered();
		assertEquals(newer, state.military.reports.get(town.id));
	}

	@Test
	void eachRulerGetsTheSameNews() {
		arden.rulers.add(OTHER_RULER);
		send();
		untilDelivered();
		List<NewsNotice> first = NewsNotice.take(RULER, arden.pendingNotices);
		List<NewsNotice> second = NewsNotice.take(OTHER_RULER, arden.pendingNotices);
		assertEquals(List.of("Brenn"), first.getFirst().words());
		assertEquals(first.getFirst().event(), second.getFirst().event());
		assertTrue(arden.pendingNotices.isEmpty());
	}

	@Test
	void radioArrivesAtOnce() {
		arden.era = "machine";
		send();
		assertEquals(STEP, untilDelivered());
	}

	@Test
	void kingdomWithoutAPlayerSendsNothing() {
		arden.rulers.clear();
		assertTrue(Messages.send(state, CATALOG, arden.id, 0, NewsRoute.middle(town), "battle_won", List.of(), 0).isEmpty());
	}
}
