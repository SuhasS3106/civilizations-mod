package io.github.suhass3106.civilizations.persist;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.sim.economy.EnergySources;
import io.github.suhass3106.civilizations.sim.military.type.EraType;
import io.github.suhass3106.civilizations.sim.military.type.LoadedCatalog;
import io.github.suhass3106.civilizations.sim.military.type.OrderType;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import io.github.suhass3106.civilizations.sim.world.DepositType;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

public final class TestCatalogs {
	private static final Path REAL = Path.of("src/main/resources/data/civilizations");
	private static final Path TEST_PACK = Path.of("src/test/resources/data/testpack");

	private TestCatalogs() {
	}

	public static LoadedCatalog real(Consumer<String> errors) {
		return new LoadedCatalog(units(REAL), weapons(REAL), orders(), eras(), errors);
	}

	public static LoadedCatalog real() {
		return real(error -> { });
	}

	public static LoadedCatalog withTestPack(Consumer<String> errors) {
		return new LoadedCatalog(join(units(REAL), units(TEST_PACK)), join(weapons(REAL), weapons(TEST_PACK)), orders(),
			eras(), errors);
	}

	public static List<UnitType> units(Path pack) {
		return all(pack.resolve("civ_unit"), MilitaryTypeCodecs.UNIT);
	}

	public static List<UnitType> testUnits() {
		return units(TEST_PACK);
	}

	public static List<WeaponType> weapons(Path pack) {
		return all(pack.resolve("civ_weapon"), WeaponCodecs.WEAPON);
	}

	public static List<OrderType> orders() {
		return all(REAL.resolve("civ_order"), MilitaryTypeCodecs.ORDER);
	}

	public static List<EraType> eras() {
		return all(REAL.resolve("civ_era"), MilitaryTypeCodecs.ERA);
	}

	public static EnergySources energySources() {
		return EnergySources.of(all(REAL.resolve("civ_energy"), EnergyCodecs.SOURCE));
	}

	public static EnergySources energySourcesWithTestPack() {
		return EnergySources.of(join(energySources().all(), all(TEST_PACK.resolve("civ_energy"), EnergyCodecs.SOURCE)));
	}

	public static List<DepositType> deposits() {
		return all(REAL.resolve("civ_deposit"), DepositCodecs.TYPE);
	}

	public static JsonObject json(Path file) {
		try {
			return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static <T> List<T> all(Path directory, Codec<T> codec) {
		try (Stream<Path> files = Files.list(directory)) {
			return files.sorted().map(file -> codec.parse(JsonOps.INSTANCE, json(file)).getOrThrow()).toList();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static <T> List<T> join(List<T> first, List<T> second) {
		List<T> all = new ArrayList<>(first);
		all.addAll(second);
		return all;
	}
}
