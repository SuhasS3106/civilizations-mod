package io.github.suhass3106.civilizations.client.screen.section;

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
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public final class RealmSection {
	private static final int MAX_MAP_SIDE = 160;
	private static final int LEFT_WIDTH = 86;
	private static final int RIGHT_WIDTH = 94;
	private static final int GAP = 6;
	private static final int CHRONICLE_LINES = 4;
	private static final int DAYS = 7;

	private RealmSection() {
	}

	public static FlowLayout build(RealmView view, int height, MapTerrainTexture terrainTexture,
			MapCameraState camera) {
		Theme theme = Theme.forEra(view.header().era());
		FlowLayout root = Sections.fixedRow(Sections.WIDTH, height, GAP);
		root.child(left(view, theme, height));
		int mapSide = Math.min(MAX_MAP_SIDE, height);
		root.child(new MapComponent(mapSide, view.map(), view.markers(), view.build(), view.territory(),
			view.resources().links(), theme, terrainTexture, camera));
		root.child(right(view, theme, height));
		root.verticalAlignment(VerticalAlignment.CENTER);
		return root;
	}

	private static FlowLayout left(RealmView view, Theme theme, int height) {
		ViewPart.Header header = view.header();
		int inner = LEFT_WIDTH - 10;
		FlowLayout card = Sections.card(theme, LEFT_WIDTH, height);
		card.child(Sections.cell(theme, "head", Component.literal(header.villageName()), inner));
		if (header.settlements().size() > 1) {
			card.child(settlementSwitcher(header, inner));
		}
		header.stage().ifPresent(stage -> card.child(Sections.text(theme, "ink_muted",
			"civilizations.stage." + stage.name().toLowerCase(Locale.ROOT))));
		int approval = (int) Math.round(header.approval());
		Meters.Tier tier = Meters.approvalTier(header.approval(), view.approval().strikeThreshold());
		card.child(Sections.text(theme, "ink", "civilizations.realm.approval", approval));
		card.child(Sections.bar(theme, inner, 5, Meters.percent(approval, 100), Sections.tierToken(tier)));
		card.child(Sections.text(theme, "head", "civilizations.realm.news"));
		int from = Math.max(0, header.chronicle().size() - CHRONICLE_LINES);
		for (String entry : header.chronicle().subList(from, header.chronicle().size())) {
			String text = ChronicleText.format(entry,
				id -> Component.translatable("civilizations.building." + Sections.shortId(id)).getString());
			card.child(Sections.cell(theme, "ink_muted", Component.literal(text), inner));
		}
		return card;
	}

	private static FlowLayout right(RealmView view, Theme theme, int height) {
		ViewPart.Header header = view.header();
		ViewPart.TreasuryPart treasury = view.treasury();
		int inner = RIGHT_WIDTH - 10;
		FlowLayout card = Sections.card(theme, RIGHT_WIDTH, height);
		card.child(stat(theme, Items.GOLD_INGOT,
			Component.literal(String.format(Locale.ROOT, "%,d", header.coins())), "crowns"));
		int food = Meters.percent(treasury.forecast().foodProduced(), treasury.forecast().foodEaten());
		card.child(stat(theme, Items.WHEAT, Component.literal(food + "%"), "food"));
		card.child(Sections.bar(theme, inner, 5, food, food >= 100 ? "positive" : "negative"));
		int beds = Meters.percent(header.living(), header.beds());
		card.child(stat(theme, Items.OAK_DOOR,
			Component.literal(header.living() + " / " + header.beds()), "people"));
		card.child(Sections.bar(theme, inner, 5, beds, beds >= 100 ? "negative" : "positive"));
		card.child(Sections.text(theme, "head", "civilizations.realm.ledger"));
		List<DayAccount> ledger = treasury.ledger();
		card.child(Sections.chart(theme, ledger.subList(Math.max(0, ledger.size() - DAYS), ledger.size()),
			8, 4, 16, false));
		return card;
	}

	private static FlowLayout stat(Theme theme, Item item, Component value, String key) {
		FlowLayout row = Sections.row(5);
		row.child(Sections.icon(item, 16));
		FlowLayout words = Sections.column(1);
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
