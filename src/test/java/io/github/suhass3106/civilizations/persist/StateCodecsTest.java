package io.github.suhass3106.civilizations.persist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.realm.KingdomKnowledge;
import io.github.suhass3106.civilizations.sim.Approval;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.SimClock;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.economy.Link;
import io.github.suhass3106.civilizations.sim.economy.LinkKind;
import io.github.suhass3106.civilizations.sim.economy.LinkState;
import io.github.suhass3106.civilizations.sim.construction.CoinsCost;
import io.github.suhass3106.civilizations.sim.construction.ConstructionJob;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.GoodsCost;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.sim.construction.WorkKind;
import io.github.suhass3106.civilizations.sim.kingdom.Banner;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.NbtOps;
import org.junit.jupiter.api.Test;

class StateCodecsTest {
	private static CivWorldState fullState() {
		PlayerRef ruler = new PlayerRef(UUID.fromString("00000000-0000-0000-0000-000000000001"));
		PlayerRef hero = new PlayerRef(UUID.fromString("00000000-0000-0000-0000-000000000002"));
		Village village = new Village(3, "Oakford", new Pos(10, 64, -20), 99L);
		village.buildRadius = 24;
		village.recordDay(new io.github.suhass3106.civilizations.sim.DayAccount(1, 4, 2, 3, 1, 4, 12, 8));
		village.recordDay(new io.github.suhass3106.civilizations.sim.DayAccount(2, 5, 0, 3, 1, 4, 12, 8));
		Approval approval = new Approval();
		approval.addEvent("feast", 10, SimConfig.defaults());
		village.approval = Approval.restore(61.5, Map.of("food", 20.0), approval.events());
		village.treasury.deposit(345);
		village.taxRate = 1.5;
		village.food = 77;
		village.stockpile.add("minecraft:oak_log", 40);
		Citizen worker = new Citizen(1, "Ann", false, false);
		worker.job = Job.FARMER;
		worker.jobOverride = Job.BUILDER;
		worker.homeBuildingId = 5;
		worker.variant = "minecraft:desert";
		worker.tradeData = "{xp:3}";
		worker.profession = "minecraft:mason";
		worker.childDaysLeft = 2;
		worker.railEdgeId = 7;
		worker.workplaceId = 5;
		worker.workplaceOverride = 5;
		Citizen kid = new Citizen(2, "Bo", true, false);
		Citizen nitwit = new Citizen(3, "Cy", false, true);
		Citizen striker = new Citizen(4, "Di", false, false);
		striker.job = Job.TRADER;
		striker.striking = true;
		Citizen departed = new Citizen(6, "Ed", false, false);
		departed.dead = true;
		village.citizens.addAll(List.of(worker, kid, nitwit, striker, departed));
		village.jobTargets.put(Job.FARMER, 2);
		village.jobTargets.put(Job.BUILDER, 1);
		Building house = new Building(5, Building.HOUSE, 2, new Pos(1, 64, 1), 1,
			Set.of(new Pos(1, 64, 1), new Pos(2, 64, 1)), 4, 0, "civilizations:house/level_2");
		village.buildings.add(house);
		Effects effects = new Effects(4, 1, 2, 8, true, 30, 3);
		WorkItem placed = new WorkItem(WorkKind.PLACE, new Pos(1, 65, 1), "minecraft:oak_planks",
			"minecraft:air", 1.5);
		WorkItem cleared = new WorkItem(WorkKind.CLEAR, new Pos(2, 65, 1), "minecraft:air", 0.5);
		ConstructionJob job = new ConstructionJob(8, ConstructionJob.Type.UPGRADE, house, effects,
			List.of(placed, cleared), List.of(new CoinsCost(80), new GoodsCost("civilizations:wood", 30)));
		job.addLabour(1.75);
		village.constructionQueue.add(job);
		village.backlog.add(new WorkItem(WorkKind.REMOVE, new Pos(3, 65, 1), "minecraft:air", "minecraft:dirt", 2));
		village.buildingEffects.put(5, effects);
		village.log("one");
		village.log("two");
		village.log("three");
		village.nextId = 9;
		village.autoGrowth = true;
		village.need = io.github.suhass3106.civilizations.sim.growth.Need.BEDS;
		village.growthJobId = 8;
		village.siteKey = "s:0:-1:2";
		village.guaranteedProfessions.add("minecraft:armorer");
		village.missingSince.put("minecraft:armorer", 12L);
		village.noPlaceSince.put("civilizations:dock", 41L);
		village.golemDeathDays.add(5L);
		village.golems.put(new java.util.UUID(3, 4), new Pos(8, 64, -9));
		Kingdom kingdom = new Kingdom(1);
		kingdom.rulers.add(ruler);
		kingdom.governance = "republic";
		kingdom.era = "iron";
		kingdom.villageIds.add(3);
		kingdom.name = "Ashmark";
		kingdom.colour = 4;
		kingdom.banner = new Banner(4, List.of(new Banner.Layer("minecraft:cross", 0xFFFFFF)));
		kingdom.npcKingId = 2;
		kingdom.capitalId = 3;
		kingdom.siteCell = "-1:2";
		kingdom.reputation.put(ruler, 12);
		kingdom.reputation.put(hero, -3);
		kingdom.lastContact.put(ruler, 17L);
		kingdom.heroes.add(hero);
		kingdom.exiles.add(hero);
		CivWorldState state = new CivWorldState();
		kingdom.personality = io.github.suhass3106.civilizations.sim.kingdom.Personality.TRADER;
		kingdom.relations.put(9, 35);
		kingdom.relationEvents.put(9, Map.of("land_taken", -12));
		state.kingdoms.add(kingdom);
		state.flags.add(new io.github.suhass3106.civilizations.sim.FlagSite(1, 400, -20, 3));
		state.villages.add(village);
		state.lastTick = 12345L;
		state.rail = io.github.suhass3106.civilizations.sim.rail.RailNetworkTest.sample();
		state.claimedLands.put("r:0:0:0", 1);
		state.npcOwnsResourceLand = true;
		state.explored.put(ruler, Set.of("s:0:0:0", "r:0:0:0"));
		KingdomKnowledge.revealAround(state, ruler, -40, 900);
		return state;
	}

