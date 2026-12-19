package io.github.suhass3106.civilizations.world;

import io.github.suhass3106.civilizations.config.ReputationAmounts;
import io.github.suhass3106.civilizations.persist.StateCodecs;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.KingdomSettings;
import io.github.suhass3106.civilizations.sim.reputation.ReputationEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.SavedDataStorage;

public final class TimeDriverGameTest {
	private static final int DAY = 24000;
	private static final int SETTLE_TICKS = 2;
	private static final int DAWN_VILLAGE_ID = 9200;
	private static final List<Path> TEMP_FOLDERS = new CopyOnWriteArrayList<>();

	private static Village ruledVillageWithTwoBuilders() {
		return ruledVillageWithTwoBuilders(1);
	}

	private static Village ruledVillageWithTwoBuilders(int id) {
		Village village = new Village(id, "Ashford", new Pos(0, 64, 0), 42L);
		village.taxRate = 1.0;
		for (int i = 0; i < 2; i++) {
			Citizen builder = new Citizen(village.newId(), "Builder " + i, false, false);
			builder.job = Job.BUILDER;
			builder.jobOverride = Job.BUILDER;
			village.citizens.add(builder);
		}
		return village;
	}

	private static Path tempFolder(String prefix) throws IOException {
		Path folder = Files.createTempDirectory(prefix);
		TEMP_FOLDERS.add(folder);
		return folder;
	}

	private static void deleteTree(Path folder) throws IOException {
		try (Stream<Path> walk = Files.walk(folder)) {
			for (Path path : walk.sorted(Comparator.reverseOrder()).toList()) {
				Files.delete(path);
			}
		}
	}

	@GameTest(setupTicks = 300)
	public void temporaryFoldersAreDeleted(GameTestHelper context) throws IOException {
		for (Path folder : List.copyOf(TEMP_FOLDERS)) {
			deleteTree(folder);
			TEMP_FOLDERS.remove(folder);
		}
		context.succeed();
	}

	private static Holder<WorldClock> overworldClock(MinecraftServer server) {
		return server.registryAccess().get(WorldClocks.OVERWORLD).orElseThrow();
	}

	private static void runDaysThenCheck(GameTestHelper context, int days) {
		MinecraftServer server = context.getLevel().getServer();
		CivServer civ = CivServer.get(server);
		civ.clock().resume();
		Village own = ruledVillageWithTwoBuilders(DAWN_VILLAGE_ID + days);
		civ.state().villages.add(own);
		CivWorldState expected = new CivWorldState();
		expected.villages.add(own.copy());
		expected.lastTick = civ.state().lastTick;
		long balanceBefore = own.treasury.balance();
		long lastTickBefore = civ.state().lastTick;

		server.clockManager().addTicks(overworldClock(server), days * DAY);

		int settle = days + SETTLE_TICKS;
		context.runAfterDelay(settle, () -> {
			try {
				CivWorldState actual = civ.state();
				long gained = actual.lastTick - lastTickBefore;
				long daysRun = Math.floorDiv(actual.lastTick, DAY) - Math.floorDiv(lastTickBefore, DAY);
				context.assertTrue(gained >= days * DAY && gained < days * DAY + 2 * settle, "ticks gained: " + gained);
				context.assertValueEqual(daysRun, (long) days, "daily steps run");
				new Simulation(civ.config()).advance(expected, actual.lastTick);
				context.assertValueEqual(own, expected.villages.get(0), "village after the clock moved");
				long balanceAfter = own.treasury.balance();
				context.assertTrue(balanceAfter > balanceBefore, "treasury went up: " + balanceBefore + " to " + balanceAfter);
			} finally {
				civ.state().villages.remove(own);
			}
			context.succeed();
		});
	}

	@GameTest(environment = "civilizations:daylight_off", setupTicks = 0, maxTicks = 100)
	public void simulationClockRunsWhenTheDaylightCycleIsOff(GameTestHelper context) {
		MinecraftServer server = context.getLevel().getServer();
		GameRules rules = server.overworld().getGameRules();
		CivServer civ = CivServer.get(server);
		civ.clock().resume();
		rules.set(GameRules.ADVANCE_TIME, false, server);
		long clockBefore = server.overworld().getOverworldClockTime();
		long simBefore = civ.clock().lastWorld();
		context.runAfterDelay(30, () -> {
			try {
				context.assertValueEqual(server.overworld().getOverworldClockTime(), clockBefore, "world clock");
				long moved = civ.clock().lastWorld() - simBefore;
				context.assertTrue(moved >= 25 && moved <= 31, "simulation moved " + moved + " ticks");
			} finally {
				rules.set(GameRules.ADVANCE_TIME, true, server);
			}
			context.succeed();
		});
	}

