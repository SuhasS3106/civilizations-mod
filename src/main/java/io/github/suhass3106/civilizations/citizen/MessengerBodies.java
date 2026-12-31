package io.github.suhass3106.civilizations.citizen;

import io.github.suhass3106.civilizations.military.MessageItem;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.news.Message;
import io.github.suhass3106.civilizations.sim.military.news.Messages;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.LoadedLand;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

public final class MessengerBodies {
	static final double FAR_FROM_THE_MESSAGE = 24;
	private static final double FAR_FROM_HOME = 48;

	private MessengerBodies() {
	}

	private static Optional<Message> message(ServerLevel level, int villageId, int citizenId) {
		return Messages.carriedBy(CivServer.get(level.getServer()).state(), new SoldierId(villageId, citizenId));
	}

	static ServerLevel level(ServerLevel overworld, int villageId, int citizenId) {
		ServerLevel nether = overworld.getServer().getLevel(Level.NETHER);
		boolean isInTheNether = message(overworld, villageId, citizenId)
			.filter(message -> message.march().inTheNether()).isPresent();
		return isInTheNether && nether != null ? nether : overworld;
	}

	public static Optional<BlockPos> place(ServerLevel level, int villageId, int citizenId) {
		boolean isTheNether = level.dimension() == Level.NETHER;
		return message(level, villageId, citizenId)
			.filter(message -> message.march().inTheNether() == isTheNether)
			.map(message -> BlockPos.containing(message.place().x(), message.place().y(), message.place().z()))
			.map(place -> isTheNether || !LoadedLand.isLoaded(level, place)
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
		return isInAnotherDimension(level, body) || cameBack
			&& Villages.byId(CivServer.get(level.getServer()).state(), body.villageId())
				.filter(village -> isFarFrom(village, body)).isPresent();
	}

	private static boolean isInAnotherDimension(ServerLevel level, CitizenEntity body) {
		return level(level.getServer().overworld(), body.villageId(), body.citizenId()) != level;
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
