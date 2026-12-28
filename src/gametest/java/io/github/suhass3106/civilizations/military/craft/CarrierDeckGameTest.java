package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.DeckSpot;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.TestCleanup;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.phys.Vec3;

public final class CarrierDeckGameTest {
	private static final String CARRIER = "civilizations:aircraft_carrier";
	private static final String FIGHTER = "civilizations:fighter";
	private static final Vec3 PLACE = new Vec3(4.5, 2, 4.5);

	private static CraftBody spawn(GameTestHelper h, String unitId, CraftMotion motion) {
		CivServer civ = CivServer.get(h.getLevel().getServer());
		CivWorldState state = civ.state();
		Craft craft = new Craft(state.military.newId(), "TestCraft", unitId, Craft.NO_KINGDOM, motion);
		CivilizationsMod.MILITARY.catalog().unit(unitId).ifPresent(t -> {
			t.parts().forEach((k, v) -> craft.partHealth.put(k, v.health()));
			craft.fuel = t.supply().tank();
		});
		state.military.crafts.add(craft);
		civ.craftBodies().update(civ, h.getLevel());
		CraftBody body = civ.craftBodies().body(craft.id).orElseThrow();
		body.moveTo(motion);
		TestCleanup.onFinish(h, () -> {
			state.military.crafts.remove(craft);
			civ.craftBodies().update(civ, h.getLevel());
		});
		return body;
	}

	@GameTest
	public void aParkedPlaneMovesWithTheShip(GameTestHelper h) {
		Vec3 at = h.absoluteVec(PLACE);
		CraftMotion shipStart = CraftMotion.at(new Vec3d(at.x, at.y, at.z), 0);
		CraftBody carrier = spawn(h, CARRIER, shipStart);
		double deckY = carrier.shape().deck().orElseThrow().height();
		DeckSpot spot = new DeckSpot(6, -2);
		Vec3d planePos = spot.world(shipStart.position(), 0, deckY);
		CraftBody plane = spawn(h, FIGHTER, CraftMotion.at(planePos, 0));
		for (int step = 1; step <= 25; step++) {
			double yaw = step * (90.0 / 25.0);
			Vec3d nextShip = new Vec3d(at.x + step * 2.0, at.y, at.z);
			carrier.moveTo(CraftMotion.at(nextShip, yaw));
		}
		DeckSpot after = DeckSpot.at(plane.motion().position(), carrier.motion().position(), carrier.motion().yaw());
		h.assertTrue(after.distance(spot) < 0.5, "plane kept deck spot: " + after);
		h.assertTrue(Math.abs(plane.getY() - (at.y + deckY)) < 0.5, "plane stayed at deck height");
		h.succeed();
	}
}
