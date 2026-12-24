package io.github.suhass3106.civilizations.data;

import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.persist.CalibrationCodec;
import io.github.suhass3106.civilizations.sim.military.battle.Calibration;
import io.github.suhass3106.civilizations.sim.military.battle.Calibration.ClassValues;
import io.github.suhass3106.civilizations.sim.military.type.WeaponClass;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CalibrationData extends SimplePreparableReloadListener<Calibration> {
	public static final String ID = "calibration";
	private static final Logger LOGGER = LoggerFactory.getLogger(CalibrationData.class);
	private static final Identifier FILE = Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "default");

	private volatile Calibration calibration = Calibration.FIRST;

	public Calibration calibration() {
		return calibration;
	}

	@Override
	protected Calibration prepare(ResourceManager resources, ProfilerFiller profiler) {
		Map<Identifier, Map<WeaponClass, ClassValues>> found = new HashMap<>();
		SimpleJsonResourceReloadListener.scanDirectory(resources, FileToIdConverter.json("civ_calibration"),
			JsonOps.INSTANCE, CalibrationCodec.CALIBRATION, found);
		Map<WeaponClass, ClassValues> file = found.get(FILE);
		if (file == null) {
			LOGGER.error("There is no correct calibration file {}; far battles use the first values", FILE);
			return Calibration.FIRST;
		}
		return new Calibration(file, LOGGER::warn);
	}

	@Override
	protected void apply(Calibration loaded, ResourceManager resources, ProfilerFiller profiler) {
		calibration = loaded;
	}
}
