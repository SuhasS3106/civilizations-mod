package io.github.suhass3106.civilizations.village;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.gametest.framework.GameTestHelper;

public final class CrownedAdvancementGameTest {
	@GameTest(setupTicks = 0)
	public void crownedAdvancementLoadsAsAGoalWithAToast(GameTestHelper h) {
		AdvancementHolder crowned = h.getLevel().getServer().getAdvancements().get(CrowningFlow.CROWNED_ADVANCEMENT);
		h.assertTrue(crowned != null, "civilizations:crowned is not loaded");
		var display = crowned.value().display().orElseThrow();
		h.assertValueEqual(display.getType(), AdvancementType.GOAL, "frame");
		h.assertTrue(display.shouldShowToast(), "toast is shown");
		h.assertTrue(crowned.value().parent().isPresent(), "has the Civilizations tab as parent");
		h.succeed();
	}
}
