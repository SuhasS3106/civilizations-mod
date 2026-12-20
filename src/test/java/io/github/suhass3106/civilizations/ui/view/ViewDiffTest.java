package io.github.suhass3106.civilizations.ui.view;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.sim.Village;
import java.util.List;
import org.junit.jupiter.api.Test;

class ViewDiffTest {
	@Test
	void firstViewSendsAll() {
		assertEquals(11, ViewDiff.changed(null, RealmViewsTest.view(RealmViewsTest.village())).size());
	}

	@Test
	void onlyChangedPartsAreSent() {
		Village v = RealmViewsTest.village();
		RealmView before = RealmViewsTest.view(v);
		v.treasury.deposit(5);
		RealmView after = RealmViewsTest.view(v);
		List<ViewPart> changed = ViewDiff.changed(before, after);
		assertEquals(List.of(after.header(), after.build(), after.treasury()), changed);
	}

	@Test
	void mapComparesRevisionOnly() {
		ViewPart.MapPart a = new ViewPart.MapPart(1, 0, 0, 2, new byte[] {1, 2, 3, 4});
		ViewPart.MapPart b = new ViewPart.MapPart(1, 0, 0, 2, new byte[] {4, 3, 2, 1});
		ViewPart.MapPart c = new ViewPart.MapPart(2, 0, 0, 2, new byte[] {1, 2, 3, 4});
		assertEquals(a, b);
		assertEquals(false, a.equals(c));
	}
}
