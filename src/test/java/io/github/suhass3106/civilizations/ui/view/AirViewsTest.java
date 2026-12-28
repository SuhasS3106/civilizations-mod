package io.github.suhass3106.civilizations.ui.view;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.network.RealmPartCodec;
import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.RunwayPlan;
import io.github.suhass3106.civilizations.sim.construction.Stockpile;
import io.github.suhass3106.civilizations.sim.construction.Works;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.air.Hangar;
import io.github.suhass3106.civilizations.sim.military.air.Manoeuvre;
import io.github.suhass3106.civilizations.sim.military.air.Mission;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.ui.view.ViewPart.AirPart;
import io.github.suhass3106.civilizations.ui.view.ViewPart.BaseRow;
import io.github.suhass3106.civilizations.ui.view.ViewPart.PlaneRow;
import io.github.suhass3106.civilizations.ui.view.ViewPart.PlaneState;
import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.Set;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

class AirViewsTest {
	private static final MilitaryCatalog CATALOG = TestCatalogs.real();
	private static final String FIGHTER = "civilizations:fighter";
	private static final int FIELD = 7;
	private static final RunwayPlan RUNWAY = new RunwayPlan(new Vec3d(0, 0, 0), new Vec3d(0, 0, 80),
		List.of(new Vec3d(10, 0, 10), new Vec3d(20, 0, 10)), false);

	private final ArmyScene scene = new ArmyScene();
	private final CivWorldState state = scene.state;
	private final Kingdom own = scene.kingdom("Own", 30);
	private final Village home = scene.capital(own);

	private AirPart air() {
		return AirViews.air(state, own, CATALOG);
	}

	private void buildAirfield() {
		Pos origin = new Pos(home.centre.x() + FIELD, 64, 20);
		home.buildings.add(new Building(FIELD, "civilizations:house", 1, origin, 0, Set.of(origin), 0, 0));
		home.buildingEffects.put(FIELD, Effects.NONE.with(Works.airfield(RUNWAY)));
		home.stockpile = new Stockpile(100_000);
	}

	private Craft craft(Kingdom kingdom, String type, double x) {
		Craft craft = new Craft(state.military.newId(), type, type, kingdom.id, CraftMotion.at(new Vec3d(x, 64, 0), 0));
		state.military.crafts.add(craft);
		return craft;
	}

	private Craft fighterAtHome() {
		Craft fighter = craft(own, FIGHTER, 0);
		fighter.homeVillageId = home.id;
		fighter.fuel = CATALOG.unit(FIGHTER).orElseThrow().supply().tank() / 2;
		return fighter;
	}

	private PlaneState stateOf(Craft craft) {
		return air().bases().stream().flatMap(base -> base.planes().stream())
			.filter(row -> row.craftId() == craft.id).findFirst().orElseThrow().state();
	}

	@Test
	void eachAircraftIsAtItsBase() {
		buildAirfield();
		Craft ship = craft(own, "civilizations:aircraft_carrier", 900);
		ship.name = "Resolute";
		Craft onLand = fighterAtHome();
		Craft atSea = craft(own, FIGHTER, 900);
		Hangar.of(state, CATALOG, ship).store(atSea);
		Craft lost = craft(own, FIGHTER, -5000);
		craft(scene.kingdom("Other", 30), FIGHTER, 0);
		List<BaseRow> bases = air().bases();
		assertEquals(List.of(home.name, "Resolute", ""), bases.stream().map(BaseRow::name).toList());
		assertEquals(List.of(false, true, false), bases.stream().map(BaseRow::ship).toList());
		assertEquals(List.of(2, 6, 0), bases.stream().map(BaseRow::places).toList());
		assertEquals(List.of(List.of(onLand.id), List.of(atSea.id), List.of(lost.id)),
			bases.stream().map(base -> base.planes().stream().map(PlaneRow::craftId).toList()).toList());
		assertEquals(50, bases.getFirst().planes().getFirst().fuelPercent());
	}

	@Test
	void theStateFollowsTheMission() {
		buildAirfield();
		Craft fighter = fighterAtHome();
		assertEquals(PlaneState.READY, stateOf(fighter));
		fighter.mission = new Mission(Mission.Kind.PATROL, FIELD, 0, new Vec3d(0, 64, 0), Manoeuvre.CRUISE, 0, 0);
		assertEquals(PlaneState.FLIES, stateOf(fighter));
		fighter.mission = fighter.mission.now(Manoeuvre.RETURN);
		assertEquals(PlaneState.RETURNS, stateOf(fighter));
		fighter.mission = null;
		fighter.steered = true;
		assertEquals(PlaneState.FLIES, stateOf(fighter));
		fighter.steered = false;
		fighter.care = fighter.care.reserve();
		assertEquals(PlaneState.REPAIRS, stateOf(fighter));
	}

	@Test
	void anEmptyAircraftIsReadyOnlyIfTheBaseHasFuel() {
		buildAirfield();
		Craft fighter = fighterAtHome();
		fighter.fuel = 0;
		assertEquals(PlaneState.NO_FUEL, stateOf(fighter));
		home.stockpile.add(Goods.FUEL, 1000);
		assertEquals(PlaneState.READY, stateOf(fighter));
		assertEquals(0, fighter.fuel);
		assertEquals(1000, home.stockpile.count(Goods.FUEL));
	}

	@Test
	void anAircraftInTheHangarIsBelowDeck() {
		Craft ship = craft(own, "civilizations:aircraft_carrier", 900);
		Craft fighter = craft(own, FIGHTER, 900);
		Hangar.of(state, CATALOG, ship).store(fighter);
		fighter.fuel = 1;
		fighter.stowed = true;
		assertEquals(PlaneState.BELOW_DECK, stateOf(fighter));
	}

	@Test
	void aKingdomWithoutAirForcesHasAnEmptyPart() {
		assertEquals(AirPart.EMPTY, air());
		assertEquals(AirPart.EMPTY, AirViews.air(state, null, CATALOG));
	}

	@Test
	void thePartRoundTrips() {
		AirPart part = new AirPart(List.of(new BaseRow("Resolute", true, 6,
			List.of(new PlaneRow(4, FIGHTER, PlaneState.BELOW_DECK, 80, 240))), new BaseRow("Ashford", false, 2, List.of())));
		FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
		RealmPartCodec.writeAll(buf, List.of(part));
		assertEquals(List.of(part), RealmPartCodec.readAll(buf));
		assertEquals(0, buf.readableBytes());
	}
}
