package io.github.suhass3106.civilizations.world;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.citizen.CitizenBodies;
import io.github.suhass3106.civilizations.construction.DailyLosses;
import io.github.suhass3106.civilizations.sim.construction.NearWork;
import io.github.suhass3106.civilizations.sim.construction.SiteClaims;
import io.github.suhass3106.civilizations.config.CivConfig;
import io.github.suhass3106.civilizations.construction.Templates;
import io.github.suhass3106.civilizations.construction.WorldRoads;
import io.github.suhass3106.civilizations.sim.construction.ExecutionSettings;
import io.github.suhass3106.civilizations.config.ConfigMapping;
import io.github.suhass3106.civilizations.config.ReputationAmounts;
import io.github.suhass3106.civilizations.data.BuildingDefinitions;
import io.github.suhass3106.civilizations.growth.DockSearches;
import io.github.suhass3106.civilizations.rail.RailWorkQueue;
import io.github.suhass3106.civilizations.rail.TrainBodies;
import io.github.suhass3106.civilizations.realm.MapTiles;
import io.github.suhass3106.civilizations.realm.ViewSync;
import io.github.suhass3106.civilizations.realm.WorldForecast;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.kingdom.KingdomSettings;
import io.github.suhass3106.civilizations.sim.kingdom.NpcResourceLand;
import io.github.suhass3106.civilizations.military.Garrisons;
import io.github.suhass3106.civilizations.military.battle.HitRecorder;
import io.github.suhass3106.civilizations.military.battle.NearBattles;
import io.github.suhass3106.civilizations.military.body.SoldierBodies;
import io.github.suhass3106.civilizations.military.craft.CraftBodies;
import io.github.suhass3106.civilizations.military.craft.WreckDisplay;
import io.github.suhass3106.civilizations.military.news.TelegraphPoles;
import io.github.suhass3106.civilizations.sim.rail.RailMaintenance;
import io.github.suhass3106.civilizations.military.siege.Mines;
import io.github.suhass3106.civilizations.military.craft.SeaWatch;
import io.github.suhass3106.civilizations.military.portal.NetherRoads;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.CombatValues;
import io.github.suhass3106.civilizations.sim.military.UnknownTypes;
import io.github.suhass3106.civilizations.sim.military.battle.BattleRules;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.military.news.KnownVillages;
import io.github.suhass3106.civilizations.sim.military.news.PlayerPlaces;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import io.github.suhass3106.civilizations.sim.SimClock;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.WorldTimeFollower;
import io.github.suhass3106.civilizations.network.EdgeView;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.sim.construction.BuildingEffects;
import io.github.suhass3106.civilizations.sim.research.Research;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CivServer {
	private static final Logger LOGGER = LoggerFactory.getLogger(CivServer.class);
	private static final Map<MinecraftServer, CivServer> INSTANCES = new ConcurrentHashMap<>();

	private final CivSavedData data;
	private final SimConfig config;
	private final RailSettings railSettings;
	private final ReputationAmounts reputationAmounts;
	private final KingdomSettings kingdomSettings;
	private final int withdrawStack;
	private final int overlayMaxParticlesPerTick;
	private final Simulation simulation;
	private final WorldTimeFollower timeFollower = new WorldTimeFollower();
	private final Set<UUID> overlayPlayers = ConcurrentHashMap.newKeySet();
	private boolean debugEverything;

	private final Templates templates;
	private final WorldRoads roads;
	private final int visibleRadius;
	private final ExecutionSettings executionSettings;
	private final int bodyRespawnDelayTicks;
	private final int builderGraceTicks;
	private final int catchUpGraceTicks;
	private final double builderReach;
	private final int swingTicks;
	private final double builderEyeReach;
	private final Map<Integer, SiteClaims> siteClaims = new ConcurrentHashMap<>();
	private final Set<Integer> rushedSites = ConcurrentHashMap.newKeySet();
	private final RailWorkQueue railWorkQueue = new RailWorkQueue();
	private final DockSearches dockSearches = new DockSearches();
	private final DailyLosses dailyLosses = new DailyLosses();
	private final TrainBodies trainBodies = new TrainBodies();
	private final Map<Integer, NearWork> railNearWork = new ConcurrentHashMap<>();
	private final Map<Integer, EdgeView> railSent = new HashMap<>();
	private final Set<ChunkKey> railLoadedChunks = ConcurrentHashMap.newKeySet();
	private final Set<Integer> railResumes = ConcurrentHashMap.newKeySet();
	private final CitizenBodies bodies = new CitizenBodies();
	private final Garrisons garrisons = new Garrisons();
	private final SoldierBodies soldierBodies = new SoldierBodies();
	private final CraftBodies craftBodies = new CraftBodies();
	private final Mines mines = new Mines();
	private final SeaWatch seaWatch = new SeaWatch();
	private final NetherRoads netherRoads;
	private final NearBattles nearBattles = new NearBattles();
	private final HitRecorder hitRecorder = new HitRecorder();
	private final ViewSync viewSync = new ViewSync();
	private final KnownVillages knownVillages = new KnownVillages();
	private final MapTiles mapTiles = new MapTiles();
	private final KingdomActivation kingdomActivation = new KingdomActivation();
	private final TerritoryService territory = new TerritoryService();
	private final DepositTiles deposits = new DepositTiles();
	private final ExecutorService planningPool = newPlanningPool();
	private final ExecutorService territoryPool = newTerritoryPool();
	private final ExecutorService forecastPool = newForecastPool();
	private final WorldForecast forecast = new WorldForecast(forecastPool);
	private final AtomicBoolean planningStopped = new AtomicBoolean();
	private volatile Executor planningExecutor = planningPool;

	private CivServer(MinecraftServer server, CivSavedData data, CivConfig settings) {
		this.data = data;
		this.templates = new Templates(server);
		this.roads = new WorldRoads(Set.copyOf(settings.pathBlocks()));
		this.visibleRadius = settings.visibleRadius();
		this.bodyRespawnDelayTicks = settings.bodyRespawnDelayTicks();
		this.builderGraceTicks = settings.builderGraceTicks();
		this.catchUpGraceTicks = settings.catchUpGraceTicks();
		this.builderReach = settings.builderReach();
		this.builderEyeReach = settings.builderEyeReach();
		this.swingTicks = settings.swingTicks();
		this.executionSettings = ConfigMapping.executionSettings(settings);
		this.config = ConfigMapping.simConfig(settings);
		this.railSettings = ConfigMapping.railSettings(settings);
		this.reputationAmounts = ConfigMapping.reputationAmounts(settings);
		this.kingdomSettings = ConfigMapping.kingdomSettings(settings);
		this.withdrawStack = settings.withdrawStack();
		this.overlayMaxParticlesPerTick = settings.overlayMaxParticlesPerTick();
		this.simulation = new Simulation(config, railSettings, kingdomSettings, CivServer::battleRules,
			CivilizationsMod.TOPICS::tree, CivilizationsMod.GUNS::shop);
		this.netherRoads = new NetherRoads(server);
		this.simulation.setNetherRoadSize(netherRoads::size);
		this.simulation.setRoutePlanner(new LandRoutes(server));
		this.simulation.setEnergySources(CivilizationsMod.ENERGY::sources);
		this.simulation.setPlayerPlaces(new PlayerPlaces() {
			@Override
			public Optional<Vec3d> of(PlayerRef player) {
				return Optional.ofNullable(server.getPlayerList())
					.flatMap(list -> Optional.ofNullable(list.getPlayer(player.id())))
					.filter(online -> online.level() == server.overworld())
					.map(online -> new Vec3d(online.getX(), online.getY(), online.getZ()));
			}

			@Override
			public boolean isOnline(PlayerRef player) {
				return Optional.ofNullable(server.getPlayerList())
					.map(list -> list.getPlayer(player.id()) != null)
					.orElse(false);
			}
		});
	}

	public static void register() {
		ServerLifecycleEvents.SERVER_STARTED.register(CivServer::start);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			CivServer civ = INSTANCES.remove(server);
			if (civ != null) {
				civ.stopPlanning();
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
			find(server).ifPresent(civ -> civ.overlayPlayers().remove(handler.getPlayer().getUUID())));
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) -> {
			CivServer civ = INSTANCES.get(server);
			if (civ != null) {
				civ.templates.clear();
				civ.netherRoads.clear();
				civ.followTheData();
				if (RailMaintenance.migrateIfNeeded(civ.state())) {
					civ.markDirty();
				}
			}
		});
	}

	public static CivServer get(MinecraftServer server) {
		CivServer civ = INSTANCES.get(server);
		if (civ == null) {
			throw new IllegalStateException("The civilizations state is not loaded for this server");
		}
		return civ;
	}

	private static void start(MinecraftServer server) {
		KingdomSettings kingdomSettings = ConfigMapping.kingdomSettings(CivilizationsMod.CONFIG);
		boolean defaultNpcOwns = switch (kingdomSettings.npcOwnsResourceLand()) {
			case ON -> true;
			case OFF -> false;
			case AUTO -> !server.isDedicatedServer();
		};
		CivSavedData data = CivSavedData.load(server.getDataStorage(), server.getWorldPath(LevelResource.DATA),
			defaultNpcOwns);
		CivServer civ = new CivServer(server, data, CivilizationsMod.CONFIG);
		INSTANCES.put(server, civ);
		civ.followTheData();
	}

	private void followTheData() {
		replaceUnknownTypes();
		if (BuildingEffects.refresh(state(), definitions()::get, config)) {
			markDirty();
		}
	}

	public static BattleRules battleRules() {
		return new BattleRules(CivilizationsMod.MILITARY.catalog(), CivilizationsMod.CALIBRATION.calibration(),
			CivilizationsMod.CONFIG.battleBodyLimit(), CivilizationsMod.CONFIG.serverBodyLimit(),
			CivilizationsMod.STRATEGIES.strategies());
	}

	private void replaceUnknownTypes() {
		Armies.squads(state()).flatMap(squad -> squad.members.stream())
			.forEach(soldier -> soldier.combat = CombatValues.UNARMED);
		for (UnknownTypes.Change change : UnknownTypes.replace(state(), CivilizationsMod.MILITARY.catalog())) {
			LOGGER.warn("Squad {} of kingdom {}: {} {}", change.squadId(), change.kingdomId(), change.reason(),
				change.unknownId());
		}
	}

	public Templates templates() {
		return templates;
	}

	public WorldRoads roads() {
		return roads;
	}

	public Garrisons garrisons() {
		return garrisons;
	}

	public SoldierBodies soldierBodies() {
		return soldierBodies;
	}

	public Mines mines() {
		return mines;
	}

	public CraftBodies craftBodies() {
		return craftBodies;
	}

	public SeaWatch seaWatch() {
		return seaWatch;
	}

	public NetherRoads netherRoads() {
		return netherRoads;
	}

	public HitRecorder hitRecorder() {
		return hitRecorder;
	}

	public NearBattles nearBattles() {
		return nearBattles;
	}

	public CitizenBodies bodies() {
		return bodies;
	}

	public KnownVillages knownVillages() {
		return knownVillages;
	}

	public ViewSync viewSync() {
		return viewSync;
	}

	public MapTiles mapTiles() {
		return mapTiles;
	}

	KingdomActivation kingdomActivation() {
		return kingdomActivation;
	}

	public DepositTiles deposits() {
		return deposits;
	}

	public TerritoryService territory() {
		return territory;
	}

	public static Optional<CivServer> find(MinecraftServer server) {
		return Optional.ofNullable(INSTANCES.get(server));
	}

	public Map<Integer, EdgeView> railSent() {
		return railSent;
	}

	public Map<Integer, NearWork> railNearWork() {
		return railNearWork;
	}

	public TrainBodies trainBodies() {
		return trainBodies;
	}

	public DailyLosses dailyLosses() {
		return dailyLosses;
	}

	public DockSearches dockSearches() {
		return dockSearches;
	}

	public RailWorkQueue railWorkQueue() {
		return railWorkQueue;
	}

	public Set<ChunkKey> railLoadedChunks() {
		return railLoadedChunks;
	}

	public Set<Integer> railResumes() {
		return railResumes;
	}

	public Map<Integer, SiteClaims> siteClaims() {
		return siteClaims;
	}

	public Set<Integer> rushedSites() {
		return rushedSites;
	}

	public double builderEyeReach() {
		return builderEyeReach;
	}

	public int builderGraceTicks() {
		return builderGraceTicks;
	}

	public int catchUpGraceTicks() {
		return catchUpGraceTicks;
	}

	public double builderReach() {
		return builderReach;
	}

	public int swingTicks() {
		return swingTicks;
	}

	public int bodyRespawnDelayTicks() {
		return bodyRespawnDelayTicks;
	}

	public int visibleRadius() {
		return visibleRadius;
	}

	public ExecutionSettings executionSettings() {
		return executionSettings;
	}

	public CivWorldState state() {
		return data.state();
	}

	public BuildingDefinitions definitions() {
		return CivilizationsMod.DEFINITIONS;
	}

	public List<BuildingDefinition> definitionsFor(Village village) {
		Set<String> finished = Research.finishedFor(state(), village);
		return definitions().all().stream().map(definition -> definition.withTopics(finished)).toList();
	}

	public Optional<BuildingDefinition> definitionFor(Village village, String id) {
		return definitions().get(id).map(definition -> definition.withTopics(Research.finishedFor(state(), village)));
	}

	public SimClock clock() {
		return data.clock();
	}

	public long worldTime(MinecraftServer server) {
		ServerLevel overworld = server.overworld();
		return timeFollower.follow(overworld.getOverworldClockTime(), overworld.getGameRules().get(GameRules.ADVANCE_TIME),
			server.getTickCount());
	}

	public SimConfig config() {
		return config;
	}

	private static ExecutorService newPlanningPool() {
		int threads = Math.clamp(Runtime.getRuntime().availableProcessors() / 2, 2, 4);
		AtomicInteger counter = new AtomicInteger();
		return Executors.newFixedThreadPool(threads, task -> {
			Thread thread = new Thread(task, "civilizations-rail-planner-" + counter.incrementAndGet());
			thread.setDaemon(true);
			return thread;
		});
	}

	private static ExecutorService newTerritoryPool() {
		int threads = Math.clamp(Runtime.getRuntime().availableProcessors() / 4, 1, 2);
		AtomicInteger counter = new AtomicInteger();
		return Executors.newFixedThreadPool(threads, task -> {
			Thread thread = new Thread(task, "civilizations-territory-" + counter.incrementAndGet());
			thread.setDaemon(true);
			thread.setPriority(Math.max(Thread.MIN_PRIORITY, Thread.NORM_PRIORITY - 1));
			return thread;
		});
	}

	private static ExecutorService newForecastPool() {
		int threads = Math.clamp(Runtime.getRuntime().availableProcessors() / 4, 1, 3);
		AtomicInteger counter = new AtomicInteger();
		return Executors.newFixedThreadPool(threads, task -> {
			Thread thread = new Thread(task, "civilizations-forecast-" + counter.incrementAndGet());
			thread.setDaemon(true);
			thread.setPriority(Thread.MIN_PRIORITY);
			return thread;
		});
	}

	private void stopPlanning() {
		planningStopped.set(true);
		planningPool.shutdownNow();
		territoryPool.shutdownNow();
		forecastPool.shutdownNow();
	}

	public WorldForecast forecast() {
		return forecast;
	}

	public Executor planningExecutor() {
		return planningExecutor;
	}

	public Executor territoryExecutor() {
		return territoryPool;
	}

	public void setPlanningExecutor(Executor executor) {
		planningExecutor = executor;
	}

	public AtomicBoolean planningStopped() {
		return planningStopped;
	}

	public RailSettings railSettings() {
		return railSettings;
	}

	public ReputationAmounts reputationAmounts() {
		return reputationAmounts;
	}

	public KingdomSettings kingdomSettings() {
		return kingdomSettings;
	}

	public int overlayMaxParticlesPerTick() {
		return overlayMaxParticlesPerTick;
	}

	public int withdrawStack() {
		return withdrawStack;
	}

	public Simulation simulation() {
		return simulation;
	}

	public Set<UUID> overlayPlayers() {
		return overlayPlayers;
	}

	public boolean debugEverything() {
		return debugEverything;
	}

	public boolean toggleDebugEverything() {
		debugEverything = !debugEverything;
		return debugEverything;
	}

	public void markDirty() {
		data.setDirty();
	}
}
