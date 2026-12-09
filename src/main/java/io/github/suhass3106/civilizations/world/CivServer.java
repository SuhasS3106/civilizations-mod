package io.github.suhass3106.civilizations.world;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.config.CivConfig;
import io.github.suhass3106.civilizations.data.BuildingDefinitions;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.SimClock;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Simulation;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

public final class CivServer {
	private static final Map<MinecraftServer, CivServer> INSTANCES = new ConcurrentHashMap<>();

	private final CivSavedData data;
	private final SimConfig config;
	private final Simulation simulation;
	private final Set<UUID> overlayPlayers = ConcurrentHashMap.newKeySet();

	private CivServer(CivSavedData data, SimConfig config) {
		this.data = data;
		this.config = config;
		this.simulation = new Simulation(config);
	}

	public static void register() {
		ServerLifecycleEvents.SERVER_STARTED.register(CivServer::start);
		ServerLifecycleEvents.SERVER_STOPPED.register(INSTANCES::remove);
	}

	public static CivServer get(MinecraftServer server) {
		CivServer civ = INSTANCES.get(server);
		if (civ == null) {
			throw new IllegalStateException("The civilizations state is not loaded for this server");
		}
		return civ;
	}

	private static void start(MinecraftServer server) {
		CivSavedData data = CivSavedData.load(server.getDataStorage(), server.getWorldPath(LevelResource.DATA));
		INSTANCES.put(server, new CivServer(data, simConfig(CivilizationsMod.CONFIG)));
	}

	public CivWorldState state() {
		return data.state();
	}

	public BuildingDefinitions definitions() {
		return CivilizationsMod.DEFINITIONS;
	}

	public SimClock clock() {
		return data.clock();
	}

	public SimConfig config() {
		return config;
	}

	public Simulation simulation() {
		return simulation;
	}

	public Set<UUID> overlayPlayers() {
		return overlayPlayers;
	}

	public void markDirty() {
		data.setDirty();
	}

	private static SimConfig simConfig(CivConfig c) {
		return new SimConfig(
			c.taxBase(),
			c.employedMultiplier(),
			c.wagePerEmployed(),
			c.upkeepPerBuilding(),
			c.foodPerFarmerField(),
			c.foodPerCitizen(),
			c.labourPerBuilderStep(),
			c.strikeThreshold(),
			c.emigrationThreshold(),
			c.strikeFraction(),
			c.approvalDriftPerStep(),
			new SimConfig.ApprovalWeights(
				c.approvalWeights.food(),
				c.approvalWeights.beds(),
				c.approvalWeights.employment(),
				c.approvalWeights.tax(),
				c.approvalWeights.events()
			),
			c.eventDecayDays(),
			c.demolitionRefund(),
			c.emeraldRate(),
			c.coronationGrant(),
			c.reputationThreshold(),
			c.reputationDecayDays(),
			c.stockpileBaseCapacity(),
			c.catchUpBlocksPerTick(),
			c.tradeLevyPerTrader(),
			c.initialBuildRadius()
		);
	}
}
