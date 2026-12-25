package io.github.suhass3106.civilizations.data;

import io.github.suhass3106.civilizations.persist.EnergyCodecs;
import io.github.suhass3106.civilizations.sim.economy.EnergySources;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class EnergyDefinitions extends SimplePreparableReloadListener<EnergySources> {
	public static final String ID = "energy";
	private static final Logger LOGGER = LoggerFactory.getLogger(EnergyDefinitions.class);

	private volatile EnergySources sources = EnergySources.WOOD_ONLY;

	public EnergySources sources() {
		return sources;
	}

	@Override
	protected EnergySources prepare(ResourceManager resources, ProfilerFiller profiler) {
		return EnergySources.of(MilitaryDefinitions.read(resources, "civ_energy", EnergyCodecs.SOURCE,
			source -> Identifier.parse(source.item()).getPath(), Identifier::getPath));
	}

	@Override
	protected void apply(EnergySources loaded, ResourceManager resources, ProfilerFiller profiler) {
		sources = loaded;
		LOGGER.info("Loaded {} energy sources", loaded.all().size());
	}
}
