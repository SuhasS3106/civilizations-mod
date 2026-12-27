package io.github.suhass3106.civilizations.show;

import io.github.suhass3106.civilizations.sim.Building;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

public class StructureShowsGameTest {
	@GameTest
	public void chimneyGoesOutWhenTheWorkStops(GameTestHelper context) {
		ShowSite site = new ShowSite(context, 9000, 9801);
		Building refinery = site.build("refinery", 1, 0);
		site.town.workedBuildings.add(refinery.id());
		site.show(ShowSite.NOON);
		context.assertValueEqual(site.burning(refinery), 1L, "fires while the refinery works");
		site.town.workedBuildings.clear();
		site.show(ShowSite.NOON);
		context.assertValueEqual(site.burning(refinery), 0L, "fires while the refinery is idle");
		site.town.workedBuildings.add(refinery.id());
		site.show(ShowSite.NIGHT);
		context.assertValueEqual(site.burning(refinery), 0L, "fires at night");
		context.succeed();
	}
}
