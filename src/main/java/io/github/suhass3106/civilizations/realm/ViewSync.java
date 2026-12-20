package io.github.suhass3106.civilizations.realm;

import io.github.suhass3106.civilizations.construction.SeatLocator;
import io.github.suhass3106.civilizations.network.RealmPayloads.RealmClose;
import io.github.suhass3106.civilizations.network.RealmPayloads.RealmDelta;
import io.github.suhass3106.civilizations.network.RealmPayloads.RealmOpen;
import io.github.suhass3106.civilizations.network.RealmPayloads.ReputationView;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.Territory;
import io.github.suhass3106.civilizations.sim.reputation.Reputation;
import io.github.suhass3106.civilizations.sim.reputation.Standing;
import io.github.suhass3106.civilizations.sim.world.ResourceLands.Resource;
import io.github.suhass3106.civilizations.ui.view.RailLines;
import io.github.suhass3106.civilizations.ui.view.RealmView;
import io.github.suhass3106.civilizations.ui.view.RealmViews;
import io.github.suhass3106.civilizations.ui.view.ViewDiff;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import io.github.suhass3106.civilizations.world.TerritoryService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class ViewSync {
	public static final int INTERVAL_TICKS = 10;
	public static final int TERRITORY_CHUNKS = 128;
	private static final String ERA = "medieval";

	@FunctionalInterface
	public interface Sender {
		void send(ServerPlayer player, CustomPacketPayload payload);
	}

	private static final class Viewer {
		private final ServerPlayer player;
		private RealmView last;

		private Viewer(ServerPlayer player) {
			this.player = player;
		}
	}

	private final Map<UUID, Viewer> viewers = new HashMap<>();
	private final Map<UUID, Integer> selectedSettlement = new HashMap<>();
	private Sender sender = ServerPlayNetworking::send;

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(RealmOpen.TYPE, (payload, context) ->
			CivServer.get(context.server()).viewSync().open(context.player()));
		ServerPlayNetworking.registerGlobalReceiver(RealmClose.TYPE, (payload, context) ->
			CivServer.get(context.server()).viewSync().close(context.player()));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
			CivServer.get(server).viewSync().close(handler.getPlayer()));
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % INTERVAL_TICKS == 0) {
				CivServer.get(server).viewSync().sync(server);
			}
		});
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
		Integer selected = selectedSettlement.get(player.getUUID());
		if (selected != null) {
			Optional<Kingdom> ruled = Kingdoms.ruledBy(civ.state(), ref);
			if (ruled.isPresent() && ruled.get().villageIds.contains(selected)) {
				Optional<Village> found = Villages.byId(civ.state(), selected);
				if (found.isPresent()) {
					return found;
				}
			}
			selectedSettlement.remove(player.getUUID());
		}
		return Villages.ruledBy(civ.state(), ref, Positions.toPos(player.blockPosition()));
	}

	public void open(ServerPlayer player) {
		MinecraftServer server = player.level().getServer();
		CivServer civ = CivServer.get(server);
		Optional<Village> village = villageFor(civ, player);
		if (village.isEmpty()) {
			send(player, reputationView(civ, player));
			return;
		}
		Viewer viewer = new Viewer(player);
		viewer.last = view(civ, player, village.get());
		viewers.put(player.getUUID(), viewer);
		sender.send(player, new RealmDelta(true, viewer.last.parts()));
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
		CivServer civ = CivServer.get(server);
		for (Viewer viewer : new ArrayList<>(viewers.values())) {
			Optional<Village> village = villageFor(civ, viewer.player);
			if (village.isEmpty()) {
				viewers.remove(viewer.player.getUUID());
				selectedSettlement.remove(viewer.player.getUUID());
				continue;
			}
			RealmView next = view(civ, viewer.player, village.get());
			List<ViewPart> changed = ViewDiff.changed(viewer.last, next);
			viewer.last = next;
			if (!changed.isEmpty()) {
				sender.send(viewer.player, new RealmDelta(false, changed));
			}
		}
	}

	private static RealmView view(CivServer civ, ServerPlayer player, Village village) {
		ServerLevel overworld = player.level().getServer().overworld();
		List<ViewPart.Marker> citizens = new ArrayList<>();
		village.citizens.stream().filter(c -> !c.dead).forEach(c ->
			civ.bodies().body(village.id, c.id).ifPresent(body ->
				citizens.add(new ViewPart.Marker(body.getBlockX(), body.getBlockZ(), c.job))));
		ViewPart.MapPart map = civ.mapTiles().capture(overworld, village);
		long day = civ.state().lastTick / Simulation.DAY_TICKS;
		PlayerRef ref = new PlayerRef(player.getUUID());
		TerritoryService service = civ.territory();
		Territory territory = service.territory(civ, overworld).orElse(null);
		Set<String> knownDistricts = KingdomKnowledge.knownDistricts(civ.state(), territory, ref);
		ViewPart.TerritoryPart territoryPart = territoryPart(civ, overworld, service, territory, village,
			knownDistricts);
		Set<Integer> knownKingdoms = KingdomKnowledge.knownKingdomIds(civ.state(), territory, ref);
		Kingdom ownKingdom = Kingdoms.of(civ.state(), village.id).orElse(null);
		if (ownKingdom != null) {
			knownKingdoms.remove(ownKingdom.id);
		}
		ViewPart.KingdomsPart kingdomsPart = RealmViews.kingdoms(civ.state(), ref, knownKingdoms, civ.kingdomSettings());
		return RealmViews.build(civ.state(), village, ERA, civ.config(), civ.definitions().all(),
			seatIsBell(civ, village), citizens, map, day, RailLines.of(civ.state(), village.id, civ.railSettings()),
			territoryPart, kingdomsPart);
	}

	private static ViewPart.TerritoryPart territoryPart(CivServer civ, ServerLevel overworld, TerritoryService service,
			Territory territory, Village village, Set<String> knownDistricts) {
		int minCx = (village.centre.x() >> 4) - TERRITORY_CHUNKS / 2;
		int minCz = (village.centre.z() >> 4) - TERRITORY_CHUNKS / 2;
		service.prefetchRegion(civ, overworld, minCx, minCz, TERRITORY_CHUNKS);
		byte[] holderIndex = new byte[TERRITORY_CHUNKS * TERRITORY_CHUNKS];
		List<ViewPart.HolderRow> holders = new ArrayList<>();
		Map<String, Integer> holderSlots = new HashMap<>();
		Map<String, long[]> resourceTotals = new HashMap<>();
		Map<String, Resource> resourceTypes = new HashMap<>();
		if (territory != null) {
			for (int dz = 0; dz < TERRITORY_CHUNKS; dz++) {
				int cz = minCz + dz;
				for (int dx = 0; dx < TERRITORY_CHUNKS; dx++) {
					int cx = minCx + dx;
					int index = dz * TERRITORY_CHUNKS + dx;
					if (!service.isCached(cx, cz)) {
						continue;
					}
					Optional<Territory.District> found = service.cachedAt(cx, cz);
					if (found.isEmpty()) {
						holderIndex[index] = 1;
						continue;
					}
					Territory.District d = found.get();
					if (!knownDistricts.contains(d.key())) {
						continue;
					}
					Optional<Territory.Holder> holder = territory.holder(d.key());
					if (holder.isEmpty()) {
						holderIndex[index] = 1;
						continue;
					}
					Territory.Holder h = holder.get();
					String slotKey = h.kingdomId() != null ? "k:" + h.kingdomId() : "c:" + h.siteCell();
					int slot = holderSlots.computeIfAbsent(slotKey, ignored -> {
						if (holders.size() >= 250) {
							return 1;
						}
						holders.add(new ViewPart.HolderRow(Optional.ofNullable(h.kingdomId()), h.name(), h.colour()));
						return holders.size() + 1;
					});
					holderIndex[index] = (byte) slot;
					if (d.resource() != null) {
						long[] acc = resourceTotals.computeIfAbsent(d.key(), ignored -> new long[3]);
						acc[0] += (cx << 4) + 8;
						acc[1] += (cz << 4) + 8;
						acc[2] += 1;
						resourceTypes.putIfAbsent(d.key(), d.resource());
					}
				}
			}
		}
		List<ViewPart.PlaceRow> places = collectPlaces(civ.state(), minCx, minCz, knownDistricts, resourceTotals,
			resourceTypes);
		return new ViewPart.TerritoryPart(minCx, minCz, TERRITORY_CHUNKS, holderIndex, holders, places);
	}

	private static List<ViewPart.PlaceRow> collectPlaces(CivWorldState state, int minCx, int minCz,
			Set<String> knownDistricts, Map<String, long[]> resourceTotals, Map<String, Resource> resourceTypes) {
		int minX = minCx << 4;
		int minZ = minCz << 4;
		int maxX = (minCx + TERRITORY_CHUNKS) << 4;
		int maxZ = (minCz + TERRITORY_CHUNKS) << 4;
		List<ViewPart.PlaceRow> places = new ArrayList<>();
		for (Village v : state.villages) {
			if (v.siteKey != null && !knownDistricts.contains(v.siteKey)) {
				continue;
			}
			int x = v.centre.x();
			int z = v.centre.z();
			if (x < minX || x >= maxX || z < minZ || z >= maxZ) {
				continue;
			}
			Optional<Kingdom> kingdom = Kingdoms.of(state, v.id);
			boolean capital = kingdom.filter(k -> k.capitalId == v.id).isPresent();
			places.add(new ViewPart.PlaceRow(v.name, x, z, capital ? "capital" : "settlement"));
			if (capital && kingdom.get().name != null && !kingdom.get().name.isEmpty()) {
				places.add(new ViewPart.PlaceRow(kingdom.get().name, x, z, "kingdom"));
			}
		}
		for (Map.Entry<String, long[]> entry : resourceTotals.entrySet()) {
			long[] acc = entry.getValue();
			int x = (int) (acc[0] / acc[2]);
			int z = (int) (acc[1] / acc[2]);
			Resource res = resourceTypes.get(entry.getKey());
			places.add(new ViewPart.PlaceRow("", x, z, res.name().toLowerCase(Locale.ROOT)));
		}
		return places;
	}

	private static boolean seatIsBell(CivServer civ, Village village) {
		return SeatLocator.seat(civ, village).equals(village.centre);
	}
}
