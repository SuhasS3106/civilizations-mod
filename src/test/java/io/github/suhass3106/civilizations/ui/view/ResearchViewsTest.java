package io.github.suhass3106.civilizations.ui.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.network.RealmPartCodec;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.research.Missing;
import io.github.suhass3106.civilizations.sim.research.Research;
import io.github.suhass3106.civilizations.sim.research.ResearchScene;
import io.github.suhass3106.civilizations.ui.view.ViewPart.ActiveTopic;
import io.github.suhass3106.civilizations.ui.view.ViewPart.AllyTopic;
import io.github.suhass3106.civilizations.ui.view.ViewPart.EraBand;
import io.github.suhass3106.civilizations.ui.view.ViewPart.ResearchPart;
import io.github.suhass3106.civilizations.ui.view.ViewPart.TopicLink;
import io.github.suhass3106.civilizations.ui.view.ViewPart.TopicRow;
import io.github.suhass3106.civilizations.ui.view.ViewPart.TopicState;
import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

class ResearchViewsTest {
	private final ResearchScene scene = new ResearchScene();
	private final Kingdom kingdom = scene.learned("Arden");

	private ResearchPart view() {
		return ResearchViews.research(scene.state, kingdom, ResearchScene.TREE);
	}

	private TopicRow topic(String id) {
		return view().topic(id).orElseThrow();
	}

	private void start(Kingdom of, String topic) {
		Research.start(scene.state, ResearchScene.TREE, of.id, topic);
	}

	@Test
	void erasGoFromTopToBottom() {
		assertEquals(List.of("medieval", "gunpowder", "industrial", "machine", "modern"),
			view().bands().stream().map(EraBand::era).toList());
		assertEquals(ResearchPart.EMPTY, ResearchViews.research(scene.state, null, ResearchScene.TREE));
	}

	@Test
	void lockedTopicSaysWhatIsMissing() {
		TopicRow archers = topic("archers");
		assertEquals(TopicState.LOCKED, archers.state());
		assertEquals(List.of(new Missing(Missing.Kind.TOPIC, "spearmen", 1, 0)), archers.missing());
		assertEquals(TopicState.OPEN, topic("spearmen").state());
	}

	@Test
	void finishedTopicsHaveAGoldLine() {
		assertEquals(List.of(new TopicLink("spearmen", false)), topic("archers").links());
		scene.research(kingdom).finished.add("spearmen");
		assertEquals(List.of(new TopicLink("spearmen", true)), topic("archers").links());
		assertEquals(TopicState.FINISHED, topic("spearmen").state());
	}

	@Test
	void lastTopicIsAFullBar() {
		assertTrue(topic("powder").fullBar());
		assertEquals(List.of(), topic("powder").links());
		assertFalse(topic("cannon").fullBar());
		assertTrue(ResearchScene.TOPICS.stream().filter(t -> !t.last())
			.allMatch(t -> ResearchViews.BRANCHES.contains(t.branch())));
	}

	@Test
	void activeTopicShowsItsProgress() {
		start(kingdom, "spearmen");
		start(kingdom, "archers");
		Research.advance(scene.state, ResearchScene.TREE, 1500);
		assertEquals(Optional.of(new ActiveTopic("spearmen", 30, 4, false)), view().active());
		assertEquals(TopicState.QUEUED, topic("archers").state());
		scene.scene.capital(kingdom).buildings.clear();
		assertTrue(view().active().orElseThrow().paused());
	}

	@Test
	void otherKingdomsAreNotShown() {
		Kingdom other = scene.learned("Brenn");
		scene.research(kingdom).finished.add("spearmen");
		start(other, "spearmen");
		assertEquals(List.of(), view().allies());
		kingdom.relations.put(other.id, 80);
		other.relations.put(kingdom.id, 80);
		assertEquals(List.of(new AllyTopic(other.id, "Brenn", "spearmen")), view().allies());
	}

	@Test
	void partSurvivesTheNetwork() {
		scene.research(kingdom).finished.add("spearmen");
		start(kingdom, "archers");
		start(kingdom, "cannon");
		FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
		RealmPartCodec.writeAll(buf, List.of(view()));
		assertEquals(List.of(view()), RealmPartCodec.readAll(buf));
		assertEquals(0, buf.readableBytes());
	}
}
