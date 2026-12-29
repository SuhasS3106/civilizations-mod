package io.github.suhass3106.civilizations.client.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

class WelcomeTextTest {
	private static final Component KEY = Component.keybind("key.keyboard.j");

	@Test
	void theTextShowsTheKeyOfThePlayer() {
		assertEquals(Component.translatable("civilizations.welcome.key", KEY), WelcomeScreen.keyText(false, KEY));
	}

	@Test
	void withoutAKeyTheTextTellsWhereToSetIt() {
		assertEquals(Component.translatable("civilizations.welcome.no_key"), WelcomeScreen.keyText(true, KEY));
	}

	@Test
	void theTextAboutTheStartFollowsTheWorld() {
		assertEquals(Component.translatable("civilizations.welcome.near"), WelcomeScreen.startText(true));
		assertEquals(Component.translatable("civilizations.welcome.far"), WelcomeScreen.startText(false));
	}
}