	@GameTest(setupTicks = 0)
	public void dawnRunsDailyStepOnce(GameTestHelper context) {
		runDaysThenCheck(context, 1);
	}

	@GameTest(setupTicks = 10)
	public void sleepSkipCountsEachDawnOnce(GameTestHelper context) {
		runDaysThenCheck(context, 3);
	}

	@GameTest(setupTicks = 2700, maxTicks = 100)
	public void bigClockJumpRunsOneDayPerTick(GameTestHelper context) {
		MinecraftServer server = context.getLevel().getServer();
		CivServer civ = CivServer.get(server);
		civ.clock().resume();
		long lastTickBefore = civ.state().lastTick;
		server.clockManager().addTicks(overworldClock(server), 10 * DAY);
		context.runAfterDelay(1, () -> {
			long gained = civ.state().lastTick - lastTickBefore;
			context.assertTrue(gained <= DAY + 4, "ticks gained after one tick: " + gained);
		});
		context.runAfterDelay(20, () -> {
			long gained = civ.state().lastTick - lastTickBefore;
			context.assertTrue(gained >= 10 * DAY, "ticks gained after 20 ticks: " + gained);
			context.succeed();
		});
	}

	@GameTest(setupTicks = 20)
	public void stateSurvivesSaveAndLoad(GameTestHelper context) throws IOException {
		MinecraftServer server = context.getLevel().getServer();
		Path folder = tempFolder("civilizations-save");
		CivSavedData saved;
		try (SavedDataStorage first = new SavedDataStorage(folder, server.getFixerUpper(), server.registryAccess())) {
			saved = first.computeIfAbsent(CivSavedData.TYPE);
			saved.state().villages.add(ruledVillageWithTwoBuilders());
			saved.state().lastTick = 12345;
			saved.clock().simTime(100);
			saved.clock().advance(7);
			saved.setDirty();
			first.saveAndJoin();
		}
		context.assertTrue(Files.exists(folder.resolve("civilizations").resolve("state.dat")), "state.dat written");
		try (SavedDataStorage second = new SavedDataStorage(folder, server.getFixerUpper(), server.registryAccess())) {
			CivSavedData loaded = CivSavedData.load(second, folder);
			context.assertValueEqual(loaded.state(), saved.state(), "state after load");
			context.assertValueEqual(loaded.clock(), saved.clock(), "clock after load");
		}
		context.succeed();
	}

	@GameTest(setupTicks = 30)
	public void unreadableSaveFileIsNotReplaced(GameTestHelper context) throws IOException {
		MinecraftServer server = context.getLevel().getServer();
		Path folder = tempFolder("civilizations-bad-save");
		Path file = folder.resolve("civilizations").resolve("state.dat");
		Files.createDirectories(file.getParent());
		CompoundTag broken = new CompoundTag();
		broken.putInt("DataVersion", 1343);
		broken.put("data", new CompoundTag());
		NbtIo.writeCompressed(broken, file);
		long sizeBefore = Files.size(file);
		boolean refused = false;
		try (SavedDataStorage storage = new SavedDataStorage(folder, server.getFixerUpper(), server.registryAccess())) {
			CivSavedData.load(storage, folder);
		} catch (IllegalStateException e) {
			refused = true;
		}
		context.assertTrue(refused, "load refuses to replace an unreadable file");
		context.assertValueEqual(Files.size(file), sizeBefore, "file size after refused load");
		context.succeed();
	}

	private static Path writeSave(Path folder, Tag state, Tag clockOrNull) throws IOException {
		Path file = folder.resolve("civilizations").resolve("state.dat");
		Files.createDirectories(file.getParent());
		CompoundTag data = new CompoundTag();
		data.put("state", state);
		if (clockOrNull != null) {
			data.put("clock", clockOrNull);
		}
		CompoundTag root = new CompoundTag();
		root.putInt("DataVersion", SharedConstants.getCurrentVersion().dataVersion().version());
		root.put("data", data);
		NbtIo.writeCompressed(root, file);
		return file;
	}

	private static Tag encodedState(CivWorldState state) {
		return StateCodecs.STATE.encodeStart(NbtOps.INSTANCE, state).getOrThrow();
	}

