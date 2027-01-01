package io.github.suhass3106.civilizations.persist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.kingdom.war.PeaceOffer;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords;
import io.github.suhass3106.civilizations.sim.military.Appointment;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.BattleSide;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.MilitaryState;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.OrderTarget;
import io.github.suhass3106.civilizations.sim.military.PlaytestSwitch;
import io.github.suhass3106.civilizations.sim.military.Role;
import io.github.suhass3106.civilizations.sim.military.Roles;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.SquadReport;
import io.github.suhass3106.civilizations.sim.military.Training;
import io.github.suhass3106.civilizations.sim.military.UnitUpgrade;
import io.github.suhass3106.civilizations.sim.military.UnknownTypes;
import io.github.suhass3106.civilizations.sim.military.War;
import io.github.suhass3106.civilizations.sim.military.WarChest;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.air.Drop;
import io.github.suhass3106.civilizations.sim.military.air.Fall;
import io.github.suhass3106.civilizations.sim.military.air.Manoeuvre;
import io.github.suhass3106.civilizations.sim.military.air.Mission;
import io.github.suhass3106.civilizations.sim.military.craft.CraftCapture;
import io.github.suhass3106.civilizations.sim.military.craft.CraftCare;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.march.March;
import io.github.suhass3106.civilizations.sim.military.news.Message;
import io.github.suhass3106.civilizations.sim.military.news.Report;
import io.github.suhass3106.civilizations.sim.military.portal.PortalLink;
import io.github.suhass3106.civilizations.sim.military.portal.RoadSize;
import io.github.suhass3106.civilizations.sim.military.siege.Gate;
import io.github.suhass3106.civilizations.sim.military.siege.Minefield;
import io.github.suhass3106.civilizations.sim.military.siege.Stage;
import io.github.suhass3106.civilizations.sim.military.siege.StructureDamage;
import io.github.suhass3106.civilizations.sim.military.siege.StructureId;
import io.github.suhass3106.civilizations.sim.military.tactic.HelpRequest;
import io.github.suhass3106.civilizations.sim.military.tactic.Landing;
import io.github.suhass3106.civilizations.sim.military.tactic.PlanProgress;
import io.github.suhass3106.civilizations.sim.military.tactic.Tactic;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import org.junit.jupiter.api.Test;

class MilitaryCodecsTest {
	private static final int ONE_MEGABYTE = 1 << 20;
	private static final PlayerRef PLAYER = new PlayerRef(new UUID(1, 2));
	private static final List<OrderTarget> TARGETS = List.of(
		new OrderTarget.Place(ArmyScene.PLACE), new OrderTarget.Area(ArmyScene.PLACE, 24), new OrderTarget.SquadTarget(2),
		new OrderTarget.CraftTarget(3), new OrderTarget.Settlement(1), new OrderTarget.Structure(1, 4),
		new OrderTarget.Route(List.of(ArmyScene.PLACE, Vec3d.ZERO)), new OrderTarget.PlayerTarget(PLAYER));

	private static <T> T through(DynamicOps<T> ops, Codec<CivWorldState> codec, CivWorldState state,
			Consumer<CivWorldState> result) {
		T encoded = codec.encodeStart(ops, state).getOrThrow();
		result.accept(codec.parse(ops, encoded).getOrThrow());
		return encoded;
	}

	private static void assertSurvives(CivWorldState state) {
		Codec<CivWorldState> strict = StateCodecs.strict(StateCodecs.STATE);
		through(JsonOps.INSTANCE, strict, state, loaded -> assertEquals(state, loaded));
		through(NbtOps.INSTANCE, strict, state, loaded -> assertEquals(state, loaded));
	}

	private static Soldier changedSoldier(Soldier soldier) {
		soldier.healthPart = 0.4;
		soldier.position = new Vec3d(1.5, 70, -3);
		soldier.experience = 12;
		soldier.state = SoldierState.WOUNDED;
		soldier.ammunition = 9;
		soldier.protectionTicks = 4;
		soldier.lastDamage = 3.5;
		soldier.attackCooldown = 11;
		return soldier;
	}

