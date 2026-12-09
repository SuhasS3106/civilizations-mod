package io.github.suhass3106.civilizations.world;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Village;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.SavedDataStorage;

public final class TimeDriverGameTest {
	private static final int DAY = 24000;
	private static final int SETTLE_TICKS = 2;

	private static Village ruledVillageWithTwoBuilders() {
		Village village = new Village(1, "Ashford", new Pos(0, 64, 0), 42L);
		village.status = Village.Status.RULED;
		village.taxRate = 1.0;
		for (int i = 0; i < 2; i++) {
			Citizen builder = new Citizen(village.newId(), "Builder " + i, false, false);
			builder.job = Job.BUILDER;
			builder.jobOverride = Job.BUILDER;
			village.citizens.add(builder);
		}
		return village;
	}

	private static Holder<WorldClock> overworldClock(MinecraftServer server) {
		return server.registryAccess().get(WorldClocks.OVERWORLD).orElseThrow();
	}

	private static void runDaysThenCheck(GameTestHelper context, int days) {
		MinecraftServer server = context.getLevel().getServer();
		CivServer civ = CivServer.get(server);
		civ.state().kingdoms.clear();
		civ.state().villages.clear();
		civ.state().villages.add(ruledVillageWithTwoBuilders());
		CivWorldState expected = civ.state().copy();
		long balanceBefore = civ.state().villages.get(0).treasury.balance();
		long dayNumberBefore = Math.floorDiv(civ.state().lastTick, DAY);

		server.clockManager().addTicks(overworldClock(server), days * DAY);

		context.runAfterDelay(SETTLE_TICKS, () -> {
			CivWorldState actual = civ.state();
			long daysRun = Math.floorDiv(actual.lastTick, DAY) - dayNumberBefore;
			context.assertTrue(daysRun >= days, "daily steps run: " + daysRun + ", wanted at least " + days);
			new Simulation(civ.config()).advance(expected, actual.lastTick);
			context.assertValueEqual(actual, expected, "state after the clock moved");
			long balanceAfter = actual.villages.get(0).treasury.balance();
			context.assertTrue(balanceAfter > balanceBefore, "treasury went up: " + balanceBefore + " to " + balanceAfter);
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

	@GameTest(setupTicks = 20)
	public void stateSurvivesSaveAndLoad(GameTestHelper context) throws IOException {
		MinecraftServer server = context.getLevel().getServer();
		Path folder = Files.createTempDirectory("civilizations-save");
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
		Path folder = Files.createTempDirectory("civilizations-bad-save");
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
