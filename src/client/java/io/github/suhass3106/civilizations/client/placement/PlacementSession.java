package io.github.suhass3106.civilizations.client.placement;

import io.github.suhass3106.civilizations.client.input.CivKeys;
import io.github.suhass3106.civilizations.construction.TemplateTransform;
import io.github.suhass3106.civilizations.network.CivPayloads.PlacementConfirm;
import io.github.suhass3106.civilizations.network.CivPayloads.PlacementEnd;
import io.github.suhass3106.civilizations.network.CivPayloads.PlacementQuery;
import io.github.suhass3106.civilizations.network.CivPayloads.PlacementStart;
import io.github.suhass3106.civilizations.network.CivPayloads.PlacementVerdict;
import io.github.suhass3106.civilizations.network.PlacementPayloadHandler;
import io.github.suhass3106.civilizations.placement.ConfirmFlow;
import io.github.suhass3106.civilizations.placement.Turn;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.kingdom.ClaimRefusal;
import java.util.Optional;
import java.util.Set;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class PlacementSession {
	private static final PlacementSession INSTANCE = new PlacementSession();
	private static final double RANGE = 96.0;
	private static final int QUERY_INTERVAL_TICKS = 4;
	private static final int SURVEY_INTERVAL_TICKS = 20;

	private PlacementStart start;
	private ClientLevel level;
	private int rotation;
	private BlockPos origin;
	private PlacementVerdict verdict;
	private BlockPos queriedOrigin;
	private int queriedRotation;
	private int ticksSinceQuery;
	private BlockPos armedOrigin;
	private int armedRotation;

	private PlacementSession() {
	}

	public static PlacementSession get() {
		return INSTANCE;
	}

	public boolean active() {
		return start != null;
	}

	public PlacementStart start() {
		return start;
	}

	public int rotation() {
		return rotation;
	}

	public BlockPos origin() {
		return origin;
	}

	public BlockPos shownOrigin() {
		return verdict == null ? origin : verdict.shownAt(origin);
	}

	public boolean armed() {
		return armedOrigin != null && armedOrigin.equals(origin) && armedRotation == rotation;
	}

	public Optional<PlacementVerdict> currentVerdict() {
		return Optional.ofNullable(verdict)
			.filter(v -> v.origin().equals(origin) && v.rotation() == rotation);
	}

	public void begin(PlacementStart payload, Minecraft minecraft) {
		start = payload;
		level = minecraft.level;
		rotation = 0;
		origin = null;
		verdict = null;
		queriedOrigin = null;
		armedOrigin = null;
		ticksSinceQuery = QUERY_INTERVAL_TICKS;
	}

	public void end() {
		start = null;
		level = null;
		origin = null;
		verdict = null;
		queriedOrigin = null;
		armedOrigin = null;
	}

	public void onVerdict(PlacementVerdict payload) {
		if (active()) {
			verdict = payload;
		}
	}

	public void onEnd(PlacementEnd payload, Minecraft minecraft) {
		if (payload.ordered()) {
			end();
		} else if (minecraft.player != null) {
			minecraft.player.sendSystemMessage(Component.literal(payload.message()).withStyle(ChatFormatting.RED));
		}
	}

	public void tick(Minecraft minecraft) {
		if (!active()) {
			return;
		}
		if (minecraft.level != level || minecraft.player == null) {
			end();
			return;
		}
		if (CivKeys.CANCEL.consumeClick()) {
			end();
			return;
		}
		while (CivKeys.ROTATE.consumeClick()) {
			rotation = Turn.apply(rotation, minecraft.hasShiftDown());
		}
		follow(minecraft);
		if (origin == null) {
			return;
		}
		ticksSinceQuery++;
		boolean moved = !origin.equals(queriedOrigin) || rotation != queriedRotation;
		boolean askAgain = waitsForSurvey() && ticksSinceQuery >= SURVEY_INTERVAL_TICKS;
		if (askAgain || moved && ticksSinceQuery >= QUERY_INTERVAL_TICKS) {
			ClientPlayNetworking.send(new PlacementQuery(start.definitionId(), start.level(), origin, rotation));
			queriedOrigin = origin;
			queriedRotation = rotation;
			ticksSinceQuery = 0;
		}
		if (CivKeys.CONFIRM.consumeClick()) {
			confirm();
		}
	}

	private boolean waitsForSurvey() {
		return currentVerdict()
			.filter(v -> v.problems().contains(PlacementPayloadHandler.claimProblem(ClaimRefusal.SURVEYING)))
			.isPresent();
	}

	private void follow(Minecraft minecraft) {
		BlockHitResult hit = aimedBlock(minecraft);
		if (hit.getType() != HitResult.Type.BLOCK) {
			return;
		}
		BlockPos ground = hit.getBlockPos();
		Set<Pos> footprint = TemplateTransform.footprint(start.size(), rotation);
		int minX = footprint.stream().mapToInt(Pos::x).min().orElse(0);
		int maxX = footprint.stream().mapToInt(Pos::x).max().orElse(0);
		int minZ = footprint.stream().mapToInt(Pos::z).min().orElse(0);
		int maxZ = footprint.stream().mapToInt(Pos::z).max().orElse(0);
		origin = new BlockPos(
			ground.getX() - Math.floorDiv(minX + maxX, 2), ground.getY(), ground.getZ() - Math.floorDiv(minZ + maxZ, 2));
	}

	private BlockHitResult aimedBlock(Minecraft minecraft) {
		Vec3 from = minecraft.player.getEyePosition();
		Vec3 to = from.add(minecraft.player.getViewVector(1.0F).scale(RANGE));
		return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, minecraft.player));
	}

	private void confirm() {
		Optional<PlacementVerdict> current = currentVerdict();
		if (current.isEmpty()) {
			return;
		}
		switch (ConfirmFlow.onConfirm(current.get().problems(), current.get().overlapped(), armed())) {
			case SEND -> send(false);
			case SEND_DEMOLISH -> send(true);
			case ARM -> {
				armedOrigin = origin;
				armedRotation = rotation;
			}
			case REFUSE -> refuse(current.get().problems());
		}
	}

	private void refuse(java.util.List<String> problems) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player == null) {
			return;
		}
		for (String problem : problems) {
			minecraft.player.sendSystemMessage(PlacementHud.problem(problem).copy().withStyle(ChatFormatting.RED));
		}
	}

	private void send(boolean demolish) {
		ClientPlayNetworking.send(new PlacementConfirm(start.definitionId(), start.level(), origin, rotation, demolish));
	}
}