	private static CivWorldState full() {
		ArmyScene scene = new ArmyScene();
		Kingdom first = scene.kingdom("Arden", 20);
		Kingdom second = scene.kingdom("Brenn", 10);
		Squad squad = scene.squad(first, 8);
		scene.squad(second, 6);
		changedSoldier(squad.members.getFirst());
		MilitaryState military = scene.state.military;
		Army army = military.armies.getFirst();
		army.homeVillageId = first.capitalId;
		army.general = squad.members.get(1).id;
		army.strategyId = "siege";
		army.supplyDays = 0.25;
		squad.order = new Order("attack", TARGETS.get(1), "line", new Order.Limits(20, 0.3, Order.Fire.RETURN_ONLY),
			new Order.Giver(first.id, Optional.of(PLAYER), Role.GENERAL), 900);
		squad.report = SquadReport.cannot("no_path");
		squad.morale = 55;
		squad.fatigue = 3;
		squad.formation = "arc";
		squad.strict = true;
		squad.unpaidDays = 2;
		squad.fall = new Fall(List.of(ArmyScene.PLACE), new Vec3d(4, 64, 5), 640, true);
		army.hungryTicks = 4000;
		army.march = March.straight(ArmyScene.PLACE, new Vec3d(900, 70, -20), 0.7).at(33);
		army.tactic = new Tactic(500, Map.of(squad.id, new Tactic.Part("main", 1, 620, ArmyScene.PLACE)), 0.6,
			Optional.of(new PlanProgress(2, 610, true)));
		army.landing = new Landing(second.capitalId, Landing.Phase.BOMBARD, 640, army.march, ArmyScene.PLACE,
			List.of(new Landing.Beach(ArmyScene.PLACE, new Vec3d(900, 70, -20), 0.4, List.of(ArmyScene.PLACE))), 0);
		Report report = new Report(first.capitalId, 700, Map.of("civilizations:wood", 12L), 80, 20, 8);
		military.reports.put(report.villageId(), report);
		military.messages.add(new Message(military.newId(), first.id, 77, "battle_won", List.of("Brenn", "10", "10"),
			Optional.of(report), Optional.of(squad.members.get(3).id), army.march, 700, 2400, true, true));
		military.chests.put(first.id, new WarChest(340, 0.25));
		military.training.add(new Training(military.newId(), first.capitalId, ArmyScene.SWORDSMAN, List.of(18, 19), 2));
		Craft craft = new Craft(military.newId(), "Mary", "testpack:test_ship", first.id,
			new CraftMotion(ArmyScene.PLACE, 10, 2, 3, 0.4));
		craft.partHealth.put("engine", 0.5);
		craft.fuel = 7;
		craft.lightAmmunition = 8;
		craft.heavyAmmunition = 9;
		craft.crew.put("driver", squad.members.get(2).id);
		craft.homeVillageId = first.capitalId;
		craft.care = new CraftCare(0.6, true, 3, 500);
		craft.capture = new CraftCapture(second.id, 60);
		craft.mission = new Mission(Mission.Kind.DROP, 7, 0, ArmyScene.PLACE, Manoeuvre.CLIMB, 640, 0,
			new Drop(army.id, List.of(squad.id), List.of(ArmyScene.PLACE)));
		military.crafts.add(craft);
		squad.crafts.add(craft.id);
		Battle battle = new Battle(military.newId(), new BattleSide(List.of(army.id), List.of(squad.id)),
			new BattleSide(List.of(military.armies.get(1).id), List.of()), ArmyScene.PLACE, 44, -9L);
		battle.near = true;
		battle.knownTo.add(first.id);
		battle.requests.add(new HelpRequest(military.newId(), squad.id, new Vec3d(4, 64, 5), HelpRequest.Target.SHIP, 60,
			OptionalInt.of(squad.id)));
		battle.requests.add(new HelpRequest(military.newId(), squad.id, new Vec3d(4, 64, 5), HelpRequest.Target.SOLDIERS, 80,
			OptionalInt.empty()));
		military.battles.add(battle);
		int town = second.capitalId;
		military.records.clocks.put(town, new WarRecords.HallClock(town, first.id, 5000));
		military.records.truces.add(new WarRecords.Truce(first.id, second.id, 31));
		military.records.tributes.add(new WarRecords.Tribute(second.id, first.id, "civilizations:wood", 16, 40));
		military.records.tributes.add(new WarRecords.Tribute(second.id, first.id, "civilizations:metal", 4, 40, 28));
		military.records.savedReports.add(new WarRecords.SavedReport(3, first.id, 900, "beaten", 0, 4, 11, "Brenn"));
		military.records.offers.add(new PeaceOffer(5, first.id, second.id, second.id, List.of(
			PeaceOffer.Term.land(town), PeaceOffer.Term.crowns(200), PeaceOffer.Term.goods("civilizations:wood", 8, 10))));
		military.records.holdings.put(town, new WarRecords.Holding(town, second.id, first.id, 3));
		military.records.demands.add(new WarRecords.Demand(first.id, second.id, "civilizations:wood", 64, 12));
		military.records.removals.add(new WarRecords.Removal(second.id, first.id, town, 15));
		military.records.raids.add(new WarRecords.Raid(4, first.id, second.id, town, "civilizations:wood", 9, true));
		military.records.raidCounts.add(new WarRecords.RaidCount(first.id, second.id, 2));
		military.records.prisoners.add(new WarRecords.Prisoner(town, 3, 5, first.id));
		military.records.weaponLimits.add(new WarRecords.WeaponLimit(second.id, 44));
		military.records.moods.add(new WarRecords.Mood(second.id, "war_lost", -20));
		military.records.sieges.put(town, new WarRecords.Siege(town, first.id, 2, 7));
		military.records.captureDays.put(town, 12L);
		military.records.craftOrders.add(new WarRecords.CraftOrder(9, town, 3, "testpack:test_tank", 120));
		military.records.minefields.add(new Minefield(11, first.id, "civilizations:land_mine", ArmyScene.PLACE, 12, 30));
		military.records.upgrades.add(new UnitUpgrade(squad.id, "civilizations:musketeer",
			List.of(squad.members.get(4).id), 4200));
		StructureId wall = StructureId.wall(town, 4);
		StructureId farm = StructureId.building(town, 7);
		military.records.siegeDamage.structures.put(wall,
			new StructureDamage(wall, 400, 300, Stage.DAMAGED, Optional.empty()));
		military.records.siegeDamage.structures.put(farm,
			new StructureDamage(farm, 80, 80, Stage.WHOLE, Optional.of(Effects.workshop(3, 2)), true));
		military.records.siegeDamage.gates.put(11, new Gate(11, town, new Pos(4, 64, 9), true, 5, 6, true, 30));
		PortalLink link = new PortalLink(military.newId(), first.id, first.capitalId, town, new Pos(10, 64, 20),
			new Pos(900, 70, -20), new RoadSize(7, 8, 6));
		link.finishedParts = 12;
		link.laid.addAll(List.of(0, 1, 5));
		link.broken.add(5);
		military.portalLinks.add(link);
		military.ruinedPortals.put(town, new Pos(900, 70, -20));
		military.armies.get(1).march = new March(ArmyScene.PLACE, List.of(March.Leg.portal(new Vec3d(5, 41, 5), link.id),
			new March.Leg(new Vec3d(5, 41, 90), 1), March.Leg.portal(new Vec3d(900, 70, -20), link.id)), 20);
		return scene.state;
	}

