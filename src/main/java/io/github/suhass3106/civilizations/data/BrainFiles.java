package io.github.suhass3106.civilizations.data;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.military.brain.BrainSet;
import java.io.InputStream;
import java.util.Optional;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class BrainFiles extends SimplePreparableReloadListener<BrainSet> {
	public static final String ID = "civ_brain";
	private static final Logger LOGGER = LoggerFactory.getLogger(BrainFiles.class);

	private volatile BrainSet brains = BrainSet.EMPTY;

	public BrainSet brains() {
		return brains;
	}

	@Override
	protected BrainSet prepare(ResourceManager resources, ProfilerFiller profiler) {
		return BrainSet.load(name -> {
			Optional<Resource> file = resources.getResource(
				Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, ID + "/" + name + ".bin"));
			return file.isEmpty() ? Optional.<InputStream>empty() : Optional.of(file.get().open());
		}, LOGGER::error);
	}

	@Override
	protected void apply(BrainSet loaded, ResourceManager resources, ProfilerFiller profiler) {
		brains = loaded;
	}
}
