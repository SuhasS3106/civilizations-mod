package io.github.suhass3106.civilizations.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.military.WornItems;
import io.github.suhass3106.civilizations.persist.MilitaryTypeCodecs;
import io.github.suhass3106.civilizations.persist.WeaponCodecs;
import io.github.suhass3106.civilizations.sim.military.gun.GunStats;
import io.github.suhass3106.civilizations.sim.military.type.EraType;
import io.github.suhass3106.civilizations.sim.military.type.LoadedCatalog;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.OrderType;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class MilitaryDefinitions extends SimplePreparableReloadListener<LoadedCatalog> {
	public static final String ID = "military";
	private static final Logger LOGGER = LoggerFactory.getLogger(MilitaryDefinitions.class);

	private volatile LoadedCatalog catalog = LoadedCatalog.EMPTY;

	public MilitaryCatalog catalog() {
		return catalog;
	}

	public Optional<GunStats> gun(String weaponId) {
		return catalog.weapon(weaponId).flatMap(WeaponType::gun);
	}

	@Override
	protected LoadedCatalog prepare(ResourceManager resources, ProfilerFiller profiler) {
		return new LoadedCatalog(
			read(resources, "civ_unit", MilitaryTypeCodecs.UNIT, UnitType::id, Identifier::toString),
			read(resources, "civ_weapon", WeaponCodecs.WEAPON, WeaponType::id, Identifier::toString),
			read(resources, "civ_order", MilitaryTypeCodecs.ORDER, OrderType::id, Identifier::getPath),
			read(resources, "civ_era", MilitaryTypeCodecs.ERA, EraType::id, Identifier::getPath),
			LOGGER::error, WornItems::of);
	}

	private static <T> List<T> read(ResourceManager resources, String directory, Codec<T> codec, Function<T, String> id,
			Function<Identifier, String> expected) {
		Map<Identifier, T> found = new HashMap<>();
		SimpleJsonResourceReloadListener.scanDirectory(resources, FileToIdConverter.json(directory), JsonOps.INSTANCE,
			codec, found);
		List<T> correct = new ArrayList<>();
		found.forEach((file, type) -> {
			if (id.apply(type).equals(expected.apply(file))) {
				correct.add(type);
			} else {
				LOGGER.error("The file {} in {} declares the id {}; skipped", file, directory, id.apply(type));
			}
		});
		return correct;
	}

	@Override
	protected void apply(LoadedCatalog loaded, ResourceManager resources, ProfilerFiller profiler) {
		catalog = loaded;
		LOGGER.info("Loaded {} military units", loaded.units().size());
	}
}
