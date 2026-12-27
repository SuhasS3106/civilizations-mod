package io.github.suhass3106.civilizations.client.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.military.craft.CraftBody;
import io.github.suhass3106.civilizations.military.craft.DeckAnchor;
import io.github.suhass3106.civilizations.network.SeatPayloads.Kind;
import io.github.suhass3106.civilizations.network.SeatPayloads.SeatAsk;
import io.github.suhass3106.civilizations.network.SeatPayloads.SeatList;
import io.github.suhass3106.civilizations.network.SeatPayloads.SeatRow;
import io.github.suhass3106.civilizations.sim.military.craft.SeatRequests;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

final class SeatHud {
	private static final int SHOW_TICKS = 100;
	private static final int MARGIN = 10;
	private static final int ROW_HEIGHT = 12;
	private static final int PANEL_PADDING = 4;
	private static final int ABOVE_HOTBAR = 52;
	private static final int BAR_HEIGHT = 3;
	private static final int BG = 0x90000000;
	private static final int BRIGHT = 0xFFFFFFFF;
	private static final int NORMAL = 0xFFD0D0D0;
	private static final int GREY = 0xFF888888;
	private static final int AMBER = 0xFFFFAA00;

	private static SeatList list;
	private static int listTicks;
	private static SeatAsk ask;
	private static int askTicks;

	private SeatHud() {
	}

	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(SeatList.TYPE, (payload, context) -> {
			list = payload;
			listTicks = SHOW_TICKS;
		});
		ClientPlayNetworking.registerGlobalReceiver(SeatAsk.TYPE, (payload, context) -> {
			ask = payload;
			askTicks = payload.ticks();
		});
		ClientTickEvents.END_CLIENT_TICK.register(SeatHud::tick);
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "seats"), SeatHud::draw);
	}

	static void forget() {
		list = null;
		listTicks = 0;
		ask = null;
		askTicks = 0;
	}

	static boolean hasAsk() {
		return ask != null && askTicks > 0;
	}

	static void clearAsk() {
		ask = null;
		askTicks = 0;
	}

	private static void tick(Minecraft client) {
		if (client.player == null || !(client.player.getVehicle() instanceof CraftBody)
				&& !(client.player.getVehicle() instanceof DeckAnchor)) {
			forget();
			return;
		}
		if (listTicks > 0) {
			listTicks--;
		}
		if (askTicks > 0) {
			askTicks--;
			if (askTicks == 0) {
				ask = null;
			}
		}
	}

	private static void draw(GuiGraphicsExtractor graphics, DeltaTracker tracker) {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null) {
			return;
		}
		if (list != null && list.rows().size() > 1 && (listTicks > 0 || SeatKeys.isCtrlDown(client))) {
			drawList(graphics, client, list);
		}
		if (ask != null && askTicks > 0) {
			drawAsk(graphics, client, ask, askTicks);
		}
	}

	private static void drawList(GuiGraphicsExtractor graphics, Minecraft client, SeatList current) {
		int rows = current.rows().size();
		int height = rows * ROW_HEIGHT + PANEL_PADDING * 2;
		int top = (graphics.guiHeight() - height) / 2;
		int maxWidth = 0;
		Component[] lines = new Component[rows];
		for (int i = 0; i < rows; i++) {
			SeatRow row = current.rows().get(i);
			String occupant = row.kind() == Kind.EMPTY
				? Component.translatable("civilizations.seats.empty").getString()
				: row.name();
			lines[i] = Component.literal((i + 1) + "  " + roleLabel(row.role()) + "  " + occupant);
			maxWidth = Math.max(maxWidth, client.font.width(lines[i]));
		}
		int width = maxWidth + PANEL_PADDING * 2;
		graphics.fill(MARGIN, top, MARGIN + width, top + height, BG);
		for (int i = 0; i < rows; i++) {
			SeatRow row = current.rows().get(i);
			int colour = i == current.own() ? BRIGHT : row.kind() == Kind.EMPTY ? GREY : NORMAL;
			graphics.text(client.font, lines[i], MARGIN + PANEL_PADDING, top + PANEL_PADDING + i * ROW_HEIGHT, colour);
		}
	}

	private static void drawAsk(GuiGraphicsExtractor graphics, Minecraft client, SeatAsk current, int remaining) {
		Component text = Component.translatable("civilizations.seats.ask", current.player(), roleLabel(current.role()));
		int textWidth = client.font.width(text);
		int width = textWidth + PANEL_PADDING * 2;
		int left = (graphics.guiWidth() - width) / 2;
		int top = graphics.guiHeight() - ABOVE_HOTBAR;
		graphics.fill(left, top, left + width, top + ROW_HEIGHT + BAR_HEIGHT + PANEL_PADDING * 2, BG);
		graphics.text(client.font, text, left + PANEL_PADDING, top + PANEL_PADDING, BRIGHT);
		int barTop = top + PANEL_PADDING + ROW_HEIGHT;
		int barWidth = (int) Math.round(textWidth * Math.clamp((double) remaining / SeatRequests.LASTS, 0, 1));
		graphics.fill(left + PANEL_PADDING, barTop, left + PANEL_PADDING + barWidth, barTop + BAR_HEIGHT, AMBER);
	}

	private static String roleLabel(String role) {
		return Component.translatable("civilizations.seat." + role).getString();
	}
}
