package io.github.suhass3106.civilizations.citizen;

import io.github.suhass3106.civilizations.military.MessageItem;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.news.Messages;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

public final class MessengerBodies {
	static final double FAR_FROM_THE_MESSAGE = 24;
	private static final double FAR_FROM_HOME = 48;

	private MessengerBodies() {
	}

	public static Optional<BlockPos> place(ServerLevel level, int villageId, int citizenId) {
		return Messages.carriedBy(CivServer.get(level.getServer()).state(), new SoldierId(villageId, citizenId))
			.map(message -> BlockPos.containing(message.place().x(), message.place().y(), message.place().z()))
			.map(place -> level.getChunkSource().getChunkNow(place.getX() >> 4, place.getZ() >> 4) == null
				? place : SpawnSpots.onGround(level, place, CivEntities.CITIZEN));
	}

	static boolean isOutOfPlace(ServerLevel level, CitizenEntity body) {
		Optional<BlockPos> place = place(level, body.villageId(), body.citizenId());
		if (place.isPresent()) {
			body.setCarriesMessage(true);
			return distance(body, place.get().getX(), place.get().getZ()) > FAR_FROM_THE_MESSAGE;
		}
		boolean cameBack = body.carriesMessage();
		body.setCarriesMessage(false);
		return cameBack && Villages.byId(CivServer.get(level.getServer()).state(), body.villageId())
			.filter(village -> isFarFrom(village, body)).isPresent();
	}

	private static boolean isFarFrom(Village village, CitizenEntity body) {
		return distance(body, village.centre.x(), village.centre.z()) > village.buildRadius + FAR_FROM_HOME;
	}

	private static double distance(CitizenEntity body, int x, int z) {
		return Math.hypot(body.getX() - x - 0.5, body.getZ() - z - 0.5);
	}

	static void dropMessage(CivServer civ, ServerLevel level, CitizenEntity body) {
		Messages.carriedBy(civ.state(), new SoldierId(body.villageId(), body.citizenId()))
			.ifPresent(message -> body.spawnAtLocation(level, MessageItem.stack(message)));
	}
}