	private static <T> T roundTrip(Codec<T> codec, DynamicOps<Object> ops, T value) {
		Object encoded = codec.encodeStart(ops, value).getOrThrow();
		return codec.parse(ops, encoded).getOrThrow();
	}

	@Test
	@SuppressWarnings("unchecked")
	void fullStateRoundTripsThroughJson() {
		CivWorldState state = fullState();
		DynamicOps<Object> ops = (DynamicOps<Object>) (DynamicOps<?>) JsonOps.INSTANCE;
		assertEquals(state, roundTrip(StateCodecs.STATE, ops, state));
	}

	@Test
	@SuppressWarnings("unchecked")
	void fullStateRoundTripsThroughNbt() {
		CivWorldState state = fullState();
		DynamicOps<Object> ops = (DynamicOps<Object>) (DynamicOps<?>) NbtOps.INSTANCE;
		assertEquals(state, roundTrip(StateCodecs.STATE, ops, state));
	}

	@Test
	@SuppressWarnings("unchecked")
	void outpostLinkRoundTrips() {
		Village outpost = new Village(4, "Outpost", new Pos(500, 64, 0), 9L);
		outpost.kind = VillageKind.OUTPOST;
		outpost.parentId = 1;
		outpost.districtKey = "forest:1:2";
		DynamicOps<Object> ops = (DynamicOps<Object>) (DynamicOps<?>) JsonOps.INSTANCE;
		Village loaded = roundTrip(StateCodecs.VILLAGE, ops, outpost);
		assertEquals(outpost.kind, loaded.kind);
		assertEquals(Integer.valueOf(1), loaded.parentId);
		assertEquals("forest:1:2", loaded.districtKey);
		assertTrue(outpost.sameContent(loaded));
	}

	@Test
	void buildingsThatWaitForLootRoundTripAndAnOldTownHasNone() {
		Village town = new Village(4, "Port", new Pos(500, 64, 0), 9L);
		JsonElement old = StateCodecs.VILLAGE.encodeStart(JsonOps.INSTANCE, town).getOrThrow();
		old.getAsJsonObject().remove("unstocked");
		assertTrue(StateCodecs.VILLAGE.parse(JsonOps.INSTANCE, old).getOrThrow().unstocked.isEmpty());
		town.unstocked.add(7);
		DynamicOps<Object> ops = (DynamicOps<Object>) (DynamicOps<?>) JsonOps.INSTANCE;
		Village loaded = roundTrip(StateCodecs.VILLAGE, ops, town);
		assertEquals(town.unstocked, loaded.unstocked);
		assertTrue(town.sameContent(loaded));
		assertTrue(town.sameContent(town.copy()));
	}