	@GameTest(setupTicks = 50)
	public void partlyBadSaveIsNotReplaced(GameTestHelper context) throws IOException {
		MinecraftServer server = context.getLevel().getServer();
		Path folder = tempFolder("civilizations-partly-bad-save");
		CivWorldState state = new CivWorldState();
		state.villages.add(ruledVillageWithTwoBuilders());
		Village second = new Village(2, "Birchwood", new Pos(100, 64, 100), 43L);
		state.villages.add(second);
		CompoundTag encoded = (CompoundTag) encodedState(state);
		encoded.getListOrEmpty("villages").getCompoundOrEmpty(0).getListOrEmpty("citizens")
			.getCompoundOrEmpty(0).putString("job", "wizard");
		Path file = writeSave(folder, encoded, null);
		byte[] before = Files.readAllBytes(file);
		boolean refused = false;
		try (SavedDataStorage storage = new SavedDataStorage(folder, server.getFixerUpper(), server.registryAccess())) {
			CivSavedData.load(storage, folder);
		} catch (IllegalStateException e) {
			refused = true;
		}
		context.assertTrue(refused, "load refuses a save with one unreadable citizen");
		context.assertTrue(Arrays.equals(Files.readAllBytes(file), before), "file content after refused load");
		context.succeed();
	}

	@GameTest(setupTicks = 60)
	public void saveWithoutClockContinuesFromLastTick(GameTestHelper context) throws IOException {
		MinecraftServer server = context.getLevel().getServer();
		Path folder = tempFolder("civilizations-no-clock-save");
		CivWorldState state = new CivWorldState();
		state.villages.add(ruledVillageWithTwoBuilders());
		state.lastTick = 5000;
		writeSave(folder, encodedState(state), null);
		try (SavedDataStorage storage = new SavedDataStorage(folder, server.getFixerUpper(), server.registryAccess())) {
			CivSavedData loaded = CivSavedData.load(storage, folder);
			context.assertValueEqual(loaded.state(), state, "state after load");
			context.assertValueEqual(loaded.clock().simTime(100), 5000L, "sim time at the first reading");
			context.assertValueEqual(loaded.clock().simTime(101), 5001L, "sim time one tick later");
		}
		context.succeed();
	}

	@GameTest(setupTicks = 70)
	public void productionConfigMatchesTheDefaults(GameTestHelper context) {
		CivServer civ = CivServer.get(context.getLevel().getServer());
		context.assertValueEqual(civ.config(), SimConfig.defaults(), "sim config");
		ReputationAmounts amounts = civ.reputationAmounts();
		context.assertValueEqual(amounts, new ReputationAmounts(2, 5, 3, -10, -50, -30, -5), "reputation amounts");
		context.assertValueEqual(amounts.amount(ReputationEvent.TRADE), 2, "trade");
		context.assertValueEqual(amounts.amount(ReputationEvent.GOLEM_REPAIR), 5, "golem repair");
		context.assertValueEqual(amounts.amount(ReputationEvent.SURFACE_MOB_KILL), 3, "surface mob kill");
		context.assertValueEqual(amounts.amount(ReputationEvent.HURT_VILLAGER), -10, "hurt villager");
		context.assertValueEqual(amounts.amount(ReputationEvent.KILL_VILLAGER), -50, "kill villager");
		context.assertValueEqual(amounts.amount(ReputationEvent.KILL_GOLEM), -30, "kill golem");
		context.assertValueEqual(amounts.amount(ReputationEvent.TAKE_FROM_CONTAINER), -5, "take from container");
		context.assertValueEqual(civ.kingdomSettings(), KingdomSettings.defaults(), "kingdom settings");
		context.assertValueEqual(civ.withdrawStack(), 64, "withdraw stack");
		context.succeed();
	}

	@GameTest(setupTicks = 40)
	public void savedDataLivesInTheWorldDataFolder(GameTestHelper context) {
		MinecraftServer server = context.getLevel().getServer();
		CivServer civ = CivServer.get(server);
		civ.markDirty();
		server.getDataStorage().saveAndJoin();
		Path file = server.getWorldPath(LevelResource.DATA).resolve("civilizations").resolve("state.dat");
		context.assertTrue(Files.exists(file), "state.dat exists in the world data folder: " + file);
		context.assertTrue(server.getDataStorage().get(CivSavedData.TYPE).state() == civ.state(), "holder uses the stored data");
		context.succeed();
	}
}
