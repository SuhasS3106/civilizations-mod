package io.github.suhass3106.civilizations.client.screen;

import io.wispforest.owo.ui.component.TextBoxComponent;
import io.wispforest.owo.ui.core.OwoUIAdapter;

final class TextFocus {
	private TextFocus() {
	}

	static boolean isIn(OwoUIAdapter<?> screen) {
		return screen != null && screen.rootComponent.focusHandler() != null
			&& screen.rootComponent.focusHandler().focused() instanceof TextBoxComponent;
	}
}
