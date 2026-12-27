package io.github.suhass3106.civilizations.river;

import io.github.suhass3106.civilizations.network.RiverTilePayload;
import io.github.suhass3106.civilizations.world.TickSlot;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.SectionPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;

public final class RiverSync {
	private static final int INTERVAL_TICKS = 20;

	private record Sent(ServerLevel level, LongSet tiles) {
	}

	private static final Map<ServerPlayer, Sent> SENT = new WeakHashMap<>();

	private RiverSync() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(RiverSync::tick);
	}

	private static void tick(MinecraftServer server) {
		if (!TickSlot.RIVER_SYNC.isDue(server.getTickCount(), INTERVAL_TICKS)) {
			return;
		}
		int reach = SectionPos.sectionToBlockCoord(server.getPlayerList().getViewDistance() + 1);
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			RiverCurrent.map(player.level()).ifPresent(map -> send(player, map, reach));
		}
	}

	private static void send(ServerPlayer player, RiverMap map, int reach) {
		Sent sent = SENT.get(player);
		if (sent == null || sent.level() != player.level()) {
			sent = new Sent(player.level(), new LongOpenHashSet());
			SENT.put(player, sent);
		}
		for (long key : near(player.getBlockX(), player.getBlockZ(), reach)) {
			if (sent.tiles().contains(key)) {
				continue;
			}
			RiverTile tile = map.tile(key).orElse(null);
			if (tile == null) {
				continue;
			}
			sent.tiles().add(key);
			if (!tile.isStill()) {
				ServerPlayNetworking.send(player, new RiverTilePayload(key, tile));
			}
		}
	}

	static List<Long> near(int blockX, int blockZ, int reach) {
		int half = RiverTile.BLOCKS / 2;
		return IntStream.rangeClosed(tileAt(blockX - reach), tileAt(blockX + reach)).boxed()
			.flatMap(x -> IntStream.rangeClosed(tileAt(blockZ - reach), tileAt(blockZ + reach))
				.mapToObj(z -> ChunkPos.pack(x, z)))
			.sorted(Comparator.comparingDouble(key -> Math.hypot(
				ChunkPos.getX(key) * RiverTile.BLOCKS + half - blockX,
				ChunkPos.getZ(key) * RiverTile.BLOCKS + half - blockZ)))
			.toList();
	}

	private static int tileAt(int block) {
		return Math.floorDiv(block, RiverTile.BLOCKS);
	}
}
