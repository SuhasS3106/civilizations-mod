package io.github.suhass3106.civilizations.village;

import io.github.suhass3106.civilizations.economy.CivItems;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.kingdom.FlagRefusal;
import io.github.suhass3106.civilizations.sim.kingdom.Flags;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.LandTaken;
import io.github.suhass3106.civilizations.sim.kingdom.Seats.Seat;
import io.github.suhass3106.civilizations.sim.kingdom.Territory;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import io.github.suhass3106.civilizations.world.TickSlot;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public final class FlagPreviews {
	private static final int INTERVAL_TICKS = 20;

	private record Question(ChunkKey chunk, Territory land, Optional<Integer> kingdomId) {
	}

	private static final class Preview {
		private final Question question;
		private boolean answered;
		private Optional<LandTaken> land = Optional.empty();

		private Preview(Question question) {
			this.question = question;
		}

		private void answer(Optional<LandTaken> found) {
			answered = true;
			land = found;
		}
	}

	private final Map<UUID, Preview> previews = new HashMap<>();

	FlagPreviews() {
	}

	public static void register() {
		FlagPreviews flags = new FlagPreviews();
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (TickSlot.FLAG_PREVIEWS.isDue(server.getTickCount(), INTERVAL_TICKS)) {
				flags.show(server);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> flags.previews.clear());
	}

	private void show(MinecraftServer server) {
		previews.keySet().removeIf(id -> Optional.ofNullable(server.getPlayerList().getPlayer(id))
			.filter(player -> player.getMainHandItem().is(CivItems.FLAG)).isEmpty());
		server.getPlayerList().getPlayers().stream()
			.filter(player -> player.getMainHandItem().is(CivItems.FLAG) && player.onGround())
			.forEach(this::show);
	}

	private void show(ServerPlayer player) {
		CivServer civ = CivServer.get(player.level().getServer());
		ItemStack flag = player.getMainHandItem();
		Pos spot = Positions.toPos(player.blockPosition());
		Flags.PlantOrder order = FlagPlanting.order(player, spot, flag);
		Optional<FlagRefusal> refusal = FlagPlanting.badPlace(player.level(), spot)
			.or(() -> Flags.refusal(civ.state(), order));
		if (refusal.isPresent()) {
			player.sendOverlayMessage(Component.translatable(refusal.get().textKey()));
			return;
		}
		landFor(civ, player, spot, Flags.planter(civ.state(), order).map(kingdom -> kingdom.id))
			.ifPresent(land -> player.sendOverlayMessage(text(civ, land)));
	}

	Optional<LandTaken> landFor(CivServer civ, ServerPlayer player, Pos spot, Optional<Integer> kingdomId) {
		return civ.territory().territory(civ, player.level()).flatMap(land ->
			preview(civ, player, spot, new Question(ChunkKey.ofBlock(spot.x(), spot.z()), land, kingdomId)).land);
	}

	private Preview preview(CivServer civ, ServerPlayer player, Pos spot, Question question) {
		Preview known = previews.get(player.getUUID());
		if (known != null && (!known.answered || known.question.equals(question))) {
			return known;
		}
		Preview started = new Preview(question);
		previews.put(player.getUUID(), started);
		civ.territory().planFlag(civ, player.level(), Seat.planned(civ.state(), spot, question.kingdomId), started::answer);
		return started;
	}

	private static Component text(CivServer civ, LandTaken land) {
		Map<Integer, Integer> lost = land.lostByKingdom();
		if (lost.isEmpty()) {
			return Component.translatable("civilizations.flag.preview", land.chunks());
		}
		String losers = lost.keySet().stream()
			.flatMap(id -> Kingdoms.byId(civ.state(), id).stream())
			.map(loser -> loser.name)
			.collect(Collectors.joining(", "));
		return Component.translatable("civilizations.flag.preview_taken", land.chunks(),
			lost.values().stream().mapToInt(Integer::intValue).sum(), losers);
	}
}
