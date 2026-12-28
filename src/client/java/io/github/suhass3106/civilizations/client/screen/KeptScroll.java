package io.github.suhass3106.civilizations.client.screen;

import io.wispforest.owo.ui.container.ScrollContainer;
import io.wispforest.owo.ui.core.ParentUIComponent;
import io.wispforest.owo.ui.core.Sizing;
import io.wispforest.owo.ui.core.UIComponent;
import java.util.ArrayList;
import java.util.List;

public final class KeptScroll<C extends UIComponent> extends ScrollContainer<C> {
	KeptScroll(int width, int height, C content) {
		super(ScrollDirection.VERTICAL, Sizing.fixed(width), Sizing.fixed(height), content);
	}

	public static List<Double> offsets(ParentUIComponent root) {
		return within(root).stream().map(scroll -> scroll.scrollOffset).toList();
	}

	public static void restore(ParentUIComponent root, List<Double> offsets) {
		List<KeptScroll<?>> scrolls = within(root);
		if (scrolls.size() != offsets.size()) {
			return;
		}
		for (int i = 0; i < scrolls.size(); i++) {
			scrolls.get(i).jumpTo(offsets.get(i));
		}
	}

	private static List<KeptScroll<?>> within(ParentUIComponent root) {
		List<KeptScroll<?>> scrolls = new ArrayList<>();
		root.forEachDescendant(component -> {
			if (component instanceof KeptScroll<?> scroll) {
				scrolls.add(scroll);
			}
		});
		return scrolls;
	}

	private void jumpTo(double offset) {
		scrollOffset = Math.clamp(offset, 0, Math.max(0, maxScroll));
		currentScrollPosition = scrollOffset;
	}
}
