package io.github.suhass3106.civilizations.sim.research;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.persist.StateCodecs;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Time;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.LevelDefinition;
import io.github.suhass3106.civilizations.sim.construction.ResearchRequirement;
import io.github.suhass3106.civilizations.sim.kingdom.KingdomSettings;
import io.github.suhass3106.civilizations.sim.military.battle.BattleRules;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import io.github.suhass3106.civilizations.sim.research.Research.Result;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ResearchTest {
	private static final TopicTree TREE = ResearchScene.TREE;
	private static final long DAY = Time.DAY;
	private final ResearchScene scene = new ResearchScene();
	private final CivWorldState state = scene.state;

	private Result start(Kingdom kingdom, String topic) {
		return Research.start(state, TREE, kingdom.id, topic);
	}

	private List<ResearchEvent> advance(long ticks) {
		return Research.advance(state, TREE, ticks);
	}

	private Village capital(Kingdom kingdom) {
		return scene.scene.capital(kingdom);
	}

	private void ally(Kingdom a, Kingdom b) {
		a.relations.put(b.id, 80);
		b.relations.put(a.id, 80);
	}

	@Test
	void paymentIsTakenAtTheStart() {
		Kingdom kingdom = scene.learned("Arden");
		assertEquals(Result.STARTED, start(kingdom, "spearmen"));
		assertEquals(99_900, capital(kingdom).treasury.balance());
		advance(ResearchScene.topic("spearmen").ticks() - 1);
		assertFalse(Research.has(state, kingdom, "spearmen"));
		advance(1);
		assertTrue(Research.has(state, kingdom, "spearmen"));
		assertEquals(99_900, capital(kingdom).treasury.balance());
	}

	@Test
	void noStartWithoutKnowledge() {
		Kingdom kingdom = scene.kingdom("Arden");
		scene.build(kingdom, Knowledge.LIBRARY, 3);
		assertEquals(Result.NOT_POSSIBLE, start(kingdom, "spearmen"));
		assertEquals(100_000, capital(kingdom).treasury.balance());
	}

	@Test
	void finishedTopicStaysWhenKnowledgeFalls() {
		Kingdom kingdom = scene.learned("Arden");
		start(kingdom, "spearmen");
		advance(DAY);
		capital(kingdom).buildings.clear();
		advance(DAY);
		assertTrue(Research.has(state, kingdom, "spearmen"));
		assertEquals(Result.NOT_POSSIBLE, start(kingdom, "archers"));
	}

	@Test
	void lostLibraryPausesTheTimer() {
		Kingdom kingdom = scene.learned("Arden");
		start(kingdom, "spearmen");
		advance(1000);
		Building library = capital(kingdom).buildings.removeFirst();
		advance(10 * DAY);
		assertEquals(ResearchScene.topic("spearmen").ticks() - 1000, scene.research(kingdom).remainingTicks);
		capital(kingdom).buildings.add(library);
		advance(5000);
		assertTrue(Research.has(state, kingdom, "spearmen"));
	}

	@Test
	void jumpOfTenDaysFinishesThreeTopicsInOrder() {
		Kingdom kingdom = scene.learned("Arden");
		start(kingdom, "spearmen");
		assertEquals(Result.QUEUED, start(kingdom, "archers"));
		assertEquals(Result.QUEUED, start(kingdom, "siege_tactics"));
		assertEquals(99_900, capital(kingdom).treasury.balance());
		List<String> finished = advance(10 * DAY).stream().filter(e -> e.kind() == ResearchEvent.Kind.FINISHED)
			.map(ResearchEvent::topicId).toList();
		assertEquals(List.of("spearmen", "archers", "siege_tactics"), finished);
		assertEquals(99_650, capital(kingdom).treasury.balance());
	}

	@Test
	void oneJumpEqualsManySteps() {
		Kingdom kingdom = scene.learned("Arden");
		kingdom.rulers.add(new PlayerRef(new UUID(1, 2)));
		start(kingdom, "spearmen");
		start(kingdom, "archers");
		start(kingdom, "cannon");
		CivWorldState jumped = state.copy();
		CivWorldState stepped = state.copy();
		simulation().advance(jumped, 2 * DAY);
		Simulation simulation = simulation();
		for (long tick = 11; tick < 2 * DAY; tick += 11) {
			simulation.advance(stepped, tick);
		}
		simulation.advance(stepped, 2 * DAY);
		assertEquals(jumped, stepped);
		assertEquals(Set.of("spearmen", "archers"), Research.finished(jumped, kingdom.id));
	}

	private static Simulation simulation() {
		return new Simulation(SimConfig.defaults(), RailSettings.defaults(), KingdomSettings.defaults(),
			() -> BattleRules.NONE, () -> TREE);
	}

	@Test
	void lastTopicStartsTheNextEra() {
		Kingdom kingdom = scene.learned("Arden");
		scene.finishMedieval(kingdom);
		scene.keyBuildings(kingdom);
		assertEquals(Result.NOT_POSSIBLE, start(kingdom, "musketeers"));
		assertEquals(Result.STARTED, start(kingdom, "powder"));
		assertTrue(advance(3 * DAY).contains(new ResearchEvent(kingdom.id, ResearchEvent.Kind.NEW_ERA, "gunpowder")));
		assertEquals("gunpowder", kingdom.era);
		assertEquals(Result.STARTED, start(kingdom, "musketeers"));
	}

	@Test
	void finishAllGivesEveryTopicAndTheLatestEra() {
		Kingdom kingdom = scene.learned("Arden");
		start(kingdom, "spearmen");
		start(kingdom, "archers");
		Research.finishAll(state, TREE, kingdom);
		assertTrue(TREE.all().stream().allMatch(topic -> Research.has(state, kingdom, topic.id())));
		assertEquals("modern", kingdom.era);
		assertEquals("", scene.research(kingdom).active);
		assertEquals(List.of(), scene.research(kingdom).queue);
	}

	@Test
	void lastTopicNeedsTheKeyBuildings() {
		Kingdom kingdom = scene.learned("Arden");
		scene.finishMedieval(kingdom);
		assertEquals(Result.NOT_POSSIBLE, start(kingdom, "powder"));
	}

	@Test
	void allyNeedsTheTopicToHelp() {
		Kingdom kingdom = scene.learned("Arden");
		Kingdom ally = scene.learned("Brenn");
		start(kingdom, "spearmen");
		assertEquals(Result.NO_ALLIANCE, Research.speedUp(state, TREE, ally.id, kingdom.id));
		ally(kingdom, ally);
		assertEquals(Result.ALLY_WITHOUT_TOPIC, Research.speedUp(state, TREE, ally.id, kingdom.id));
	}

	@Test
	void allyPaysHalfTheCostAndSavesHalfTheTime() {
		Kingdom kingdom = scene.learned("Arden");
		Kingdom ally = scene.learned("Brenn");
		ally(kingdom, ally);
		scene.research(ally).finished.add("spearmen");
		start(kingdom, "spearmen");
		advance(2000);
		assertEquals(Result.SPEEDED_UP, Research.speedUp(state, TREE, ally.id, kingdom.id));
		assertEquals((ResearchScene.topic("spearmen").ticks() - 2000) / 2, scene.research(kingdom).remainingTicks);
		assertEquals(99_950, capital(ally).treasury.balance());
		assertEquals(Result.HELPED_BEFORE, Research.speedUp(state, TREE, ally.id, kingdom.id));
	}

	@Test
	void activeResearchKeepsItsRemainingTime() {
		Kingdom kingdom = scene.learned("Arden");
		start(kingdom, "spearmen");
		long longer = 3 * ResearchScene.topic("spearmen").ticks();
		scene.research(kingdom).remainingTicks = longer;
		advance(longer - 1);
		assertFalse(Research.has(state, kingdom, "spearmen"));
		advance(1);
		assertTrue(Research.has(state, kingdom, "spearmen"));
		assertEquals("", scene.research(kingdom).active);
	}

	@Test
	void brokenAllianceKeepsThePaidTime() {
		Kingdom kingdom = scene.learned("Arden");
		Kingdom ally = scene.learned("Brenn");
		ally(kingdom, ally);
		scene.research(ally).finished.add("spearmen");
		start(kingdom, "spearmen");
		Research.speedUp(state, TREE, ally.id, kingdom.id);
		kingdom.relations.clear();
		ally.relations.clear();
		advance(3000);
		assertTrue(Research.has(state, kingdom, "spearmen"));
	}

	@Test
	void capturedLibraryGivesHalfOfOneTopic() {
		Kingdom winner = scene.learned("Arden");
		Kingdom loser = scene.learned("Brenn");
		scene.research(loser).finished.add("spearmen");
		scene.research(loser).finished.add("siege_tactics");
		assertTrue(Research.capture(state, TREE, winner.id, loser.id, Building.HOUSE).isEmpty());
		String topic = Research.capture(state, TREE, winner.id, loser.id, Knowledge.LIBRARY).orElseThrow();
		assertEquals(1, scene.research(winner).halfDone.size());
		assertEquals(Result.STARTED, start(winner, topic));
		assertEquals(ResearchScene.topic(topic).ticks() / 2, scene.research(winner).remainingTicks);
	}

	@Test
	void onlyATopicOfTheOldOwner() {
		Kingdom winner = scene.learned("Arden");
		Kingdom loser = scene.learned("Brenn");
		scene.research(loser).finished.add("spearmen");
		scene.research(winner).finished.add("spearmen");
		assertTrue(Research.capture(state, TREE, winner.id, loser.id, Knowledge.LIBRARY).isEmpty());
	}

	@Test
	void buildingIsRefusedWithoutItsTopic() {
		Kingdom kingdom = scene.learned("Arden");
		BuildingDefinition stable = new BuildingDefinition("test:stable", "army", List.of(new LevelDefinition("t",
			List.of(), List.of(new ResearchRequirement("cavalry")), Effects.NONE)), 1);
		Village home = capital(kingdom);
		assertFalse(allowed(stable, home));
		scene.research(kingdom).finished.add("cavalry");
		assertTrue(allowed(stable, home));
	}

	private boolean allowed(BuildingDefinition definition, Village home) {
		return definition.withTopics(Research.finishedFor(state, home)).level(1).orElseThrow().requires().stream()
			.allMatch(r -> r.isMet(home));
	}

	@Test
	void secondStartInOneTickGoesToTheQueue() {
		Kingdom kingdom = scene.learned("Arden");
		assertEquals(Result.STARTED, start(kingdom, "spearmen"));
		assertEquals(Result.QUEUED, start(kingdom, "siege_tactics"));
		assertEquals(Result.IN_THE_LIST, start(kingdom, "siege_tactics"));
		assertEquals(Result.IN_THE_LIST, start(kingdom, "spearmen"));
	}

	@Test
	void queuedTopicAboveTheKnowledgeWaitsWithAMessage() {
		Kingdom kingdom = scene.learned("Arden");
		start(kingdom, "spearmen");
		start(kingdom, "cannon");
		start(kingdom, "siege_tactics");
		ResearchEvent waiting = new ResearchEvent(kingdom.id, ResearchEvent.Kind.WAITING, "cannon");
		assertEquals(1, advance(DAY).stream().filter(waiting::equals).count());
		assertEquals(List.of(), advance(DAY));
		assertEquals(List.of("cannon", "siege_tactics"), scene.research(kingdom).queue);
		assertEquals(Result.CANCELLED, Research.cancel(state, TREE, kingdom.id, "cannon"));
		advance(20);
		assertEquals("siege_tactics", scene.research(kingdom).active);
	}

	@Test
	void cancelGivesHalfBack() {
		Kingdom kingdom = scene.learned("Arden");
		start(kingdom, "spearmen");
		assertEquals(Result.CANCELLED, Research.cancel(state, TREE, kingdom.id, "spearmen"));
		assertEquals(99_950, capital(kingdom).treasury.balance());
		assertEquals("", scene.research(kingdom).active);
	}

	@Test
	void researchSurvivesASave() {
		Kingdom kingdom = scene.learned("Arden");
		start(kingdom, "spearmen");
		start(kingdom, "archers");
		scene.research(kingdom).speededBy.add(9);
		scene.research(kingdom).halfDone.add("cavalry");
		state.military.captured.add(4);
		CivWorldState loaded = StateCodecs.strict(StateCodecs.STATE).parse(JsonOps.INSTANCE,
			StateCodecs.STATE.encodeStart(JsonOps.INSTANCE, state).getOrThrow()).getOrThrow();
		assertEquals(state, loaded);
	}

	@Test
	void noticesReachTheRulerOnce() {
		Kingdom kingdom = scene.learned("Arden");
		kingdom.rulers.add(new PlayerRef(new UUID(1, 2)));
		kingdom.pendingNotices.add("crown_lost:x");
		start(kingdom, "spearmen");
		ResearchNotices.step(state, TREE, DAY);
		assertEquals(List.of(new ResearchEvent(kingdom.id, ResearchEvent.Kind.FINISHED, "spearmen")),
			ResearchNotices.take(kingdom.id, kingdom.pendingNotices));
		assertEquals(List.of("crown_lost:x"), kingdom.pendingNotices);
	}
}
