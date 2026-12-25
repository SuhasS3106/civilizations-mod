package io.github.suhass3106.civilizations.client.hud;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.client.input.CivKeys;
import io.github.suhass3106.civilizations.network.SquadSeen;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class SquadStatsHud {
	private static final int BELOW_THE_MIDDLE = 16;
	private static final int ROW = 10;
	private static final int WHITE = 0xFFFFFFFF;
	private static final int RED = 0xFFFF7070;
	private static final int GREEN = 0xFF80E080;

	private static SquadSeen seen = SquadSeen.NOTHING;
	private static boolean shown = true;

	private SquadStatsHud() {
	}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(SquadSeen.TYPE, (payload, context) -> seen = payload);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> seen = SquadSeen.NOTHING);
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (CivKeys.SQUAD_STATS.consumeClick()) {
				shown = !shown;
			}
		});
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "squad_stats"),
			SquadStatsHud::draw);
	}

	private static void draw(GuiGraphicsExtractor graphics, DeltaTracker tracker) {
		Minecraft client = Minecraft.getInstance();
		if (!shown || seen.equals(SquadSeen.NOTHING) || client.gui.hud.isHidden()) {
			return;
		}
		Font font = client.font;
		int y = graphics.guiHeight() / 2 + BELOW_THE_MIDDLE;
		centred(graphics, font, title(), y, colour());
		centred(graphics, font, Component.translatable("civilizations.hud.squad_state." + seen.state()), y + ROW, WHITE);
	}

	private static Component title() {
		Identifier unit = Identifier.parse(seen.unit());
		Component name = Component.translatableWithFallback(
			"civilizations.unit." + unit.getNamespace() + "." + unit.getPath(), unit.getPath().replace('_', ' '));
		return Component.translatable(seen.exact() ? "civilizations.hud.squad" : "civilizations.hud.squad_about",
			name, seen.size());
	}

	private static int colour() {
		return switch (seen.relation()) {
			case "enemy" -> RED;
			case "self", "ally" -> GREEN;
			default -> WHITE;
		};
	}

	private static void centred(GuiGraphicsExtractor graphics, Font font, Component text, int y, int colour) {
		graphics.text(font, text, (graphics.guiWidth() - font.width(text)) / 2, y, colour);
	}
}
