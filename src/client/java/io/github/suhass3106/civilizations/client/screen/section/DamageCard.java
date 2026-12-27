package io.github.suhass3106.civilizations.client.screen.section;

import io.github.suhass3106.civilizations.client.screen.Sections;
import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.network.RealmPayloads.RepairAllRequest;
import io.github.suhass3106.civilizations.network.RealmPayloads.RepairRequest;
import io.github.suhass3106.civilizations.ui.view.ViewPart.DamagePart;
import io.github.suhass3106.civilizations.ui.view.ViewPart.DamageRow;
import io.wispforest.owo.ui.component.ButtonComponent;
import io.wispforest.owo.ui.container.FlowLayout;
import java.util.Optional;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.chat.Component;

final class DamageCard {
	private static final int BUTTON_HEIGHT = 14;
	private static final int PERCENT_WIDTH = 24;
	private static final int GAP = 2;

	private DamageCard() {
	}

	static FlowLayout build(DamagePart damage, Theme theme, int width, int height) {
		FlowLayout card = Sections.column(GAP);
		ButtonComponent all = Sections.button(Component.translatable("civilizations.repair.all"), width, BUTTON_HEIGHT,
			() -> ClientPlayNetworking.send(new RepairAllRequest()));
		boolean canStart = damage.rows().stream().anyMatch(row -> refusal(damage, row).isEmpty());
		all.active(canStart);
		if (damage.siege()) {
			all.tooltip(Component.translatable("civilizations.repair.under_siege"));
		}
		card.child(all);
		int inner = width - Sections.GUTTER;
		FlowLayout rows = Sections.column(GAP * 2);
		damage.rows().forEach(row -> rows.child(row(damage, row, theme, inner)));
		card.child(Sections.scroll(theme, width, height - BUTTON_HEIGHT - GAP, rows));
		return card;
	}

	private static FlowLayout row(DamagePart damage, DamageRow row, Theme theme, int width) {
		FlowLayout card = Sections.column(1);
		card.child(Sections.cell(theme, "ink", Sections.buildingName(row.name()), width));
		card.child(Sections.cell(theme, "ink_muted", GoodLabels.costs(row.price()), width));
		FlowLayout line = Sections.fixedRow(width, BUTTON_HEIGHT, GAP);
		line.child(Sections.cell(theme, "negative", Component.literal(row.percent() + "%"), PERCENT_WIDTH));
		ButtonComponent repair = Sections.button(
			Component.translatable(row.repairing() ? "civilizations.repair.working" : "civilizations.repair.start"),
			width - PERCENT_WIDTH - GAP, BUTTON_HEIGHT, () -> ClientPlayNetworking.send(new RepairRequest(row.id())));
		Optional<Component> refusal = refusal(damage, row);
		repair.active(refusal.isEmpty());
		refusal.ifPresent(reason -> Sections.explain(repair, reason));
		line.child(repair);
		card.child(line);
		return card;
	}

	private static Optional<Component> refusal(DamagePart damage, DamageRow row) {
		if (row.repairing()) {
			return Optional.of(Component.translatable("civilizations.repair.already_repairing"));
		}
		if (damage.siege()) {
			return Optional.of(Component.translatable("civilizations.repair.under_siege"));
		}
		return row.missing().isEmpty() ? Optional.empty()
			: Optional.of(Component.translatable("civilizations.repair.missing", GoodLabels.costs(row.missing())));
	}
}
