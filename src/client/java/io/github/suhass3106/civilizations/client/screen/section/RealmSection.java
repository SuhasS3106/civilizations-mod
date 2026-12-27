package io.github.suhass3106.civilizations.client.screen.section;

import io.github.suhass3106.civilizations.client.map.FogTexture;
import io.github.suhass3106.civilizations.client.map.ForecastTextures;
import io.github.suhass3106.civilizations.client.map.MapCameraState;
import io.github.suhass3106.civilizations.client.map.MapTerrainTexture;
import io.github.suhass3106.civilizations.client.screen.MapComponent;
import io.github.suhass3106.civilizations.client.screen.Sections;
import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.network.RealmPayloads.SelectSettlement;
import io.github.suhass3106.civilizations.sim.DayAccount;
import io.github.suhass3106.civilizations.ui.view.ChronicleText;
import io.github.suhass3106.civilizations.ui.view.Meters;
import io.github.suhass3106.civilizations.ui.view.RealmView;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.core.VerticalAlignment;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public final class RealmSection {
	private static final int MAX_MAP_SIDE = 160;
	private static final int LEFT_WIDTH = 86;
	private static final int RIGHT_WIDTH = 94;
	private static final int GAP = 6;
	private static final int CHRONICLE_LINES = 8;
	private static final int LEAST_DAMAGE_HEIGHT = 48;
	private static final int DAYS = 7;

	private RealmSection() {
	}

	public record Built(FlowLayout root, MapComponent map) {
	}

	public static boolean changesCards(ViewPart part) {
		return part instanceof ViewPart.Header || part instanceof ViewPart.TreasuryPart
			|| part instanceof ViewPart.ApprovalPart || part instanceof ViewPart.DamagePart;
	}

	public static boolean changesMap(ViewPart part) {
		return part instanceof ViewPart.MarkersPart || part instanceof ViewPart.MapPart
			|| part instanceof ViewPart.TerritoryPart || part instanceof ViewPart.BuildPart
			|| part instanceof ViewPart.ResourcesPart || part instanceof ViewPart.SettlementsPart
			|| part instanceof ViewPart.SightPart || part instanceof ViewPart.RadarPart;
	}

	public static Built build(RealmView view, int width, int height, MapTerrainTexture terrainTexture,
			ForecastTextures forecastTextures, FogTexture fogTexture, MapCameraState camera) {
		Theme theme = Theme.forEra(view.header().era());
		int gap = width >= Sections.WIDTH ? GAP : Math.max(3, Math.min(GAP, width / 50));
		int leftWidth = width >= Sections.WIDTH ? LEFT_WIDTH : Math.max(68, width * LEFT_WIDTH / Sections.WIDTH);
		int rightWidth = width >= Sections.WIDTH ? RIGHT_WIDTH : Math.max(76, width * RIGHT_WIDTH / Sections.WIDTH);
		int mapSide = Math.max(48, Math.min(MAX_MAP_SIDE, Math.min(height, width - leftWidth - rightWidth - 2 * gap)));
		FlowLayout root = Sections.fixedRow(width, height, gap);
		root.child(left(view, theme, leftWidth, height));
		MapComponent map = new MapComponent(mapSide, view, theme, terrainTexture, forecastTextures, fogTexture,
			camera);
		root.child(map);
		root.child(right(view, theme, rightWidth, height));
		root.verticalAlignment(VerticalAlignment.CENTER);
		return new Built(root, map);
	}

	private static FlowLayout left(RealmView view, Theme theme, int width, int height) {
		ViewPart.Header header = view.header();
		int inner = width - 10;
		FlowLayout card = Sections.card(theme, width, height);
		card.allowOverflow(false);
		int usedHeight = 10;
		Component name = Component.literal(header.villageName());
		card.child(Sections.cell(theme, "head", name, inner));
		usedHeight += textHeight(name, inner) + 2;
		if (header.settlements().size() > 1) {
			card.child(settlementSwitcher(header, inner));
			usedHeight += 18;
		}
		if (header.stage().isPresent()) {
			Component stageText = Component.translatable(
				"civilizations.stage." + header.stage().get().name().toLowerCase(Locale.ROOT));
			card.child(Sections.cell(theme, "ink_muted", stageText, inner));
			usedHeight += textHeight(stageText, inner) + 2;
		}
		int approval = (int) Math.round(header.approval());
		Meters.Tier tier = Meters.approvalTier(header.approval(), view.approval().strikeThreshold());
		Component approvalText = Component.translatable("civilizations.realm.approval", approval);
		card.child(Sections.cell(theme, "ink", approvalText, inner));
		usedHeight += textHeight(approvalText, inner) + 2;
		card.child(Sections.bar(theme, inner, Sections.SLIM_BAR, Meters.percent(approval, 100),
			Sections.tierToken(tier)));
		usedHeight += Sections.SLIM_BAR + 2;
		if (!view.damage().rows().isEmpty()) {
			Component damageHead = Component.translatable("civilizations.repair.damage");
			card.child(Sections.cell(theme, "head", damageHead, inner));
			usedHeight += textHeight(damageHead, inner) + 2;
			int damageHeight = Math.max(LEAST_DAMAGE_HEIGHT, (height - usedHeight) * 2 / 3);
			card.child(DamageCard.build(view.damage(), theme, inner, damageHeight));
			usedHeight += damageHeight + 2;
		}
		Component newsHead = Component.translatable("civilizations.realm.news");
		card.child(Sections.cell(theme, "head", newsHead, inner));
		usedHeight += textHeight(newsHead, inner) + 2;
		FlowLayout news = Sections.column(2);
		int from = Math.max(0, header.chronicle().size() - CHRONICLE_LINES);
		for (String entry : header.chronicle().subList(from, header.chronicle().size())) {
			String text = ChronicleText.format(entry,
				id -> Sections.buildingName(id).getString());
			news.child(Sections.cell(theme, "ink_muted", Component.literal(text), inner - Sections.GUTTER));
		}
		int newsHeight = Math.max(18, height - usedHeight);
		card.child(Sections.scroll(theme, inner, newsHeight, news));
		return card;
	}

	private static int textHeight(Component text, int width) {
		Font font = Minecraft.getInstance().font;
		return Math.max(1, font.split(text, width).size()) * font.lineHeight;
	}

	private static FlowLayout right(RealmView view, Theme theme, int width, int height) {
		ViewPart.Header header = view.header();
		ViewPart.TreasuryPart treasury = view.treasury();
		int inner = width - 10;
		boolean compact = height < 136;
		FlowLayout card = Sections.card(theme, width, height);
		card.gap(compact ? 1 : 2);
		card.child(stat(theme, Items.GOLD_INGOT,
			Component.literal(String.format(Locale.ROOT, "%,d", header.coins())), "crowns", compact));
		int food = Meters.percent(treasury.forecast().foodProduced(), treasury.forecast().foodEaten());
		card.child(stat(theme, Items.WHEAT, Component.literal(food + "%"), "food", compact));
		card.child(Sections.bar(theme, inner, Sections.SLIM_BAR, food, food >= 100 ? "positive" : "negative"));
		int beds = Meters.percent(header.living(), header.beds());
		card.child(stat(theme, Items.OAK_DOOR,
			Component.literal(header.living() + " / " + header.beds()), "people", compact));
		card.child(Sections.bar(theme, inner, Sections.SLIM_BAR, beds, beds >= 100 ? "negative" : "positive"));
		card.child(Sections.text(theme, "head", "civilizations.realm.ledger"));
		int fixedHeight = (compact ? 79 : 88) + 2 * Sections.SLIM_BAR;
		int chartHalf = Math.clamp((height - fixedHeight - 1) / 2, 6, 16);
		int barWidth = width >= RIGHT_WIDTH ? 8 : Math.max(4, (inner - (DAYS - 1) * 2) / DAYS);
		int barGap = width >= RIGHT_WIDTH ? 4 : Math.max(2, (inner - DAYS * barWidth) / (DAYS - 1));
		List<DayAccount> ledger = treasury.ledger();
		card.child(Sections.chart(theme, ledger.subList(Math.max(0, ledger.size() - DAYS), ledger.size()),
			barWidth, barGap, chartHalf, false));
		return card;
	}

	private static FlowLayout stat(Theme theme, Item item, Component value, String key, boolean compact) {
		FlowLayout row = Sections.row(5);
		row.child(Sections.icon(item, 16));
		FlowLayout words = Sections.column(compact ? 0 : 1);
		words.child(Sections.text(theme, "ink", value));
		words.child(Sections.text(theme, "ink_muted", "civilizations.realm.stat." + key));
		row.child(words);
		return row;
	}

	private static FlowLayout settlementSwitcher(ViewPart.Header header, int width) {
		List<ViewPart.SettlementRow> list = header.settlements();
		int idx = 0;
		for (int i = 0; i < list.size(); i++) {
			if (list.get(i).villageId() == header.villageId()) {
				idx = i;
				break;
			}
		}
		int prevId = list.get((idx + list.size() - 1) % list.size()).villageId();
		int nextId = list.get((idx + 1) % list.size()).villageId();
		FlowLayout row = Sections.fixedRow(width, 16, 2);
		row.child(Sections.button(Component.literal("<"), 16, 14,
			() -> ClientPlayNetworking.send(new SelectSettlement(prevId))));
		row.child(Sections.button(Component.translatable("civilizations.realm.switch_settlement", idx + 1, list.size()),
			Math.max(24, width - 36), 14, () -> ClientPlayNetworking.send(new SelectSettlement(nextId))));
		row.child(Sections.button(Component.literal(">"), 16, 14,
			() -> ClientPlayNetworking.send(new SelectSettlement(nextId))));
		return row;
	}
}
