package io.github.suhass3106.civilizations.realm;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.construction.SeatLocator;
import io.github.suhass3106.civilizations.military.LevelGround;
import io.github.suhass3106.civilizations.military.siege.DamageViews;
import io.github.suhass3106.civilizations.network.RealmPayloads.MapFocus;
import io.github.suhass3106.civilizations.network.RealmPayloads.RealmClose;
import io.github.suhass3106.civilizations.network.RealmPayloads.RealmDelta;
import io.github.suhass3106.civilizations.network.PayloadGuard;
import io.github.suhass3106.civilizations.network.RealmPayloads.RealmOpen;
import io.github.suhass3106.civilizations.network.RealmPayloads.ReputationView;
import io.github.suhass3106.civilizations.network.RealmPayloads.TerrainTiles;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Claims;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.Roles;
import io.github.suhass3106.civilizations.sim.kingdom.Territory;
import io.github.suhass3106.civilizations.sim.military.type.EraType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.reputation.Reputation;
import io.github.suhass3106.civilizations.sim.reputation.Standing;
import io.github.suhass3106.civilizations.ui.view.AirViews;
import io.github.suhass3106.civilizations.ui.view.ForecastTile;
import io.github.suhass3106.civilizations.ui.view.MapWindow;
import io.github.suhass3106.civilizations.ui.view.PlansViews;
import io.github.suhass3106.civilizations.ui.view.RailLines;
import io.github.suhass3106.civilizations.ui.view.RealmView;
import io.github.suhass3106.civilizations.ui.view.RealmViews;
import io.github.suhass3106.civilizations.ui.view.ResearchViews;
import io.github.suhass3106.civilizations.ui.view.ResourcesViews;
import io.github.suhass3106.civilizations.ui.view.ResourcesViews.KnownLand;
import io.github.suhass3106.civilizations.ui.view.ViewDiff;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import io.github.suhass3106.civilizations.world.TerritoryService;
import io.github.suhass3106.civilizations.worldgen.WorldPlan;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class ViewSync {
	public static final int INTERVAL_TICKS = 10;
	private static final long TICKS_IN_A_MINUTE = 1200;
	private static final int SURVEY_TICKS = 20;

	@FunctionalInterface
	public interface Sender {
		void send(ServerPlayer player, CustomPacketPayload payload);
	}

	private static final class Viewer {
		private final ServerPlayer player;
		private final int phase;
		private final TerritoryMap territoryMap = new TerritoryMap();
		private final SettlementMap settlementMap = new SettlementMap();
		private final TerrainStream terrain = new TerrainStream();
		private MapWindow window;
		private RealmView last;
		private ViewPart.DamagePart damage = ViewPart.DamagePart.EMPTY;
		private int damagedTown;
		private int nextSurvey;

		private Viewer(ServerPlayer player, MapWindow window, int phase) {
			this.player = player;
			this.window = window;
			this.phase = phase;
		}
	}

	private final Map<UUID, Viewer> viewers = new HashMap<>();
	private int nextPhase;
	private final Map<UUID, Integer> selectedSettlement = new HashMap<>();
	private Sender sender = ServerPlayNetworking::send;

	private static final PayloadGuard GUARD = new PayloadGuard();

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(RealmOpen.TYPE, (payload, context) -> {
			if (GUARD.allowRate(context.player().getUUID(), System.currentTimeMillis())) {
				CivServer.get(context.server()).viewSync().open(context.player());
			}
		});
		ServerPlayNetworking.registerGlobalReceiver(RealmClose.TYPE, (payload, context) -> {
			if (GUARD.allowRate(context.player().getUUID(), System.currentTimeMillis())) {
				CivServer.get(context.server()).viewSync().close(context.player());
			}
		});
		ServerPlayNetworking.registerGlobalReceiver(MapFocus.TYPE, (payload, context) -> {
			if (GUARD.allowRate(context.player().getUUID(), System.currentTimeMillis())) {
				CivServer.get(context.server()).viewSync().focus(context.player(), payload);
			}
		});
		ServerPlayConnectionEvents.JOIN.register((handler, packets, server) ->
			CivServer.get(server).viewSync().prepare(handler.getPlayer()));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
			CivServer.get(server).viewSync().close(handler.getPlayer()));
		ServerTickEvents.END_SERVER_TICK.register(server ->
			CivServer.get(server).viewSync().syncDue(server));
	}

	public void sender(Sender replacement) {
		this.sender = replacement;
	}

	public boolean viewing(UUID player) {
		return viewers.containsKey(player);
	}

	public void select(ServerPlayer player, int villageId) {
		selectedSettlement.put(player.getUUID(), villageId);
	}

	public Optional<Village> villageFor(ServerPlayer player) {
		return villageFor(CivServer.get(player.level().getServer()), player);
	}

	public Optional<Village> villageFor(CivServer civ, ServerPlayer player) {
		PlayerRef ref = new PlayerRef(player.getUUID());
		Optional<Kingdom> kingdom = Roles.kingdomOf(civ.state(), ref);
		if (kingdom.isEmpty()) {
			selectedSettlement.remove(player.getUUID());
			return Optional.empty();
		}
		Integer selected = selectedSettlement.get(player.getUUID());
		if (selected != null) {
			if (kingdom.get().villageIds.contains(selected)) {
				Optional<Village> found = Villages.byId(civ.state(), selected);
				if (found.isPresent()) {
					return found;
				}
			}
			selectedSettlement.remove(player.getUUID());
		}
		io.github.suhass3106.civilizations.sim.Pos here = Positions.toPos(player.blockPosition());
		return kingdom.get().villageIds.stream()
			.map(id -> Villages.byId(civ.state(), id))
			.flatMap(Optional::stream)
			.min(java.util.Comparator.<Village>comparingDouble(v -> v.centre.horizontalDistance(here))
				.thenComparingInt(v -> v.id));
	}

	public void prepare(ServerPlayer player) {
		MinecraftServer server = player.level().getServer();
		CivServer civ = CivServer.get(server);
		villageFor(civ, player).ifPresent(village ->
			TerritoryMap.prepare(civ, server.overworld(), new PlayerRef(player.getUUID()), windowAround(village)));
	}

	private static MapWindow windowAround(Village village) {
		return MapWindow.around(village.centre.x() >> 4, village.centre.z() >> 4);
	}

	public void focus(ServerPlayer player, MapFocus focus) {
		Viewer viewer = viewers.get(player.getUUID());
		if (viewer != null) {
			viewer.window = MapWindow.around(focus.chunkX(), focus.chunkZ());
		}
	}

	public void open(ServerPlayer player) {
		MinecraftServer server = player.level().getServer();
		CivServer civ = CivServer.get(server);
		Optional<Village> village = villageFor(civ, player);
		if (village.isEmpty()) {
			send(player, reputationView(civ, player));
			return;
		}
		civ.knownVillages().update(civ.state());
		tellTheAgeOfTheNews(civ, player, village.get());
		int phase = 1 + (nextPhase++ % (INTERVAL_TICKS - 1));
		Viewer viewer = new Viewer(player, windowAround(village.get()), phase);
		viewer.last = view(civ, viewer, known(civ, player, village.get()));
		viewers.put(player.getUUID(), viewer);
		sender.send(player, new RealmDelta(true, viewer.last.parts()));
	}

	private static Optional<Vec3d> place(ServerPlayer player) {
		return player.level() == player.level().getServer().overworld()
			? Optional.of(LevelGround.vector(player.position())) : Optional.empty();
	}

	static Village known(CivServer civ, ServerPlayer player, Village village) {
		return civ.knownVillages().known(village, place(player));
	}

	private static void tellTheAgeOfTheNews(CivServer civ, ServerPlayer player, Village village) {
		civ.knownVillages().ticksWithoutNews(village, place(player), civ.state().lastTick).ifPresent(ticks ->
			player.sendSystemMessage(Component.translatable("civilizations.message.no_news_from", village.name,
				ticks / TICKS_IN_A_MINUTE)));
	}

	public void send(ServerPlayer player, CustomPacketPayload payload) {
		sender.send(player, payload);
	}

	public ReputationView reputationView(CivServer civ, ServerPlayer player) {
		PlayerRef ref = new PlayerRef(player.getUUID());
		Map<String, Integer> amounts = new LinkedHashMap<>();
		amounts.put("trade", civ.reputationAmounts().trade());
		amounts.put("golem_repair", civ.reputationAmounts().golemRepair());
		amounts.put("surface_mob_kill", civ.reputationAmounts().surfaceMobKill());
		int threshold = civ.config().reputationThreshold();
		Optional<Village> nearest = Villages.nearest(civ.state(), Positions.toPos(player.blockPosition()));
		Optional<String> villageName = nearest.map(v -> v.name);
		Optional<Kingdom> territoryKingdom = TerritoryService.holderAt(player.level().getServer().overworld(),
			player.blockPosition())
			.map(Territory.Holder::kingdomId)
			.flatMap(id -> Kingdoms.byId(civ.state(), id));
		Optional<Kingdom> kingdom = territoryKingdom.or(() -> nearest.flatMap(v -> Kingdoms.of(civ.state(), v.id)));
		if (kingdom.isEmpty()) {
			return new ReputationView(Optional.empty(), Optional.empty(), villageName, 0, Standing.NEUTRAL, threshold,
				false, false, 0L, amounts);
		}
		Kingdom k = kingdom.get();
		int rep = k.reputation.getOrDefault(ref, 0);
		Standing standing = Standing.of(rep, civ.kingdomSettings());
		long fine = rep < 0 ? (long) -rep * civ.kingdomSettings().finePerPoint() : 0L;
		return new ReputationView(Optional.of(k.id), Optional.of(k.name), villageName, rep, standing, threshold,
			k.heroes.contains(ref), Reputation.eligible(k, ref, civ.config()), fine, amounts);
	}

	public void close(ServerPlayer player) {
		viewers.remove(player.getUUID());
		selectedSettlement.remove(player.getUUID());
	}

	public void sync(MinecraftServer server) {
		viewers.values().forEach(viewer -> viewer.nextSurvey = 0);
		syncViewers(server, new ArrayList<>(viewers.values()));
	}

	private void syncDue(MinecraftServer server) {
		if (viewers.isEmpty()) {
			return;
		}
		int slot = Math.floorMod(server.getTickCount(), INTERVAL_TICKS);
		List<Viewer> due = new ArrayList<>();
		for (Viewer viewer : viewers.values()) {
			if (viewer.phase == slot) {
				due.add(viewer);
			}
		}
		if (!due.isEmpty()) {
			syncViewers(server, due);
		}
	}

	private void syncViewers(MinecraftServer server, List<Viewer> targetViewers) {
		if (targetViewers.isEmpty()) {
			return;
		}
		CivServer civ = CivServer.get(server);
		civ.knownVillages().update(civ.state());
		for (Viewer viewer : targetViewers) {
			Optional<Village> village = villageFor(civ, viewer.player);
			if (village.isEmpty()) {
				close(viewer.player);
				send(viewer.player, reputationView(civ, viewer.player));
				continue;
			}
			RealmView next = view(civ, viewer, known(civ, viewer.player, village.get()));
			List<ViewPart> changed = ViewDiff.changed(viewer.last, next);
			viewer.last = next;
			if (!changed.isEmpty()) {
				sender.send(viewer.player, new RealmDelta(false, changed));
			}
			WorldPlan.of(server.overworld()).ifPresent(plan -> sendTerrain(civ, viewer, plan));
		}
	}

	private void sendTerrain(CivServer civ, Viewer viewer, WorldPlan plan) {
		List<ForecastTile> tiles = viewer.terrain.next(viewer.window,
			key -> MapSight.seesTile(viewer.last.sight(), key), key -> civ.forecast().tile(plan, key));
		if (!tiles.isEmpty()) {
			sender.send(viewer.player, new TerrainTiles(tiles));
		}
	}

	private static ViewPart.SettlementsPart settlements(CivServer civ, Viewer viewer, Village village,
			ViewPart.Rect reach, ViewPart.SightPart sight, ServerLevel overworld) {
		List<WorldForecast.PlannedSettlement> planned = WorldPlan.of(overworld)
			.map(plan -> civ.forecast().readySettlements(plan, viewer.window)).orElse(List.of());
		return viewer.settlementMap.update(civ.state(), planned, viewer.window, village, reach, sight,
			overworld.getServer().getTickCount());
	}

	private static RealmView view(CivServer civ, Viewer viewer, Village village) {
		ServerPlayer player = viewer.player;
		ServerLevel overworld = player.level().getServer().overworld();
		List<ViewPart.Marker> citizens = new ArrayList<>();
		village.citizens.stream().filter(c -> !c.dead).forEach(c ->
			civ.bodies().body(village.id, c.id).ifPresent(body ->
				citizens.add(new ViewPart.Marker(body.getBlockX(), body.getBlockZ(), c.job))));
		ViewPart.MapPart map = civ.mapTiles().capture(overworld, village);
		long day = civ.state().lastTick / Simulation.DAY_TICKS;
		PlayerRef ref = new PlayerRef(player.getUUID());
		TerritoryMap.Snapshot territory = viewer.territoryMap.update(civ, overworld, ref, viewer.window);
		Set<Integer> knownKingdoms = territory.kingdomIds();
		ViewPart.Rect reach = MapReach.of(civ.state(), village, KingdomKnowledge.exploredChunks(civ.state(), ref));
		Kingdom ownKingdom = Kingdoms.of(civ.state(), village.id).orElse(null);
		if (ownKingdom != null) {
			knownKingdoms.remove(ownKingdom.id);
		}
		ViewPart.KingdomsPart kingdomsPart = RealmViews.kingdoms(civ.state(), ref, knownKingdoms, civ.kingdomSettings());
		String theme = CivilizationsMod.MILITARY.catalog().era(ownKingdom == null ? EraType.START : ownKingdom.era).theme();
		return RealmViews.build(civ.state(), village, theme, civ.config(), civ.definitionsFor(village),
			seatIsBell(civ, village), citizens, map, day, RailLines.of(civ.state(), village.id, civ.railSettings()),
			territory.part(), kingdomsPart, settlements(civ, viewer, village, reach, territory.sight(), overworld),
			territory.sight(), lands(civ, overworld, player, village, territory.lands()),
			ResearchViews.research(civ.state(), ownKingdom, CivilizationsMod.TOPICS.tree()),
			CivilizationsMod.ENERGY.sources(),
			PlansViews.plans(civ.state(), ownKingdom, CivilizationsMod.MILITARY.catalog(),
				CivilizationsMod.STRATEGIES.strategies())).withDamage(damage(civ, viewer, village, overworld))
			.withAir(AirViews.air(civ.state(), ownKingdom, CivilizationsMod.MILITARY.catalog()));
	}

	private static ViewPart.DamagePart damage(CivServer civ, Viewer viewer, Village village, ServerLevel overworld) {
		int now = overworld.getServer().getTickCount();
		if (viewer.damagedTown != village.id || now >= viewer.nextSurvey) {
			viewer.damagedTown = village.id;
			viewer.nextSurvey = now + SURVEY_TICKS;
			viewer.damage = DamageViews.of(overworld, civ.state(), village);
		}
		return viewer.damage;
	}

	private static List<ViewPart.LandRow> lands(CivServer civ, ServerLevel overworld, ServerPlayer player,
			Village village, List<KnownLand> onMap) {
		Optional<KnownLand> here = player.level() == overworld
			? LandSurvey.resourceLandAt(civ, overworld, new PlayerRef(player.getUUID()),
				Positions.toPos(player.blockPosition())) : Optional.empty();
		Optional<String> hereKey = here.map(land -> land.district().key());
		List<KnownLand> known = new ArrayList<>(onMap);
		known.removeIf(land -> hereKey.filter(land.district().key()::equals).isPresent());
		here.ifPresent(known::add);
		return Claims.payer(civ.state(), village)
			.map(parent -> ResourcesViews.lands(civ.state(), parent, known, hereKey))
			.orElse(List.of());
	}

	private static boolean seatIsBell(CivServer civ, Village village) {
		return SeatLocator.seat(civ, village).equals(village.centre);
	}
}
