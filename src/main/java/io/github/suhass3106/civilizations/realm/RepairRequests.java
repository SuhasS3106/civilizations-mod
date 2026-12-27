package io.github.suhass3106.civilizations.realm;

import io.github.suhass3106.civilizations.military.siege.DamageSurvey;
import io.github.suhass3106.civilizations.military.siege.DamageSurvey.Row;
import io.github.suhass3106.civilizations.military.siege.RepairWork;
import io.github.suhass3106.civilizations.network.RealmPayloads.ActionResult;
import io.github.suhass3106.civilizations.network.RealmPayloads.RepairAllRequest;
import io.github.suhass3106.civilizations.network.RealmPayloads.RepairRequest;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Right;
import io.github.suhass3106.civilizations.sim.military.siege.Repairs.Result;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

public final class RepairRequests {
	private RepairRequests() {
	}

	static void register() {
		ServerPlayNetworking.registerGlobalReceiver(RepairRequest.TYPE, (p, c) ->
			RealmRequests.reply(c.player(), repair(c.player(), p)));
		ServerPlayNetworking.registerGlobalReceiver(RepairAllRequest.TYPE, (p, c) ->
			RealmRequests.reply(c.player(), repairAll(c.player())));
	}

	public static Optional<ActionResult> repair(ServerPlayer player, RepairRequest request) {
		return RealmRequests.withVillage(player, Right.BUILD, village -> {
			Result result = survey(player, village).stream().filter(row -> row.structure().id().equals(request.id()))
				.findFirst().map(row -> RepairWork.start(state(player), village, row)).orElse(Result.NOT_DAMAGED);
			return result == Result.STARTED ? new ActionResult(true, key(result), List.of()) : BuildActions.fail(key(result));
		});
	}

	public static Optional<ActionResult> repairAll(ServerPlayer player) {
		return RealmRequests.withVillage(player, Right.BUILD, village -> {
			List<Result> results = survey(player, village).stream().filter(row -> !row.damage().repairing())
				.map(row -> RepairWork.start(state(player), village, row)).toList();
			long started = results.stream().filter(Result.STARTED::equals).count();
			return started > 0
				? new ActionResult(true, "civilizations.repair.started_all", List.of("" + started, "" + results.size()))
				: BuildActions.fail(key(results.isEmpty() ? Result.NOT_DAMAGED : results.getFirst()));
		});
	}

	private static List<Row> survey(ServerPlayer player, Village village) {
		return DamageSurvey.of(player.level().getServer().overworld(), state(player), village);
	}

	private static CivWorldState state(ServerPlayer player) {
		return CivServer.get(player.level().getServer()).state();
	}

	private static String key(Result result) {
		return "civilizations.repair." + result.name().toLowerCase(Locale.ROOT);
	}
}
