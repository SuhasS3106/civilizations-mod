package io.github.suhass3106.civilizations.military.portal;

import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.military.portal.PortalGuards;
import io.github.suhass3106.civilizations.sim.show.TownEvents;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.border.WorldBorder;

public final class GuardedPortals {
	private static final int PORTAL_SEARCH = 182;
	private static ServerPlayer lighter;

	private GuardedPortals() {
	}

	public static <T> T lightingBy(ServerPlayer player, Supplier<T> action) {
		ServerPlayer before = lighter;
		lighter = player;
		try {
			return action.get();
		} finally {
			lighter = before;
		}
	}

	public static boolean mayLight(ServerLevel level, BlockPos pos) {
		if (level.dimension() != Level.OVERWORLD) {
			return true;
		}
		Optional<ServerPlayer> player = Optional.ofNullable(lighter);
		Optional<Village> guard = PortalGuards.guarding(CivServer.get(level.getServer()).state(), Positions.toPos(pos),
			player.map(GuardedPortals::ref));
		guard.ifPresent(village -> player.ifPresent(p -> p.sendOverlayMessage(
			Component.translatable("civilizations.portal_guard.no_portal", village.name))));
		return guard.isEmpty();
	}

	public static Optional<BlockPos> exit(ServerLevel level, Entity traveller, BlockPos wanted, WorldBorder border) {
		if (level.dimension() != Level.OVERWORLD) {
			return Optional.of(wanted);
		}
		BlockPos usual = level.getPortalForcer().findClosestPortalPosition(wanted, false, border).orElse(wanted);
		Optional<BlockPos> exit = Optional.of(wanted);
		for (ServerPlayer player : players(traveller)) {
			Optional<Village> guard = PortalGuards.guarding(CivServer.get(level.getServer()).state(),
				Positions.toPos(usual), Optional.of(ref(player)));
			if (guard.isPresent()) {
				exit = PortalGuards.exit(CivServer.get(level.getServer()).state(), Positions.toPos(wanted),
					Optional.of(ref(player)), PORTAL_SEARCH, place -> isInside(border, place)).map(Positions::toBlockPos);
				CivServer.get(level.getServer()).state().military.townEvents
					.happened(guard.get().id, TownEvents.Kind.PORTAL_MOVED);
				player.sendOverlayMessage(Component.translatable(exit.isPresent()
					? "civilizations.portal_guard.exit_moved" : "civilizations.portal_guard.no_exit", guard.get().name));
				return exit;
			}
		}
		return exit;
	}

	private static boolean isInside(WorldBorder border, Pos place) {
		return border.isWithinBounds(Positions.toBlockPos(place));
	}

	private static List<ServerPlayer> players(Entity traveller) {
		return traveller.getSelfAndPassengers().filter(ServerPlayer.class::isInstance).map(ServerPlayer.class::cast)
			.toList();
	}

	private static PlayerRef ref(ServerPlayer player) {
		return new PlayerRef(player.getUUID());
	}
}
