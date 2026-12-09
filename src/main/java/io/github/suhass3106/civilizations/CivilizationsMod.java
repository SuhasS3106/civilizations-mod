package io.github.suhass3106.civilizations;

import io.github.suhass3106.civilizations.config.CivConfig;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.TimeDriver;
import net.fabricmc.api.ModInitializer;

public final class CivilizationsMod implements ModInitializer {
	public static final String MOD_ID = "civilizations";
	public static final CivConfig CONFIG = CivConfig.createAndLoad();

	@Override
	public void onInitialize() {
		CivServer.register();
		TimeDriver.register();
	}
}
