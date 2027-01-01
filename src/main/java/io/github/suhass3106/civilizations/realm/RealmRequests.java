package io.github.suhass3106.civilizations.realm;

import com.mojang.datafixers.util.Either;
import io.github.suhass3106.civilizations.network.CivPayloads.PlacementStart;
import io.github.suhass3106.civilizations.network.PayloadGuard;
import io.github.suhass3106.civilizations.network.PlacementPayloadHandler;
import io.github.suhass3106.civilizations.network.RealmPayloads.ActionResult;
import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.network.RealmPayloads.BuildRequest;
import io.github.suhass3106.civilizations.network.RealmPayloads.CancelResearch;
import io.github.suhass3106.civilizations.network.RealmPayloads.SpeedUpResearch;
import io.github.suhass3106.civilizations.network.RealmPayloads.StartResearch;
import io.github.suhass3106.civilizations.sim.research.Research;
import java.util.Locale;
import io.github.suhass3106.civilizations.network.RealmPayloads.ChangeComplex;
import io.github.suhass3106.civilizations.network.RealmPayloads.ClaimLand;
import io.github.suhass3106.civilizations.network.RealmPayloads.TakePowder;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.world.Positions;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import io.github.suhass3106.civilizations.network.RealmPayloads.DemolishRequest;
import io.github.suhass3106.civilizations.network.RealmPayloads.PayFine;
import io.github.suhass3106.civilizations.network.RealmPayloads.RenameKingdom;
import io.github.suhass3106.civilizations.network.RealmPayloads.SelectSettlement;
import io.github.suhass3106.civilizations.network.RealmPayloads.SetAutoGrowth;
import io.github.suhass3106.civilizations.network.RealmPayloads.SetBanner;
import io.github.suhass3106.civilizations.network.RealmPayloads.SetJobOverride;
import io.github.suhass3106.civilizations.network.RealmPayloads.SetJobTarget;
import io.github.suhass3106.civilizations.network.RealmPayloads.SetKingdomColour;
import io.github.suhass3106.civilizations.network.RealmPayloads.SetTaxRate;
import io.github.suhass3106.civilizations.network.RealmPayloads.UpgradeRequest;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.JobAssigner;
import io.github.suhass3106.civilizations.sim.JobTargets;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Taxes;
import io.github.suhass3106.civilizations.sim.Treasury;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.kingdom.Banner;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.Right;
import io.github.suhass3106.civilizations.sim.kingdom.Rights;
import io.github.suhass3106.civilizations.sim.military.Roles;
import io.github.suhass3106.civilizations.village.Fine;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;

public final class RealmRequests {
	public static final long MIN_TICKS_BETWEEN_REQUESTS = 2;
	private static final int TAX_STEPS_PER_UNIT = 20;
	private static final int MIN_KINGDOM_NAME = 3;
	private static final int MAX_KINGDOM_NAME = 24;