	@Test
	void aSaveFromBeforeTheMilitaryComplexLoads() {
		var records = full().military.records;
		CompoundTag old = (CompoundTag) WarCodecs.RECORDS.encodeStart(NbtOps.INSTANCE, records).getOrThrow();
		old.remove("removals");
		var loaded = WarCodecs.RECORDS.parse(NbtOps.INSTANCE, old).getOrThrow();
		assertEquals(records.demands, loaded.demands);
		assertEquals(List.of(), loaded.removals);
	}

	@Test
	void aMarchKeepsItsGoalAndTheLoadsThatArrived() {
		var state = full();
		var army = state.military.armies.getFirst();
		var march = army.march;
		army.march = new March(march.start(), march.legs(), march.length(),
			Optional.of(new March.Ride(1, 2, new Vec3d(2000, 70, -20), 8, 1)));
		assertSurvives(state);
	}

	@Test
	void fullMilitaryRoundTrip() {
		assertSurvives(full());
	}

	@Test
	void warsAndRolesAreSaved() {
		CivWorldState state = full();
		War war = Wars.declare(state, state.kingdoms.get(0), state.kingdoms.get(1), "land", 77);
		war.score.put(state.kingdoms.get(0).id, 12);
		war.occupied.add(state.villages.get(1).id);
		int kingdom = state.kingdoms.getFirst().id;
		Roles.appoint(state, new Appointment(kingdom, PLAYER, Role.CAPTAIN,
			Optional.of(state.military.armies.getFirst().id)));
		assertSurvives(state);
	}

