package io.github.suhass3106.civilizations.data;

import io.github.suhass3106.civilizations.persist.DepositCodecs;
import io.github.suhass3106.civilizations.sim.world.DepositType;
import java.util.List;
import java.util.Locale;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class DepositDefinitions extends SimplePreparableReloadListener<List<DepositType>> {
	public static final String ID = "deposits";
	private static final Logger LOGGER = LoggerFactory.getLogger(DepositDefinitions.class);

	private volatile List<DepositType> types = List.of();

	public List<DepositType> types() {
		return types;
	}

	@Override
	protected List<DepositType> prepare(ResourceManager resources, ProfilerFiller profiler) {
		return MilitaryDefinitions.read(resources, "civ_deposit", DepositCodecs.TYPE,
			type -> type.kind().name().toLowerCase(Locale.ROOT), Identifier::getPath);
	}

	@Override
	protected void apply(List<DepositType> loaded, ResourceManager resources, ProfilerFiller profiler) {
		types = List.copyOf(loaded);
		LOGGER.info("Loaded {} types of deposit", loaded.size());
	}
}