	private static final Map<UUID, Long> LAST_REQUEST = new HashMap<>();
	private static final PayloadGuard GUARD = new PayloadGuard();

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
		ServerPlayNetworking.registerGlobalReceiver(ChangeComplex.TYPE, (p, c) ->
			reply(c.player(), changeComplex(c.player(), p)));
		ServerPlayNetworking.registerGlobalReceiver(BuildRequest.TYPE, (p, c) ->
			reply(c.player(), build(c.player(), p)));
		ServerPlayNetworking.registerGlobalReceiver(UpgradeRequest.TYPE, (p, c) ->
			reply(c.player(), upgrade(c.player(), p)));
		ServerPlayNetworking.registerGlobalReceiver(DemolishRequest.TYPE, (p, c) ->
			reply(c.player(), demolish(c.player(), p)));
		ServerPlayNetworking.registerGlobalReceiver(SelectSettlement.TYPE, (p, c) ->
			reply(c.player(), selectSettlement(c.player(), p)));
		ServerPlayNetworking.registerGlobalReceiver(TakePowder.TYPE, (p, c) ->
			reply(c.player(), takePowder(c.player(), p)));
		ServerPlayNetworking.registerGlobalReceiver(ClaimLand.TYPE, (p, c) ->
			reply(c.player(), claimLand(c.player(), p)));
		ServerPlayNetworking.registerGlobalReceiver(RenameKingdom.TYPE, (p, c) ->
			reply(c.player(), renameKingdom(c.player(), p)));
		ServerPlayNetworking.registerGlobalReceiver(SetKingdomColour.TYPE, (p, c) ->
			reply(c.player(), setKingdomColour(c.player(), p)));
		ServerPlayNetworking.registerGlobalReceiver(SetBanner.TYPE, (p, c) ->
			reply(c.player(), setBanner(c.player(), p)));
		ServerPlayNetworking.registerGlobalReceiver(PayFine.TYPE, (p, c) ->
			reply(c.player(), payFine(c.player(), p)));
		ServerPlayNetworking.registerGlobalReceiver(StartResearch.TYPE, (p, c) ->
			reply(c.player(), startResearch(c.player(), p)));
		ServerPlayNetworking.registerGlobalReceiver(CancelResearch.TYPE, (p, c) ->
			reply(c.player(), cancelResearch(c.player(), p)));
		ServerPlayNetworking.registerGlobalReceiver(SpeedUpResearch.TYPE, (p, c) ->
			reply(c.player(), speedUpResearch(c.player(), p)));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
			LAST_REQUEST.remove(handler.player.getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> LAST_REQUEST.clear());
		RailRequests.register();
		RepairRequests.register();
		AirRequests.register();
	}

	static void reply(ServerPlayer player, Optional<ActionResult> result) {
		result.ifPresent(r -> ServerPlayNetworking.send(player, r));
	}

	static boolean throttled(ServerPlayer player) {
		if (!GUARD.allowRate(player.getUUID(), System.currentTimeMillis())) {
			return true;
		}
		long now = player.level().getGameTime();
		Long last = LAST_REQUEST.put(player.getUUID(), now);
		return last != null && now >= last && now - last < MIN_TICKS_BETWEEN_REQUESTS;
	}

	static Optional<ActionResult> withVillage(ServerPlayer player, Function<Village, ActionResult> action) {
		return withVillage(player, null, action);
	}

	static Optional<ActionResult> withVillage(ServerPlayer player, Right right, Function<Village, ActionResult> action) {
		if (throttled(player)) {
			return Optional.empty();
		}
		CivServer civ = CivServer.get(player.level().getServer());
		PlayerRef ref = new PlayerRef(player.getUUID());
		Optional<Kingdom> kingdom = Roles.kingdomOf(civ.state(), ref);
		if (kingdom.isEmpty()) {
			return Optional.of(BuildActions.fail("civilizations.message.no_village"));
		}
		if (right != null && !Rights.has(civ.state(), kingdom.get().id, ref, right)) {
			return Optional.of(BuildActions.fail("civilizations.message.no_right",
				right.name().toLowerCase(Locale.ROOT)));
		}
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
		return withVillage(player, Right.TAXES, village -> {
			if (!PayloadGuard.isFinite(request.rate())) {
				GUARD.logThrottled(player.getUUID(), "non-finite tax rate", System.currentTimeMillis());
				return BuildActions.fail("civilizations.message.bad_tax_rate");
			}
			double clamped = Math.clamp(request.rate(), 0, Taxes.MAX_TAX_RATE);
			village.taxRate = Math.round(clamped * TAX_STEPS_PER_UNIT) / (double) TAX_STEPS_PER_UNIT;
			return done();
		});
	}

	public static Optional<ActionResult> changeComplex(ServerPlayer player, ChangeComplex request) {
		return withKingdom(player, (civ, kingdom) ->
			ComplexActions.change(player.level().getServer().overworld(), civ, kingdom, request));
	}

	public static Optional<ActionResult> setAutoGrowth(ServerPlayer player, SetAutoGrowth request) {
		return withVillage(player, Right.BUILD, village -> {
			if (!village.kind.has(VillageKind.Trait.GROWS_ALONE)) {
				return BuildActions.fail("civilizations.growth.never");
			}
			village.autoGrowth = request.on();
			return new ActionResult(true, request.on() ? "civilizations.growth.on" : "civilizations.growth.off", List.of());
		});
	}

	public static Optional<ActionResult> build(ServerPlayer player, BuildRequest request) {
		return withVillage(player, Right.BUILD, village -> {
			if (!PayloadGuard.isTextAllowed(request.definitionId())) {
				GUARD.logThrottled(player.getUUID(), "invalid building id", System.currentTimeMillis());
				return BuildActions.fail("civilizations.message.unknown_building", "");
			}
			Either<String, PlacementStart> start = PlacementPayloadHandler.start(player, request.definitionId(), 1);
			if (start.left().isPresent()) {
				return BuildActions.fail("civilizations.message.unknown_building", request.definitionId());
			}
			ServerPlayNetworking.send(player, start.right().get());
			return done();
		});
	}

	public static Optional<ActionResult> upgrade(ServerPlayer player, UpgradeRequest request) {
		return withVillage(player, Right.BUILD, village -> BuildActions.upgrade(player, request.buildingId()));
	}

	public static Optional<ActionResult> demolish(ServerPlayer player, DemolishRequest request) {
		return withVillage(player, Right.BUILD, village -> BuildActions.demolish(player, request.buildingId()));
	}

	public static Optional<ActionResult> takePowder(ServerPlayer player, TakePowder request) {
		return withVillage(player, Right.SUPPLIES, village -> {
			boolean isHere = player.level().dimension() == Level.OVERWORLD
				&& village.centre.horizontalDistance(Positions.toPos(player.blockPosition())) <= village.buildRadius;
			if (!isHere) {
				return BuildActions.fail("civilizations.message.not_in_settlement");
			}
			int wanted = Math.clamp(request.amount(), 0, Items.GUNPOWDER.getDefaultMaxStackSize());
			long taken = village.stockpile.remove(Goods.POWDER, wanted);
			if (taken == 0) {
				return BuildActions.fail("civilizations.message.no_powder");
			}
			player.getInventory().placeItemBackInInventory(new ItemStack(Items.GUNPOWDER, (int) taken));
			return done();
		});
	}

	public static Optional<ActionResult> claimLand(ServerPlayer player, ClaimLand request) {
		return withVillage(player, Right.BUILD, village -> {
			if (!PayloadGuard.isTextAllowed(request.districtKey())) {
				GUARD.logThrottled(player.getUUID(), "invalid district key", System.currentTimeMillis());
				return BuildActions.fail("civilizations.message.no_village");
			}
			return ClaimActions.claim(player, village, request.districtKey());
		});
	}

	public static Optional<ActionResult> selectSettlement(ServerPlayer player, SelectSettlement request) {
		if (throttled(player)) {
			return Optional.empty();
		}
		CivServer civ = CivServer.get(player.level().getServer());
		Optional<Kingdom> kingdom = Roles.kingdomOf(civ.state(), new PlayerRef(player.getUUID()));
		if (kingdom.isEmpty()) {
			return Optional.of(BuildActions.fail("civilizations.message.no_village"));
		}
		if (!kingdom.get().villageIds.contains(request.villageId())) {
			return Optional.of(BuildActions.fail("civilizations.message.not_your_settlement"));
		}
		civ.viewSync().select(player, request.villageId());
		civ.viewSync().sync(player.level().getServer());
		return Optional.of(done());
	}

	public static Optional<ActionResult> renameKingdom(ServerPlayer player, RenameKingdom request) {
		return withKingdom(player, (civ, kingdom) -> {
			if (!PayloadGuard.isTextAllowed(request.name())) {
				GUARD.logThrottled(player.getUUID(), "oversized kingdom name", System.currentTimeMillis());
				return BuildActions.fail("civilizations.message.bad_kingdom_name");
			}
			String stripped = ChatFormatting.stripFormatting(request.name());
			String cleaned = stripped == null ? "" : stripped.trim();
			if (cleaned.length() < MIN_KINGDOM_NAME || cleaned.length() > MAX_KINGDOM_NAME) {
				return BuildActions.fail("civilizations.message.bad_kingdom_name");
			}
			kingdom.name = cleaned;
			return done();
		});
	}

	public static Optional<ActionResult> setKingdomColour(ServerPlayer player, SetKingdomColour request) {
		return withKingdom(player, (civ, kingdom) -> {
			int rgb = request.colour() & 0xFFFFFF;
			boolean inUse = civ.state().kingdoms.stream()
				.anyMatch(other -> other.id != kingdom.id && (other.colour & 0xFFFFFF) == rgb);
			if (inUse) {
				return BuildActions.fail("civilizations.message.colour_in_use");
			}
			kingdom.colour = rgb;
			return done();
		});
	}

	public static Optional<ActionResult> setBanner(ServerPlayer player, SetBanner request) {
		return withKingdom(player, (civ, kingdom) -> {
			Banner banner = request.banner();
			if (banner == null || banner.layers().size() > Banner.MAX_LAYERS) {
				return BuildActions.fail("civilizations.message.bad_banner");
			}
			for (Banner.Layer layer : banner.layers()) {
				if (layer.pattern() == null || !Banner.PATTERNS.contains(layer.pattern())) {
					return BuildActions.fail("civilizations.message.bad_banner");
				}
			}
			kingdom.banner = new Banner(banner.base() & 0xFFFFFF, banner.layers().stream()
				.map(l -> new Banner.Layer(l.pattern(), l.colour() & 0xFFFFFF))
				.toList());
			return done();
		});
	}

	public static Optional<ActionResult> payFine(ServerPlayer player, PayFine request) {
		if (throttled(player)) {
			return Optional.empty();
		}
		CivServer civ = CivServer.get(player.level().getServer());
		Optional<Kingdom> found = Kingdoms.byId(civ.state(), request.kingdomId());
		if (found.isEmpty()) {
			return Optional.of(BuildActions.fail("civilizations.message.no_such_kingdom"));
		}
		Kingdom kingdom = found.get();
		PlayerRef ref = new PlayerRef(player.getUUID());
		if (kingdom.reputation.getOrDefault(ref, 0) >= 0) {
			return Optional.of(BuildActions.fail("civilizations.message.no_fine"));
		}
		Treasury treasury = civ.viewSync().villageFor(civ, player).map(village -> village.treasury)
			.orElseGet(Treasury::new);
		if (!Fine.pay(player, kingdom, treasury)) {
			return Optional.of(BuildActions.fail("civilizations.invalid.cannot_afford"));
		}
		civ.viewSync().sync(player.level().getServer());
		if (!civ.viewSync().viewing(player.getUUID())) {
			civ.viewSync().send(player, civ.viewSync().reputationView(civ, player));
		}
		return Optional.of(done());
	}

	public static Optional<ActionResult> startResearch(ServerPlayer player, StartResearch request) {
		return withKingdom(player, Right.RESEARCH, (civ, kingdom) -> {
			if (!PayloadGuard.isTextAllowed(request.topicId())) {
				GUARD.logThrottled(player.getUUID(), "invalid topic id", System.currentTimeMillis());
				return BuildActions.fail("civilizations.research.result.unknown");
			}
			return told(Research.start(civ.state(), CivilizationsMod.TOPICS.tree(), kingdom.id, request.topicId()));
		});
	}

	public static Optional<ActionResult> cancelResearch(ServerPlayer player, CancelResearch request) {
		return withKingdom(player, Right.RESEARCH, (civ, kingdom) -> told(
			Research.cancel(civ.state(), CivilizationsMod.TOPICS.tree(), kingdom.id, request.topicId())));
	}

	public static Optional<ActionResult> speedUpResearch(ServerPlayer player, SpeedUpResearch request) {
		return withKingdom(player, Right.RESEARCH, (civ, kingdom) -> told(
			Research.speedUp(civ.state(), CivilizationsMod.TOPICS.tree(), kingdom.id, request.kingdomId())));
	}

	private static ActionResult told(Research.Result result) {
		return new ActionResult(result.accepted(),
			"civilizations.research.result." + result.name().toLowerCase(Locale.ROOT), List.of());
	}

	private static Optional<ActionResult> withKingdom(ServerPlayer player,
			java.util.function.BiFunction<CivServer, Kingdom, ActionResult> action) {
		return withKingdom(player, null, action);
	}

	static Optional<ActionResult> withKingdom(ServerPlayer player, Right right,
			java.util.function.BiFunction<CivServer, Kingdom, ActionResult> action) {
		if (throttled(player)) {
			return Optional.empty();
		}
		CivServer civ = CivServer.get(player.level().getServer());
		PlayerRef ref = new PlayerRef(player.getUUID());
		Optional<Kingdom> found = right == null
			? Kingdoms.ruledBy(civ.state(), ref)
			: Roles.kingdomOf(civ.state(), ref);
		if (found.isEmpty()) {
			return Optional.of(BuildActions.fail("civilizations.message.no_village"));
		}
		if (right != null && !Rights.has(civ.state(), found.get().id, ref, right)) {
			return Optional.of(BuildActions.fail("civilizations.message.no_right",
				right.name().toLowerCase(Locale.ROOT)));
		}
		ActionResult result = action.apply(civ, found.get());
		if (result.ok()) {
			civ.markDirty();
			civ.viewSync().sync(player.level().getServer());
		}
		return Optional.of(result);
	}
}
