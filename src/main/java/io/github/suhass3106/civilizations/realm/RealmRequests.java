package io.github.suhass3106.civilizations.realm;

import com.mojang.datafixers.util.Either;
import io.github.suhass3106.civilizations.network.CivPayloads.PlacementStart;
import io.github.suhass3106.civilizations.network.PlacementPayloadHandler;
import io.github.suhass3106.civilizations.network.RealmPayloads.ActionResult;
import io.github.suhass3106.civilizations.network.RealmPayloads.BuildRequest;
import io.github.suhass3106.civilizations.network.RealmPayloads.DemolishRequest;
import io.github.suhass3106.civilizations.network.RealmPayloads.SetAutoGrowth;
import io.github.suhass3106.civilizations.network.RealmPayloads.SetJobOverride;
import io.github.suhass3106.civilizations.network.RealmPayloads.SetJobTarget;
import io.github.suhass3106.civilizations.network.RealmPayloads.SetTaxRate;
import io.github.suhass3106.civilizations.network.RealmPayloads.UpgradeRequest;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.JobAssigner;
import io.github.suhass3106.civilizations.sim.JobTargets;
import io.github.suhass3106.civilizations.sim.Taxes;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

public final class RealmRequests {
	public static final long MIN_TICKS_BETWEEN_REQUESTS = 2;
	private static final int TAX_STEPS_PER_UNIT = 20;

	private static final Map<UUID, Long> LAST_REQUEST = new HashMap<>();

	private RealmRequests() {
	}

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(SetJobTarget.TYPE, (p, c) ->
			reply(c.player(), setJobTarget(c.player(), p)));
		ServerPlayNetworking.registerGlobalReceiver(SetJobOverride.TYPE, (p, c) ->
			reply(c.player(), setJobOverride(c.player(), p)));
		ServerPlayNetworking.registerGlobalReceiver(SetTaxRate.TYPE, (p, c) ->
			reply(c.player(), setTaxRate(c.player(), p)));
		ServerPlayNetworking.registerGlobalReceiver(SetAutoGrowth.TYPE, (p, c) ->
			reply(c.player(), setAutoGrowth(c.player(), p)));
		ServerPlayNetworking.registerGlobalReceiver(BuildRequest.TYPE, (p, c) ->
			reply(c.player(), build(c.player(), p)));
		ServerPlayNetworking.registerGlobalReceiver(UpgradeRequest.TYPE, (p, c) ->
			reply(c.player(), upgrade(c.player(), p)));
		ServerPlayNetworking.registerGlobalReceiver(DemolishRequest.TYPE, (p, c) ->
			reply(c.player(), demolish(c.player(), p)));
		RailRequests.register();
	}

	static void reply(ServerPlayer player, Optional<ActionResult> result) {
		result.ifPresent(r -> ServerPlayNetworking.send(player, r));
	}

	private static boolean throttled(ServerPlayer player) {
		long now = player.level().getGameTime();
		Long last = LAST_REQUEST.put(player.getUUID(), now);
		return last != null && now - last < MIN_TICKS_BETWEEN_REQUESTS;
	}

	static Optional<ActionResult> withVillage(ServerPlayer player, Function<Village, ActionResult> action) {
		if (throttled(player)) {
			return Optional.empty();
		}
		CivServer civ = CivServer.get(player.level().getServer());
		ActionResult result = BuildActions.ruled(civ, player).map(village -> {
			ActionResult done = action.apply(village);
			if (done.ok()) {
				civ.markDirty();
				civ.viewSync().sync(player.level().getServer());
			}
			return done;
		}).orElseGet(() -> BuildActions.fail("civilizations.message.no_village"));
		return Optional.of(result);
	}

	private static ActionResult done() {
		return new ActionResult(true, "civilizations.message.done", List.of());
	}

	public static Optional<ActionResult> setJobTarget(ServerPlayer player, SetJobTarget request) {
		return withVillage(player, village -> {
			if (request.job() == Job.TRADER) {
				return BuildActions.fail("civilizations.message.trader_target_fixed");
			}
			village.jobTargets.put(request.job(), JobTargets.clamp(village, request.job(), request.count()));
			JobAssigner.assign(village);
			return done();
		});
	}

	public static Optional<ActionResult> setJobOverride(ServerPlayer player, SetJobOverride request) {
		return withVillage(player, village -> {
			Optional<Citizen> citizen = village.citizens.stream()
				.filter(c -> c.id == request.citizenId() && !c.dead)
				.findFirst();
			if (citizen.isEmpty()) {
				return BuildActions.fail("civilizations.message.no_citizen");
			}
			if (request.job().isPresent() && !JobAssigner.allowed(citizen.get(), request.job().get())) {
				return BuildActions.fail("civilizations.message.no_trade_data");
			}
			citizen.get().jobOverride = request.job().orElse(null);
			JobAssigner.assign(village);
			return done();
		});
	}

	public static Optional<ActionResult> setTaxRate(ServerPlayer player, SetTaxRate request) {
		return withVillage(player, village -> {
			if (Double.isNaN(request.rate()) || Double.isInfinite(request.rate())) {
				return BuildActions.fail("civilizations.message.bad_tax_rate");
			}
			double clamped = Math.clamp(request.rate(), 0, Taxes.MAX_TAX_RATE);
			village.taxRate = Math.round(clamped * TAX_STEPS_PER_UNIT) / (double) TAX_STEPS_PER_UNIT;
			return done();
		});
	}

	public static Optional<ActionResult> setAutoGrowth(ServerPlayer player, SetAutoGrowth request) {
		return withVillage(player, village -> {
			village.autoGrowth = request.on();
			return new ActionResult(true, request.on() ? "civilizations.growth.on" : "civilizations.growth.off", List.of());
		});
	}

	public static Optional<ActionResult> build(ServerPlayer player, BuildRequest request) {
		return withVillage(player, village -> {
			Either<String, PlacementStart> start = PlacementPayloadHandler.start(player, request.definitionId(), 1);
			if (start.left().isPresent()) {
				return BuildActions.fail("civilizations.message.unknown_building", request.definitionId());
			}
			ServerPlayNetworking.send(player, start.right().get());
			return done();
		});
	}

	public static Optional<ActionResult> upgrade(ServerPlayer player, UpgradeRequest request) {
		return withVillage(player, village -> BuildActions.upgrade(player, request.buildingId()));
	}

	public static Optional<ActionResult> demolish(ServerPlayer player, DemolishRequest request) {
		return withVillage(player, village -> BuildActions.demolish(player, request.buildingId()));
	}
}
