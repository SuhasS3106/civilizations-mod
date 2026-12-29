package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.sim.construction.Template;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.MinecraftServer;

public final class Templates {
	private record Key(String id, int rotation) {
	}

	private final MinecraftServer server;
	private final Map<Key, Optional<Template>> cache = new ConcurrentHashMap<>();

	public Templates(MinecraftServer server) {
		this.server = server;
	}

	public Optional<Template> get(String id, int rotation) {
		return cache.computeIfAbsent(new Key(id, Math.floorMod(rotation, 4)),
			key -> TemplateLoader.load(server.getStructureManager(), key.id(), key.rotation())
				.map(template -> withInstalledMods(template, key.rotation())));
	}

	private static Template withInstalledMods(Template template, int rotation) {
		return SquareWaystone.isAvailable() ? SquareWaystone.inCentre(template, rotation) : template;
	}

	public void clear() {
		cache.clear();
	}
}
