package io.github.suhass3106.civilizations.realm;

import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.Realm;
import io.github.suhass3106.civilizations.sim.kingdom.Territory;
import io.github.suhass3106.civilizations.sim.world.Land;
import io.github.suhass3106.civilizations.world.TestCleanup;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

public final class BorderChangeGameTest {
	private static final int PLACE = 40;
	private static final int NEAR = 100;

	private static Realm realmHere(ClaimSite site) {
		Territory land = site.civ.territory().territory(site.civ, site.level).orElseThrow();
		Pos here = site.position();
		return land.seats().realmOf(land.at(here.x() >> 4, here.z() >> 4).orElseThrow().key());
	}

	@GameTest(environment = "civilizations:borders", setupTicks = 0, maxTicks = 100)
	public void capturedTownChangesTheMap(GameTestHelper context) {
		ClaimSite site = new ClaimSite(context, PLACE, Land.OTHER, NEAR);
		context.assertValueEqual(realmHere(site), Realm.of(site.kingdom.id), "the owner before the capture");
		Kingdom winner = Kingdoms.create(site.civ.state(), "Winner", 0x445566);
		TestCleanup.onFinish(context, () -> {
			site.civ.state().villages.remove(site.parent);
			site.civ.state().kingdoms.remove(winner);
		});
		Kingdoms.addVillage(site.civ.state(), winner, site.parent);
		context.assertValueEqual(realmHere(site), Realm.of(site.kingdom.id), "the map waits for the calculation");
		context.succeedWhen(() ->
			context.assertValueEqual(realmHere(site), Realm.of(winner.id), "the owner after the capture"));
	}
}
