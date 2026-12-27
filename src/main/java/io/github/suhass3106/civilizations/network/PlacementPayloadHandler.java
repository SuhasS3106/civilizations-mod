package io.github.suhass3106.civilizations.network;

import com.mojang.datafixers.util.Either;
import io.github.suhass3106.civilizations.construction.BlockStrings;
import io.github.suhass3106.civilizations.construction.PlacementService;
import io.github.suhass3106.civilizations.network.CivPayloads.PlacementConfirm;
import io.github.suhass3106.civilizations.network.CivPayloads.PlacementEnd;
import io.github.suhass3106.civilizations.network.CivPayloads.PlacementQuery;
import io.github.suhass3106.civilizations.network.CivPayloads.PlacementStart;
import io.github.suhass3106.civilizations.network.CivPayloads.PlacementVerdict;
import io.github.suhass3106.civilizations.network.CivPayloads.Price;
import io.github.suhass3106.civilizations.network.CivPayloads.TemplateBlock;
import io.github.suhass3106.civilizations.placement.Shortage;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.sim.construction.LevelDefinition;
import io.github.suhass3106.civilizations.sim.construction.Template;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.kingdom.ClaimRefusal;
import io.github.suhass3106.civilizations.sim.kingdom.Right;
import io.github.suhass3106.civilizations.sim.kingdom.Rights;
import io.github.suhass3106.civilizations.sim.military.Roles;
import io.github.suhass3106.civilizations.sim.placement.PlacementValidator.Invalid;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public final class PlacementPayloadHandler {
	public static final String MESSAGE_PREFIX = "MESSAGE:";
	public static final String BLOCKER_PREFIX = "BLOCKER:";
	public static final String CLAIM_PREFIX = "CLAIM:";
	private static final int MAX_BLOCKERS = 3;
	public static final long MIN_TICKS_BETWEEN_QUERIES = 2;

	private static final Map<UUID, Long> LAST_QUERY = new ConcurrentHashMap<>();
	private static final PayloadGuard GUARD = new PayloadGuard();

	private PlacementPayloadHandler() {
	}

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(PlacementQuery.TYPE, (query, context) -> {
			answer(context.player(), query).ifPresent(verdict -> ServerPlayNetworking.send(context.player(), verdict));
		});
		ServerPlayNetworking.registerGlobalReceiver(PlacementConfirm.TYPE, (confirm, context) ->
			ServerPlayNetworking.send(context.player(), confirm(context.player(), confirm)));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
			LAST_QUERY.remove(handler.player.getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> LAST_QUERY.clear());
	}

	public static Optional<PlacementVerdict> answer(ServerPlayer player, PlacementQuery query) {
		long nowMillis = System.currentTimeMillis();
		if (!GUARD.allowRate(player.getUUID(), nowMillis)) {
			return Optional.empty();
		}
		if (!PayloadGuard.isTextAllowed(query.definitionId())
				|| !PayloadGuard.isFinite(query.origin().getX())
				|| !PayloadGuard.isFinite(query.origin().getY())
				|| !PayloadGuard.isFinite(query.origin().getZ())) {
			GUARD.logThrottled(player.getUUID(), "invalid placement query", nowMillis);
			return Optional.empty();
		}
		long now = player.level().getGameTime();
		Long last = LAST_QUERY.put(player.getUUID(), now);
		if (last != null && now >= last && now - last < MIN_TICKS_BETWEEN_QUERIES) {
			return Optional.empty();
		}
		Either<String, PlacementService.Evaluation> evaluation = PlacementService.evaluate(
			player, query.definitionId(), query.level(), query.origin(), query.rotation(), false);
		if (evaluation.left().isPresent()) {
			return Optional.of(new PlacementVerdict(query.origin(), query.rotation(),
				List.of(MESSAGE_PREFIX + evaluation.left().get()), 0));
		}
		PlacementService.Evaluation result = evaluation.right().get();
		List<String> problems = new ArrayList<>();
		result.claimRefusal().ifPresent(refusal -> problems.add(claimProblem(refusal)));
		for (Invalid problem : result.problems()) {
			if (problem == Invalid.CANNOT_AFFORD) {
				problems.add(Shortage.problem(result.levelCost(), result.funds()));
			} else if (problem != Invalid.NEEDS_OUTPOST) {
				problems.add(problem.name());
			}
		}
		List<BlockPos> blockerBoxes = new ArrayList<>();
		result.trackBlockers().stream().limit(MAX_BLOCKERS).forEach(blocker -> {
			Building b = blocker.building();
			List<Pos> corners = PlacementService.corners(b.footprint());
			problems.add(BLOCKER_PREFIX + b.definitionId() + "|" + b.id() + "|" + blocker.site() + "|"
				+ corners.get(0).x() + "|" + corners.get(0).z());
			corners.forEach(c -> blockerBoxes.add(new BlockPos(c.x(), b.origin().y(), c.z())));
		});
		int y = query.origin().getY();
		List<BlockPos> trackBoxes = result.trackBoxes().stream().map(p -> new BlockPos(p.x(), y, p.z())).toList();
		return Optional.of(new PlacementVerdict(query.origin(), query.rotation(), problems, result.overlapped().size(),
			trackBoxes, blockerBoxes, result.claim().isPresent(), result.origin().getY(), onTopOf(result.path().boxes())));
	}

	private static List<BlockPos> onTopOf(List<Pos> corners) {
		return corners.stream().map(corner -> new BlockPos(corner.x(), corner.y() + 1, corner.z())).toList();
	}

	public static String claimProblem(ClaimRefusal refusal) {
		return CLAIM_PREFIX + refusal.name();
	}

	public static PlacementEnd confirm(ServerPlayer player, PlacementConfirm confirm) {
		long nowMillis = System.currentTimeMillis();
		if (!GUARD.allowRate(player.getUUID(), nowMillis)) {
			return new PlacementEnd(false, "rate limit exceeded");
		}
		if (!PayloadGuard.isTextAllowed(confirm.definitionId())
				|| !PayloadGuard.isFinite(confirm.origin().getX())
				|| !PayloadGuard.isFinite(confirm.origin().getY())
				|| !PayloadGuard.isFinite(confirm.origin().getZ())) {
			GUARD.logThrottled(player.getUUID(), "invalid placement confirm", nowMillis);
			return new PlacementEnd(false, "invalid placement");
		}
		Either<String, Integer> result = PlacementService.confirm(player, confirm.definitionId(), confirm.level(),
			confirm.origin(), confirm.rotation(), confirm.demolishConfirmed());
		return result.map(message -> new PlacementEnd(false, message),
			count -> new PlacementEnd(true, "ordered " + count + " job(s)"));
	}

	public static Either<String, PlacementStart> start(ServerPlayer player, String definitionId, int level) {
		CivServer civ = CivServer.get(player.level().getServer());
		PlayerRef ref = new PlayerRef(player.getUUID());
		Optional<Kingdom> kingdom = Roles.kingdomOf(civ.state(), ref);
		if (kingdom.isEmpty() || kingdom.get().villageIds.isEmpty()) {
			return Either.left("you rule no village");
		}
		if (!Rights.has(civ.state(), kingdom.get().id, ref, Right.BUILD)) {
			return Either.left("you do not have the right to build");
		}
		Optional<BuildingDefinition> definition = civ.definitions().get(definitionId);
		if (definition.isEmpty() || level < 1 || level > definition.get().levels().size()) {
			return Either.left("unknown building " + definitionId + " level " + level);
		}
		LevelDefinition levelDefinition = definition.get().levels().get(level - 1);
		Optional<Template> template = civ.templates().get(levelDefinition.template(), 0);
		if (template.isEmpty()) {
			return Either.left("template " + levelDefinition.template() + " is missing");
		}
		List<TemplateBlock> blocks = new ArrayList<>();
		int maxX = 0;
		int maxY = 0;
		int maxZ = 0;
		for (Map.Entry<Pos, String> entry : template.get().blocks().entrySet()) {
			BlockPos pos = Positions.toBlockPos(entry.getKey());
			Optional<BlockState> state = BlockStrings.parse(entry.getValue());
			if (state.isPresent()) {
				blocks.add(new TemplateBlock(pos, Block.getId(state.get())));
				maxX = Math.max(maxX, pos.getX());
				maxY = Math.max(maxY, pos.getY());
				maxZ = Math.max(maxZ, pos.getZ());
			}
		}
		for (Pos column : template.get().footprint()) {
			maxX = Math.max(maxX, column.x());
			maxZ = Math.max(maxZ, column.z());
		}
		return Either.right(new PlacementStart(definitionId, level, new Vec3i(maxX + 1, maxY + 1, maxZ + 1), blocks,
			Positions.toBlockPos(template.get().entrance()), definition.get().buffer(),
			levelDefinition.cost().stream().map(c -> new Price(c.good(), c.amount())).toList(),
			civ.config().demolitionCoins(), civ.config().demolitionApprovalDrop()));
	}
}
