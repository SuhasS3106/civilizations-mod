package io.github.suhass3106.civilizations.data;

import io.github.suhass3106.civilizations.persist.ArmyLifeCodecs;
import io.github.suhass3106.civilizations.sim.military.tactic.Strategy;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class StrategyDefinitions extends SimplePreparableReloadListener<Map<String, Strategy>> {
	public static final String ID = "strategies";
	private static final Logger LOGGER = LoggerFactory.getLogger(StrategyDefinitions.class);

	private volatile Map<String, Strategy> strategies = Map.of();

	public Map<String, Strategy> strategies() {
		return strategies;
	}

	@Override
	protected Map<String, Strategy> prepare(ResourceManager resources, ProfilerFiller profiler) {
		Map<String, Strategy> loaded = new TreeMap<>();
		MilitaryDefinitions.read(resources, "civ_strategy", ArmyLifeCodecs.STRATEGY, Strategy::id, Identifier::getPath)
			.forEach(strategy -> loaded.put(strategy.id(), strategy));
		return loaded;
	}

	@Override
	protected void apply(Map<String, Strategy> loaded, ResourceManager resources, ProfilerFiller profiler) {
		strategies = Map.copyOf(loaded);
		LOGGER.info("Loaded {} strategies", loaded.size());
	}
}
