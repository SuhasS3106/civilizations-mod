package io.github.suhass3106.civilizations.client.placement;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.client.input.CivKeys;
import io.github.suhass3106.civilizations.client.screen.BuildingNames;
import io.github.suhass3106.civilizations.client.screen.section.GoodLabels;
import io.github.suhass3106.civilizations.network.CivPayloads.PlacementStart;
import io.github.suhass3106.civilizations.network.CivPayloads.PlacementVerdict;
import io.github.suhass3106.civilizations.network.PlacementPayloadHandler;
import io.github.suhass3106.civilizations.placement.Shortage;
import io.github.suhass3106.civilizations.sim.kingdom.ClaimRefusal;
import io.github.suhass3106.civilizations.sim.kingdom.Claims;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;

public final class PlacementHud {
	private static final int X = 10;
	private static final int Y = 10;
	private static final int LINE_HEIGHT = 12;
	private static final int WHITE = 0xFFFFFFFF;
	private static final int GREEN = 0xFF55FF55;
	private static final int RED = 0xFFFF5555;
	private static final int AMBER = 0xFFFFAA00;

	private PlacementHud() {
	}

	public static void register() {
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "placement"),
			PlacementHud::draw);
	}

	private static void draw(GuiGraphicsExtractor graphics, DeltaTracker tracker) {
		PlacementSession session = PlacementSession.get();
		if (!session.active()) {
			return;
		}
		PlacementStart start = session.start();
		var font = Minecraft.getInstance().font;
		graphics.text(font, Component.translatable("civilizations.placement.title", name(start), start.level(),
			GoodLabels.prices(start.cost())), X, Y, WHITE);
		graphics.text(font, Component.translatable("civilizations.placement.keys",
			CivKeys.ROTATE.getTranslatedKeyMessage(), CivKeys.ROTATE.getTranslatedKeyMessage(),
			CivKeys.CONFIRM.getTranslatedKeyMessage(),
			CivKeys.CANCEL.getTranslatedKeyMessage()), X, Y + LINE_HEIGHT, WHITE);
		Optional<PlacementVerdict> verdict = session.currentVerdict();
		Component status;
		int colour;
		if (verdict.isEmpty()) {
			status = Component.translatable("civilizations.placement.checking");
			colour = WHITE;
		} else if (session.armed()) {
			status = Component.translatable("civilizations.placement.demolish", verdict.get().overlapped(),
				CivKeys.CONFIRM.getTranslatedKeyMessage(), start.demolitionCoins(), (int) start.approvalDrop());
			colour = AMBER;
		} else if (verdict.get().problems().isEmpty()) {
			status = verdict.get().claimsLand()
				? Component.translatable("civilizations.placement.valid_claim", Claims.OUTPOST_COINS, Claims.OUTPOST_WOOD,
					Claims.OUTPOST_BUILDERS)
				: Component.translatable(verdict.get().pathBoxes().isEmpty() ? "civilizations.placement.valid"
					: "civilizations.placement.valid_path");
			colour = GREEN;
		} else {
			status = problem(verdict.get().problems().get(0));
			colour = RED;
		}
		graphics.text(font, status, X, Y + 2 * LINE_HEIGHT, colour);
		if (verdict.isPresent() && !session.armed()) {
			int line = 3;
			for (String problem : verdict.get().problems()) {
				if (problem.startsWith(PlacementPayloadHandler.BLOCKER_PREFIX)) {
					graphics.text(font, problem(problem), X, Y + line * LINE_HEIGHT, RED);
					line++;
				}
			}
		}
	}

	private static Component name(PlacementStart start) {
		return BuildingNames.of(start.definitionId());
	}

	static Component problem(String problem) {
		if (problem.startsWith(PlacementPayloadHandler.MESSAGE_PREFIX)) {
			return Component.literal(problem.substring(PlacementPayloadHandler.MESSAGE_PREFIX.length()));
		}
		if (problem.startsWith(PlacementPayloadHandler.CLAIM_PREFIX)) {
			return Component.translatable(ClaimRefusal.valueOf(
				problem.substring(PlacementPayloadHandler.CLAIM_PREFIX.length())).textKey());
		}
		if (problem.startsWith(PlacementPayloadHandler.BLOCKER_PREFIX)) {
			String[] parts = problem.substring(PlacementPayloadHandler.BLOCKER_PREFIX.length()).split("\\|");
			Component name = BuildingNames.of(parts[0]);
			return Component.translatable(Boolean.parseBoolean(parts[2])
				? "civilizations.placement.blocker_site" : "civilizations.placement.blocker",
				name, parts[1], parts[3], parts[4]);
		}
		if (problem.startsWith(Shortage.PROBLEM)) {
			return shortage(Shortage.parse(problem));
		}
		return Component.translatable("civilizations.invalid." + problem.toLowerCase(Locale.ROOT));
	}

	private static Component shortage(List<Shortage> shortages) {
		if (shortages.isEmpty()) {
			return Component.translatable("civilizations.invalid.cannot_afford");
		}
		MutableComponent missing = Component.empty();
		for (Shortage shortage : shortages) {
			if (!missing.getSiblings().isEmpty()) {
				missing.append(", ");
			}
			missing.append(Component.translatable("civilizations.placement.missing", shortage.missing(),
				GoodLabels.name(shortage.good())));
		}
		return Component.translatable("civilizations.placement.short", missing);
	}
}
