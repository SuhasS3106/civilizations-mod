package io.github.suhass3106.civilizations.realm;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.network.AirPayloads.AirOrder;
import io.github.suhass3106.civilizations.network.AirPayloads.BringUp;
import io.github.suhass3106.civilizations.network.AirPayloads.Order;
import io.github.suhass3106.civilizations.network.PayloadGuard;
import io.github.suhass3106.civilizations.network.RealmPayloads.ActionResult;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Right;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.air.Hangar;
import io.github.suhass3106.civilizations.sim.military.air.Missions;
import io.github.suhass3106.civilizations.sim.military.air.Missions.Recall;
import io.github.suhass3106.civilizations.sim.military.air.Missions.Result;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Function;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;

public final class AirRequests {
	private static final String IN_USE = "civilizations.flight.refused.busy";

	private AirRequests() {
	}

	static void register() {
		ServerPlayNetworking.registerGlobalReceiver(AirOrder.TYPE, (p, c) ->
			RealmRequests.reply(c.player(), order(c.player(), p)));
		ServerPlayNetworking.registerGlobalReceiver(BringUp.TYPE, (p, c) ->
			RealmRequests.reply(c.player(), bringUp(c.player(), p)));
	}

	public static Optional<ActionResult> order(ServerPlayer player, AirOrder request) {
		return withAircraft(player, request.craftId(), craft -> request.order() == Order.RETURN
			? callBack(player, craft) : start(player, craft, request));
	}

	public static Optional<ActionResult> bringUp(ServerPlayer player, BringUp request) {
		return withAircraft(player, request.craftId(), craft -> {
			CivWorldState state = CivServer.get(player.level().getServer()).state();
			if (!craft.stowed || craft.mission != null) {
				return BuildActions.fail("civilizations.air.not_below_deck");
			}
			return state.military.crafts.stream()
				.filter(ship -> craft.homeShipId != null && ship.id == craft.homeShipId).findFirst()
				.flatMap(ship -> Hangar.of(state, catalog(), ship).bringUp(craft.id))
				.map(spot -> done("civilizations.air.on_deck"))
				.orElseGet(() -> BuildActions.fail("civilizations.air.deck_is_full"));
		});
	}

	private static Optional<ActionResult> withAircraft(ServerPlayer player, int craftId,
			Function<Craft, ActionResult> action) {
		return RealmRequests.withKingdom(player, Right.ORDER_ALL, (civ, kingdom) -> {
			Optional<Craft> craft = aircraft(civ.state(), kingdom, craftId);
			if (craft.isEmpty()) {
				return BuildActions.fail("civilizations.air.no_aircraft");
			}
			return craft.get().steered ? BuildActions.fail(IN_USE) : action.apply(craft.get());
		});
	}

	private static Optional<Craft> aircraft(CivWorldState state, Kingdom kingdom, int craftId) {
		return state.military.crafts.stream()
			.filter(craft -> craft.id == craftId && craft.kingdomId == kingdom.id)
			.filter(craft -> catalog().unit(craft.typeId).filter(Missions::isAircraft).isPresent()).findFirst();
	}

	private static ActionResult callBack(ServerPlayer player, Craft craft) {
		Recall recall = Missions.callBack(CivServer.get(player.level().getServer()).state(), catalog(), craft);
		String key = "civilizations.air.recall." + recall.name().toLowerCase(Locale.ROOT);
		return recall == Recall.COMES_BACK || recall == Recall.STAYS_AT_THE_BASE ? done(key) : BuildActions.fail(key);
	}

	private static ActionResult start(ServerPlayer player, Craft craft, AirOrder request) {
		if (request.target().filter(AirRequests::isInTheWorld).isEmpty()) {
			return BuildActions.fail("civilizations.air.needs_target");
		}
		CivServer civ = CivServer.get(player.level().getServer());
		ServerLevel level = player.level().getServer().overworld();
		Vec3d target = onTheGround(level, civ.state(), request.target().get());
		long now = level.getGameTime();
		Result result = switch (request.order()) {
			case STRIKE -> Missions.strikePlace(civ.state(), catalog(), craft, target, now);
			case PATROL -> Missions.patrol(civ.state(), catalog(), craft, target, now);
			case ESCORT -> Missions.escort(civ.state(), catalog(), craft, target, now);
			case RETURN -> throw new IllegalArgumentException("A return has no target");
		};
		civ.markDirty();
		return result == Result.GIVEN
			? done("civilizations.air.given." + request.order().name().toLowerCase(Locale.ROOT))
			: BuildActions.fail("civilizations.flight.refused." + result.name().toLowerCase(Locale.ROOT));
	}

	private static boolean isInTheWorld(Vec3d target) {
		return PayloadGuard.isFinite(target.x()) && PayloadGuard.isFinite(target.z());
	}

	private static Vec3d onTheGround(ServerLevel level, CivWorldState state, Vec3d target) {
		int x = (int) Math.floor(target.x());
		int z = (int) Math.floor(target.z());
		int height = level.hasChunk(x >> 4, z >> 4) ? level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z)
			: Villages.nearest(state, new Pos(x, level.getSeaLevel(), z)).map(town -> town.centre.y())
				.orElse(level.getSeaLevel());
		return new Vec3d(target.x(), height, target.z());
	}

	private static MilitaryCatalog catalog() {
		return CivilizationsMod.MILITARY.catalog();
	}

	private static ActionResult done(String key) {
		return new ActionResult(true, key, List.of());
	}
}