	@Test
	void switchIsSaved() {
		CivWorldState state = full();
		PlaytestSwitch.PLAYER_COMBAT.set(state, "counter");
		assertSurvives(state);
	}

	@Test
	void everyOrderTargetSurvives() {
		for (OrderTarget target : TARGETS) {
			CivWorldState state = full();
			state.military.armies.getFirst().squads.getFirst().order = Order.of("move", target, Order.Giver.NOBODY, 3);
			assertSurvives(state);
		}
	}

	@Test
	void saveWithoutMilitaryLoadsEmpty() {
		JsonObject json = StateCodecs.STATE.encodeStart(JsonOps.INSTANCE, full()).getOrThrow().getAsJsonObject();
		json.remove("military");
		assertEquals(new MilitaryState(), StateCodecs.STATE.parse(JsonOps.INSTANCE, json).getOrThrow().military);
	}

	@Test
	void unknownOrderBecomesHold() {
		CivWorldState state = full();
		Squad squad = state.military.armies.getFirst().squads.getFirst();
		squad.order = Order.of("othermod:dance", TARGETS.getFirst(), Order.Giver.NOBODY, 3);
		assertSurvives(state);
		List<UnknownTypes.Change> changes = UnknownTypes.replace(state, TestCatalogs.real());
		assertEquals(Order.HOLD, squad.order.type());
		assertEquals(TARGETS.getFirst(), squad.order.target());
		assertEquals(1, changes.size());
		assertEquals("othermod:dance", changes.getFirst().unknownId());
		assertEquals(8, squad.members.size());
	}

	@Test
	void unknownUnitMakesTheSquadInactiveAndSendsPeopleHome() {
		CivWorldState state = full();
		Squad squad = state.military.armies.getFirst().squads.getFirst();
		squad.unitId = "othermod:knight";
		UnknownTypes.replace(state, TestCatalogs.real());
		assertTrue(squad.inactive);
		assertTrue(squad.members.isEmpty());
		Village capital = state.villages.getFirst();
		assertEquals(20, capital.citizens.size());
		assertTrue(capital.citizens.stream().noneMatch(Citizen::soldier));
		assertFalse(state.military.armies.get(1).squads.getFirst().inactive);
		assertEquals(List.of(), UnknownTypes.replace(state, TestCatalogs.real()));
	}

	@Test
	void brokenHealthValueStillStopsTheLoad() {
		JsonElement json = StateCodecs.STATE.encodeStart(JsonOps.INSTANCE, full()).getOrThrow();
		json.getAsJsonObject().getAsJsonObject("military").getAsJsonArray("armies").get(0).getAsJsonObject()
			.getAsJsonArray("squads").get(0).getAsJsonObject().getAsJsonArray("members").get(0).getAsJsonObject()
			.addProperty("health", 1.5);
		assertTrue(StateCodecs.strict(StateCodecs.STATE).parse(JsonOps.INSTANCE, json).isError());
	}

	@Test
	void sizeOf1920SoldiersAnd320Craft() throws IOException {
		ArmyScene scene = new ArmyScene();
		Kingdom kingdom = scene.kingdom("Arden", 1920);
		for (int i = 0; i < 160; i++) {
			scene.squad(kingdom, 12).members.forEach(MilitaryCodecsTest::changedSoldier);
		}
		for (int i = 0; i < 320; i++) {
			Craft craft = new Craft(scene.state.military.newId(), "Craft " + i, "testpack:test_tank", kingdom.id,
				CraftMotion.at(ArmyScene.PLACE, i));
			craft.partHealth.put("engine", 0.5);
			craft.partHealth.put("body", 0.5);
			craft.partHealth.put("weapon", 0.5);
			craft.fuel = i;
			scene.state.military.crafts.add(craft);
		}
		assertEquals(1920, Armies.squads(scene.state).mapToInt(s -> s.members.size()).sum());
		CompoundTag tag = (CompoundTag) MilitaryCodecs.MILITARY.encodeStart(NbtOps.INSTANCE, scene.state.military).getOrThrow();
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		NbtIo.write(tag, new DataOutputStream(bytes));
		System.out.println("Military save: " + bytes.size() + " bytes");
		assertTrue(bytes.size() < ONE_MEGABYTE, "size " + bytes.size());
	}
}