	@Test
	void theFactoryShareIsSavedAndAnOldTownWorksWithNoLoss() {
		Village town = new Village(4, "Port", new Pos(500, 64, 0), 9L);
		town.factoryShare = 0.5;
		JsonElement saved = StateCodecs.VILLAGE.encodeStart(JsonOps.INSTANCE, town).getOrThrow();
		assertEquals(0.5, StateCodecs.VILLAGE.parse(JsonOps.INSTANCE, saved).getOrThrow().factoryShare);
		saved.getAsJsonObject().remove("factory_share");
		Village old = StateCodecs.VILLAGE.parse(JsonOps.INSTANCE, saved).getOrThrow();
		assertEquals(1, old.factoryShare);
		assertFalse(town.sameContent(old));
	}

	@Test
	void pathsRoundTripAndAnOldTownHasNone() {
		Village town = new Village(4, "Port", new Pos(500, 64, 0), 9L);
		JsonElement old = StateCodecs.VILLAGE.encodeStart(JsonOps.INSTANCE, town).getOrThrow();
		old.getAsJsonObject().remove("paths");
		assertTrue(StateCodecs.VILLAGE.parse(JsonOps.INSTANCE, old).getOrThrow().paths.isEmpty());
		town.paths.add(new Pos(600, 64, 1));
		town.paths.add(new Pos(599, 65, 1));
		DynamicOps<Object> ops = (DynamicOps<Object>) (DynamicOps<?>) JsonOps.INSTANCE;
		Village loaded = roundTrip(StateCodecs.VILLAGE, ops, town);
		assertEquals(town.paths, loaded.paths);
		assertTrue(town.sameContent(loaded));
		assertTrue(town.sameContent(town.copy()));
	}

	@Test
	void linkRoundTrips() {
		Link link = new Link(2, 1, LinkKind.RAIL, LinkState.NO_ROUTE, 412);
		link.path.add(new Pos(1, 64, 2));
		link.shipments.add(new Link.Shipment("civilizations:wood", 16, 99L));
		DynamicOps<Object> ops = (DynamicOps<Object>) (DynamicOps<?>) JsonOps.INSTANCE;
		assertEquals(link, roundTrip(StateCodecs.LINK, ops, link));
	}

	@Test
	void longChronicleIsCut() {
		Village village = new Village(1, "A", new Pos(0, 64, 0), 7L);
		for (int i = 0; i < 30; i++) {
			village.chronicle.addLast("entry " + i);
		}
		DynamicOps<Object> ops = (DynamicOps<Object>) (DynamicOps<?>) JsonOps.INSTANCE;
		Village loaded = roundTrip(StateCodecs.VILLAGE, ops, village);
		assertEquals(Village.CHRONICLE_SIZE, loaded.chronicle.size());
		assertEquals("entry 10", loaded.chronicle.getFirst());
		assertEquals("entry 29", loaded.chronicle.getLast());
	}

	@Test
	void missingOptionalFieldsUseDefaults() {
		JsonElement json = JsonParser.parseString(
			"{\"schemaVersion\":2,\"villages\":[{\"id\":1,\"name\":\"A\",\"centre\":[0,64,0],\"seed\":7}]}");
		CivWorldState state = StateCodecs.STATE.parse(JsonOps.INSTANCE, json).getOrThrow();
		assertEquals(1, state.villages.size());
		Village village = state.villages.get(0);
		assertTrue(village.backlog.isEmpty());
		assertEquals(1, village.nextId);
		assertEquals(false, village.autoGrowth);
		assertEquals(null, village.need);
		assertEquals(null, village.growthJobId);
		assertTrue(state.claimedLands.isEmpty());
		assertFalse(state.npcOwnsResourceLand);
	}

	@Test
	void newerSchemaIsRejected() {
		JsonElement json = JsonParser.parseString("{\"schemaVersion\":3}");
		assertTrue(StateCodecs.STATE.parse(JsonOps.INSTANCE, json).result().isEmpty());
	}

	@Test
	void schemaOneIsRefused() {
		JsonElement json = JsonParser.parseString("{\"schemaVersion\":1}");
		assertEquals("This world is from an older version of Civilizations. Make a new world.",
			StateCodecs.STATE.parse(JsonOps.INSTANCE, json).error().orElseThrow().message());
	}

