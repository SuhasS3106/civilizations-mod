package io.github.suhass3106.civilizations.ui.view;

import java.util.ArrayList;
import java.util.List;

public final class ViewDiff {
	private ViewDiff() {
	}

	public static List<ViewPart> changed(RealmView before, RealmView after) {
		if (before == null) {
			return after.parts();
		}
		List<ViewPart> changed = new ArrayList<>();
		List<ViewPart> old = before.parts();
		List<ViewPart> current = after.parts();
		for (int i = 0; i < current.size(); i++) {
			if (!old.get(i).equals(current.get(i))) {
				changed.add(current.get(i));
			}
		}
		return changed;
	}
}
