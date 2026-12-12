package io.github.suhass3106.civilizations.ui.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Village;
import java.util.List;
import org.junit.jupiter.api.Test;

class RealmModelTest {
	@Test
	void deltaBeforeSnapshotIsIgnored() {
		RealmModel model = new RealmModel();
		RealmView view = RealmViewsTest.view(RealmViewsTest.village());
		model.apply(false, List.of(view.treasury()));
		assertTrue(model.view().isEmpty());
		assertEquals(0, model.version());
	}

	@Test
	void deltaAfterCloseIsIgnored() {
		RealmModel model = new RealmModel();
		RealmView view = RealmViewsTest.view(RealmViewsTest.village());
		model.apply(true, view.parts());
		model.close();
		model.apply(false, List.of(view.treasury()));
		assertTrue(model.view().isEmpty());
	}

	@Test
	void deltaReplacesOnlyItsPart() {
		RealmModel model = new RealmModel();
		Village v = RealmViewsTest.village();
		RealmView first = RealmViewsTest.view(v);
		model.apply(true, first.parts());
		v.treasury.deposit(5);
		RealmView second = RealmViewsTest.view(v);
		model.apply(false, List.of(second.treasury()));
		RealmView current = model.view().orElseThrow();
		assertEquals(second.treasury(), current.treasury());
		assertEquals(first.header(), current.header());
		assertEquals(2, model.version());
	}
}
