package io.github.suhass3106.civilizations.client.hud;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.client.mixin.ToastManagerAccessor;
import io.github.suhass3106.civilizations.client.screen.RoyalScreen;
import io.github.suhass3106.civilizations.client.screen.section.GoodLabels;
import io.github.suhass3106.civilizations.client.theme.Shade;
import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.network.RealmPayloads.ResourceBar;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.ui.view.ResourceTally;
import java.util.List;
import java.util.Optional;
import java.util.function.ToIntFunction;
import java.util.function.ToLongFunction;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class ResourceHud {
	private static final String ERA = "medieval";
	private static final int MARGIN = 6;
	private static final int BAR_WIDTH = 78;
	private static final int BAR_HEIGHT = 13;
	private static final int PITCH = 17;
	private static final int ICON = 16;
	private static final int ICON_OVERHANG = 6;
	private static final int TEXT_PAD = 6;
	private static final int CHANGE_GAP = 4;
	private static final int CHANGE_RISE = 5;
	private static final int EFFECT_ROW = 26;
	private static final int FULL = 100;
	private static final float FADE_FROM = 0.6f;
	private static final SlidingTop TOP = new SlidingTop();

	private record Row(ItemStack icon, String token, ToLongFunction<ResourceTally> amount,
			ToIntFunction<ResourceTally> percent, RollingCount count) {
		private Row(Item icon, String token, ToLongFunction<ResourceTally> amount,
				ToIntFunction<ResourceTally> percent) {
			this(new ItemStack(icon), token, amount, percent, new RollingCount());
		}
	}

	private static List<Row> rows = List.of();
	private static Optional<ResourceTally> tally = Optional.empty();

	private ResourceHud() {
	}

	public static void register() {
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "resources"),
			ResourceHud::draw);
		ClientPlayNetworking.registerGlobalReceiver(ResourceBar.TYPE,
			(payload, context) -> context.client().execute(() -> accept(payload.tally())));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> accept(Optional.empty()));
	}

	private static void accept(Optional<ResourceTally> next) {
		if (rows.isEmpty()) {
			rows = rows();
		}
		tally = next;
		long now = Util.getMillis();
		next.ifPresentOrElse(t -> rows.forEach(row -> row.count().set(row.amount().applyAsLong(t), now)),
			() -> rows.forEach(row -> row.count().reset()));
	}

	private static List<Row> rows() {
		return List.of(
			new Row(GoodLabels.icon(Goods.COINS), "good_coins", ResourceTally::coins, t -> FULL),
			new Row(GoodLabels.icon(GoodLabels.FOOD), "good_food", ResourceTally::food, ResourceTally::foodPercent),
			new Row(GoodLabels.icon(Goods.WOOD), "good_wood", ResourceTally::wood, t -> t.storagePercent(t.wood())),
			new Row(GoodLabels.icon(Goods.ORE), "good_ore", ResourceTally::ore, t -> t.storagePercent(t.ore())),
			new Row(GoodLabels.icon(Goods.METAL), "good_metal", ResourceTally::metal,
				t -> t.storagePercent(t.metal())));
	}

	private static void draw(GuiGraphicsExtractor graphics, DeltaTracker tracker) {
		Minecraft client = Minecraft.getInstance();
		if (tally.isEmpty() || client.player == null || client.gui.hud.isHidden()
				|| client.gui.hud.getDebugOverlay().showDebugScreen()
				|| client.gui.screen() instanceof RoyalScreen) {
			return;
		}
		long now = Util.getMillis();
		int taken = Math.max(effectRows(client.player.getActiveEffects()) * EFFECT_ROW, toastsHeight(client));
		paint(graphics, client.font, Theme.forEra(ERA), tally.get(), TOP.towards(MARGIN + taken, now), now);
	}

	private static int toastsHeight(Minecraft client) {
		return ((ToastManagerAccessor) client.gui.toastManager()).civilizations$occupiedSlots().length()
			* Toast.SLOT_HEIGHT;
	}

	private static int effectRows(Iterable<MobEffectInstance> effects) {
		int count = 0;
		for (MobEffectInstance effect : effects) {
			if (effect.showIcon()) {
				count = Math.max(count, effect.getEffect().value().isBeneficial() ? 1 : 2);
			}
		}
		return count;
	}

	private static void paint(GuiGraphicsExtractor graphics, Font font, Theme theme, ResourceTally shown, int top,
			long now) {
		int right = graphics.guiWidth() - MARGIN;
		int y = top;
		for (Row row : rows) {
			bar(graphics, font, theme, row, row.percent().applyAsInt(shown), right, y, now);
			y += PITCH;
		}
		if (shown.storageNearlyFull()) {
			Component full = Component.translatable("civilizations.hud.storage_full", Amounts.compact(shown.stored()),
				Amounts.compact(shown.capacity()));
			graphics.text(font, full, right - font.width(full), y, theme.colour("banner_bad"));
		}
	}

	private static void bar(GuiGraphicsExtractor graphics, Font font, Theme theme, Row row, int percent, int right,
			int y, long now) {
		int barRight = right - ICON_OVERHANG;
		int left = barRight - BAR_WIDTH;
		int fill = theme.colour(row.token());
		plate(graphics, left - 1, y - 1, barRight + 1, y + BAR_HEIGHT + 1, theme.colour("callout_shadow"));
		plate(graphics, left, y, barRight, y + BAR_HEIGHT, theme.colour("callout_edge"));
		graphics.fill(left + 1, y + 1, barRight - 1, y + BAR_HEIGHT - 1, theme.colour("callout_track"));
		int inner = BAR_WIDTH - 2;
		int filled = inner * Math.clamp(percent, 0, FULL) / FULL;
		if (filled > 0) {
			int fillLeft = barRight - 1 - filled;
			graphics.fillGradient(fillLeft, y + 1, barRight - 1, y + BAR_HEIGHT - 1, Shade.darken(fill, 0.2f),
				Shade.darken(fill, 0.45f));
			graphics.fill(fillLeft, y + 1, barRight - 1, y + 2, Shade.lighten(fill, 0.2f));
		}
		String amount = Amounts.compact(row.count().shown(now));
		int textRight = right - ICON - 2;
		graphics.text(font, amount, textRight - font.width(amount), y + 3, theme.colour("banner_text"));
		graphics.item(row.icon(), right - ICON, y - 2);
		change(graphics, font, theme, row.count(), left - CHANGE_GAP, y + 3, now);
	}

	private static void change(GuiGraphicsExtractor graphics, Font font, Theme theme, RollingCount count, int right,
			int y, long now) {
		long change = count.change(now);
		if (change == 0) {
			return;
		}
		float progress = count.changeProgress(now);
		float visible = progress < FADE_FROM ? 1f : 1f - (progress - FADE_FROM) / (1f - FADE_FROM);
		int alpha = Math.round(visible * 255);
		if (alpha < TEXT_PAD) {
			return;
		}
		String text = Amounts.signed(change);
		int colour = theme.colour(change > 0 ? "hud_gain" : "banner_bad") & 0xFFFFFF | alpha << 24;
		graphics.text(font, text, right - font.width(text), y - Math.round(progress * CHANGE_RISE), colour);
	}

	private static void plate(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom, int colour) {
		graphics.fill(left + 1, top, right - 1, bottom, colour);
		graphics.fill(left, top + 1, left + 1, bottom - 1, colour);
		graphics.fill(right - 1, top + 1, right, bottom - 1, colour);
	}
}