	@Test
	@SuppressWarnings("unchecked")
	void kingdomRoundTrips() {
		Kingdom kingdom = fullState().kingdoms.get(0);
		DynamicOps<Object> json = (DynamicOps<Object>) (DynamicOps<?>) JsonOps.INSTANCE;
		DynamicOps<Object> nbt = (DynamicOps<Object>) (DynamicOps<?>) NbtOps.INSTANCE;
		for (DynamicOps<Object> ops : List.of(json, nbt)) {
			Kingdom loaded = roundTrip(StateCodecs.KINGDOM, ops, kingdom);
			assertEquals("Ashmark", loaded.name);
			assertEquals(4, loaded.colour);
			assertEquals(2, loaded.npcKingId);
			assertEquals(3, loaded.capitalId);
			assertEquals("-1:2", loaded.siteCell);
			assertTrue(kingdom.sameContent(loaded));
		}
	}

	@Test
	void aSaveWithAnnexationsStillLoads() {
		Kingdom kingdom = fullState().kingdoms.get(0);
		var saved = StateCodecs.KINGDOM.encodeStart(JsonOps.INSTANCE, kingdom).getOrThrow().getAsJsonObject();
		saved.addProperty("annexations", 3);
		Kingdom loaded = StateCodecs.strict(StateCodecs.KINGDOM).parse(JsonOps.INSTANCE, saved).getOrThrow();
		assertTrue(kingdom.sameContent(loaded));
	}

	@Test
	void emptyClockDecodesToANotStartedClock() {
		SimClock clock = StateCodecs.CLOCK.parse(JsonOps.INSTANCE, JsonParser.parseString("{}")).getOrThrow();
		assertEquals(new SimClock(), clock);
		assertTrue(!clock.started());
	}

	@Test
	void negativeTreasuryGivesAnErrorResult() {
		JsonElement json = JsonParser.parseString(
			"{\"schemaVersion\":2,\"villages\":[{\"id\":1,\"name\":\"A\",\"centre\":[0,64,0],\"seed\":7,\"treasury\":-5}]}");
		assertTrue(StateCodecs.STATE.parse(JsonOps.INSTANCE, json).error().isPresent());
	}

	@Test
	void strictDecodingRefusesAnUnknownEnumEvenWhenPartlyReadable() {
		JsonElement json = JsonParser.parseString("{\"schemaVersion\":2,\"villages\":["
			+ "{\"id\":1,\"name\":\"A\",\"centre\":[0,64,0],\"seed\":7,"
			+ "\"citizens\":[{\"id\":1,\"name\":\"Ann\",\"job\":\"wizard\"}]},"
			+ "{\"id\":2,\"name\":\"B\",\"centre\":[5,64,0],\"seed\":8}]}");
		var strict = StateCodecs.strict(StateCodecs.STATE).parse(JsonOps.INSTANCE, json);
		assertTrue(strict.error().isPresent());
		assertTrue(strict.resultOrPartial(message -> { }).isEmpty());
	}

	@Test
	void strictDecodingRefusesABadOptionalNeed() {
		JsonElement json = JsonParser.parseString("{\"schemaVersion\":2,\"villages\":["
			+ "{\"id\":1,\"name\":\"A\",\"centre\":[0,64,0],\"seed\":7,\"need\":\"fame\"}]}");
		var strict = StateCodecs.strict(StateCodecs.STATE).parse(JsonOps.INSTANCE, json);
		assertTrue(strict.resultOrPartial(message -> { }).isEmpty());
	}

	@Test
	void strictDecodingKeepsAGoodState() {
		CivWorldState state = fullState();
		var strict = StateCodecs.strict(StateCodecs.STATE);
		Object encoded = strict.encodeStart(JsonOps.INSTANCE, state).getOrThrow();
		assertEquals(state, strict.parse(JsonOps.INSTANCE, (JsonElement) encoded).getOrThrow());
	}

	@Test
	@SuppressWarnings("unchecked")
	void clockRoundTrips() {
		SimClock clock = new SimClock(500, 1200, true, true);
		DynamicOps<Object> ops = (DynamicOps<Object>) (DynamicOps<?>) JsonOps.INSTANCE;
		assertEquals(clock, roundTrip(StateCodecs.CLOCK, ops, clock));
	}

	@Test
	void exploredSetsStayMutableAfterDecoding() {
		CivWorldState state = fullState();
		PlayerRef explorer = state.explored.keySet().iterator().next();
		JsonElement encoded = StateCodecs.STATE.encodeStart(JsonOps.INSTANCE, state).getOrThrow();
		CivWorldState loaded = StateCodecs.STATE.parse(JsonOps.INSTANCE, encoded).getOrThrow();
		assertTrue(KingdomKnowledge.markExplored(loaded, explorer, "9,9"));
		assertTrue(loaded.explored.get(explorer).contains("9,9"));
	}
}
