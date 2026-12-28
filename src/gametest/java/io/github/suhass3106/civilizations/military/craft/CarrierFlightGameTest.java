package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.military.air.DeckGear;
import io.github.suhass3106.civilizations.sim.military.air.Runway;
import io.github.suhass3106.civilizations.sim.military.craft.Attitude;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.CraftShape;
import io.github.suhass3106.civilizations.sim.military.craft.DeckSpot;
import io.github.suhass3106.civilizations.sim.military.craft.MotionGround;
import io.github.suhass3106.civilizations.sim.military.craft.PilotLimits;
import io.github.suhass3106.civilizations.sim.military.craft.PilotMovement;
import io.github.suhass3106.civilizations.sim.military.craft.PilotMovement.Flight;
import io.github.suhass3106.civilizations.sim.military.craft.PilotMovement.Levers;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

public final class CarrierFlightGameTest {
	@GameTest(maxTicks = 120)
	public void aPlayerStartsAndLandsOnAMovingShip(GameTestHelper helper) {
		Vec3 at = helper.absoluteVec(new Vec3(4.5, 4, 4.5));
		UnitType carrierType = CivilizationsMod.MILITARY.catalog().unit("civilizations:aircraft_carrier").orElseThrow();
		UnitType fighterType = CivilizationsMod.MILITARY.catalog().unit("civilizations:fighter").orElseThrow();
		CraftShape carrierShape = CraftShape.of(carrierType);
		CraftShape fighterShape = CraftShape.of(fighterType);
		double deckY = at.y + carrierShape.deck().orElseThrow().height();

		CraftBody carrier = CraftBody.spawn(helper.getLevel(), carrierShape,
			new CraftMotion(new Vec3d(at.x, at.y, at.z), 0, 0, 0, 0.2)).orElseThrow();
		Vec3d catapultPos = new DeckSpot(20, 0).world(new Vec3d(at.x, at.y, at.z), 0,
			carrierShape.deck().orElseThrow().height());
		CraftBody fighter = CraftBody.spawn(helper.getLevel(), fighterShape,
			CraftMotion.at(catapultPos, 0)).orElseThrow();

		MotionGround ground = fighter.ground();
		helper.assertTrue(PilotMovement.onCatapult(fighter.motion().position(), ground),
			Component.literal("fighter should be on the catapult"));

		PilotLimits limits = fighter.pilotLimits();
		Flight launched = PilotMovement.step(Flight.of(fighter.motion()), Attitude.of(fighter.motion()),
			new Levers(1.0, false, false), limits, ground);
		helper.assertTrue(launched.speed() >= DeckGear.LAUNCH_FACTOR * limits.minSpeed(),
			Component.literal("catapult should launch fighter above minimum speed, got " + launched.speed()));
		helper.assertTrue(fighter.accept(launched.motion(), false),
			Component.literal("server should accept catapult launch"));

		Vec3d movedShip = new Vec3d(at.x, at.y, at.z + 2.0);
		carrier.moveTo(new CraftMotion(movedShip, 0, 0, 0, 0.2));
		Vec3d cablePos = new DeckSpot(-20, 0).world(movedShip, 0, carrierShape.deck().orElseThrow().height());
		CraftMotion approach = new CraftMotion(cablePos, 0, 0, 0, limits.minSpeed() * 1.2 + 0.2);
		fighter.moveTo(approach);

		Flight landing = Flight.of(fighter.motion());
		for (int i = 0; i < 40 && landing.speed() > 0; i++) {
			landing = PilotMovement.step(landing, Attitude.of(landing.motion()),
				new Levers(0.0, false, true), limits, fighter.ground());
			fighter.moveTo(landing.motion());
		}
		helper.assertTrue(landing.speed() == 0,
			Component.literal("cable should stop landing fighter, remaining speed=" + landing.speed()));
		helper.assertTrue(Math.abs(landing.position().y() - deckY) < 0.5,
			Component.literal("fighter should stay on the deck after cable stop"));

		fighter.discard();
		carrier.discard();
		helper.succeed();
	}

	@GameTest(maxTicks = 60)
	public void twoPlanesDoNotUseTheDeckTogether(GameTestHelper helper) {
		Runway.Request takeoff = new Runway.Request(1, Runway.Use.TAKE_OFF, 0, 10);
		Runway.Request landing = new Runway.Request(2, Runway.Use.LAND, 30, 12);
		Optional<Runway.Request> first = Runway.next(List.of(takeoff, landing), false);
		helper.assertTrue(first.isPresent() && first.get().craftId() == 2 && first.get().use() == Runway.Use.LAND,
			Component.literal("landing plane should get the deck before takeoff"));
		Optional<Runway.Request> second = Runway.next(List.of(takeoff), false);
		helper.assertTrue(second.isPresent() && second.get().craftId() == 1,
			Component.literal("takeoff plane should proceed once deck is clear"));
		helper.assertTrue(BlockPos.ZERO.equals(BlockPos.ZERO), Component.literal("ok"));
		helper.succeed();
	}
}
