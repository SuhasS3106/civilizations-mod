package io.github.suhass3106.civilizations.command;

import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.ClaimRefusal;
import io.github.suhass3106.civilizations.sim.kingdom.Claims;
import io.github.suhass3106.civilizations.sim.kingdom.Territory.District;
import io.github.suhass3106.civilizations.sim.kingdom.Territory.Holder;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.world.LandEdges;
import io.github.suhass3106.civilizations.sim.world.LandEdges.Edge;
import io.github.suhass3106.civilizations.sim.world.ResourceLands.Resource;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.LoadedLand;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

public final class ResourceLandDebug {
	public static final int RADIUS_CHUNKS = 6;

	private static final int PERIOD_TICKS = 10;
	private static final int POINT_SPACING = 2;
	private static final int WALL_HEIGHT = 7;
	private static final int HEIGHT_SPACING = 2;
	private static final int MAX_EDGES = 32;
	private static final float PARTICLE_SCALE = 2.0F;
	private static final int WOOD_COLOUR = 0x43A047;
	private static final int RICH_WOOD_COLOUR = 0xC0CA33;
	private static final int ORE_COLOUR = 0xFB8C00;
	private static final int COAL_COLOUR = 0x424242;
	private static final int OIL_COLOUR = 0x7B1FA2;
	private static final Set<UUID> WATCHERS = ConcurrentHashMap.newKeySet();

	private ResourceLandDebug() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(ResourceLandDebug::tick);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
			WATCHERS.remove(handler.getPlayer().getUUID()));
	}

	public static boolean toggle(ServerPlayer player) {
		if (WATCHERS.add(player.getUUID())) {
			return true;
		}
		WATCHERS.remove(player.getUUID());
		return false;
	}

	private static void tick(MinecraftServer server) {
		if (WATCHERS.isEmpty() || server.getTickCount() % PERIOD_TICKS != 0) {
			return;
		}
		CivServer civ = CivServer.get(server);
		for (UUID id : WATCHERS) {
			ServerPlayer player = server.getPlayerList().getPlayer(id);
			if (player == null) {
				WATCHERS.remove(id);
			} else if (player.level().dimension() == Level.OVERWORLD) {
				show(civ, player);
			}
		}
	}

	private static void show(CivServer civ, ServerPlayer player) {
		ServerLevel level = player.level();
		edgesNear(civ, level, player.blockPosition()).stream()
			.sorted(Comparator.comparingDouble(edge -> edge.distanceSquared(player.getX(), player.getZ())))
			.limit(MAX_EDGES)
			.forEach(edge -> draw(level, player, edge));
		player.sendOverlayMessage(status(civ, level, player));
	}

	public static List<Edge> edgesNear(CivServer civ, ServerLevel level, BlockPos centre) {
		Map<ChunkKey, Optional<District>> known = new HashMap<>();
		int centreX = centre.getX() >> 4;
		int centreZ = centre.getZ() >> 4;
		for (int x = centreX - RADIUS_CHUNKS; x <= centreX + RADIUS_CHUNKS; x++) {
			for (int z = centreZ - RADIUS_CHUNKS; z <= centreZ + RADIUS_CHUNKS; z++) {
				boolean surveyed = civ.territory().isCached(x, z);
				Optional<District> district = civ.territory().at(civ, level, x, z);
				if (surveyed) {
					known.put(new ChunkKey(x, z), district);
				}
			}
		}
		return LandEdges.of(known);
	}

	private static void draw(ServerLevel level, ServerPlayer player, Edge edge) {
		if (!LoadedLand.isLoaded(level, edge.x(), edge.z())) {
			return;
		}
		DustParticleOptions dust = new DustParticleOptions(colour(edge.resource()), PARTICLE_SCALE);
		for (int along = 0; along < LandEdges.LENGTH; along += POINT_SPACING) {
			int x = edge.x() + edge.dx() * along;
			int z = edge.z() + edge.dz() * along;
			int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
			for (int up = 1; up <= WALL_HEIGHT; up += HEIGHT_SPACING) {
				level.sendParticles(player, dust, true, true, x + 0.5, ground + up, z + 0.5, 1, 0, 0, 0, 0);
			}
		}
	}

	private static int colour(Resource resource) {
		return switch (resource) {
			case WOOD -> WOOD_COLOUR;
			case RICH_WOOD -> RICH_WOOD_COLOUR;
			case ORE -> ORE_COLOUR;
			case COAL -> COAL_COLOUR;
			case OIL -> OIL_COLOUR;
		};
	}

	public static Component status(CivServer civ, ServerLevel level, ServerPlayer player) {
		Pos pos = Positions.toPos(player.blockPosition());
		boolean surveyed = civ.territory().isCached(pos.x() >> 4, pos.z() >> 4);
		Optional<District> land = civ.territory().at(civ, level, pos.x() >> 4, pos.z() >> 4)
			.filter(district -> district.resource() != null);
		if (!surveyed) {
			return Component.translatable("civilizations.land_debug.surveying");
		}
		if (land.isEmpty()) {
			return Component.translatable("civilizations.land_debug.none");
		}
		District district = land.get();
		if (!civ.territory().holderReady(civ, level, district.key())) {
			return Component.translatable("civilizations.land_debug.surveying");
		}
		Optional<Holder> holder = civ.territory().holder(civ, level, district.key());
		return Component.translatable("civilizations.land_debug.here",
			Component.translatable("civilizations.resource." + district.resource().name().toLowerCase(Locale.ROOT)),
			district.key(),
			holder.map(owner -> (Component) Component.literal(owner.name()))
				.orElse(Component.translatable("civilizations.land_debug.no_owner")),
			claimState(civ, player, district, holder, pos));
	}

	private static Component claimState(CivServer civ, ServerPlayer player, District district, Optional<Holder> holder,
			Pos pos) {
		Optional<Village> parent = Villages.ruledBy(civ.state(), new PlayerRef(player.getUUID()), pos)
			.flatMap(village -> Claims.payer(civ.state(), village));
		if (parent.isEmpty()) {
			return Component.translatable(ClaimRefusal.NO_KINGDOM.textKey());
		}
		return Claims.refusal(civ.state(), district, holder, parent.get(), pos)
			.map(refusal -> Component.translatable(refusal.textKey()))
			.orElse(Component.translatable("civilizations.land_debug.can_claim"));
	}
}
