package io.github.suhass3106.civilizations.data;

import io.github.suhass3106.civilizations.persist.WeaponCodecs;
import io.github.suhass3106.civilizations.sim.military.gun.GunStats;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class WeaponDefinitions extends SimpleJsonResourceReloadListener<GunStats> {
	public static final String DIRECTORY = "civ_weapon";
	private static final Logger LOGGER = LoggerFactory.getLogger(WeaponDefinitions.class);

	private volatile Map<String, GunStats> byId = Map.of();

	public WeaponDefinitions() {
		super(WeaponCodecs.GUN, FileToIdConverter.json(DIRECTORY));
	}

	public Optional<GunStats> get(String id) {
		return Optional.ofNullable(byId.get(id));
	}

	@Override
	protected void apply(Map<Identifier, GunStats> loaded, ResourceManager resourceManager, ProfilerFiller profiler) {
		Map<String, GunStats> next = new HashMap<>();
		loaded.forEach((file, gun) -> {
			if (gun.id().equals(file.toString())) {
				next.put(gun.id(), gun);
			} else {
				LOGGER.error("Weapon {} declares the id {}; skipped", file, gun.id());
			}
		});
		byId = Map.copyOf(next);
		LOGGER.info("Loaded {} weapons", byId.size());
	}
}
