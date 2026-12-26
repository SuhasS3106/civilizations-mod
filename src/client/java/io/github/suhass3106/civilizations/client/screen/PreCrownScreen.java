package io.github.suhass3106.civilizations.client.screen;

import io.github.suhass3106.civilizations.client.realm.ClientMembers;
import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.network.MemberPayloads.JoinKingdom;
import io.github.suhass3106.civilizations.network.RealmPayloads.ActionResult;
import io.github.suhass3106.civilizations.network.RealmPayloads.PayFine;
import io.github.suhass3106.civilizations.network.RealmPayloads.ReputationView;
import io.github.suhass3106.civilizations.sim.reputation.Standing;
import io.github.suhass3106.civilizations.ui.view.CrownPath;
import io.wispforest.owo.ui.base.BaseOwoScreen;
import io.wispforest.owo.ui.component.LabelComponent;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.container.UIContainers;
import io.wispforest.owo.ui.core.HorizontalAlignment;
import io.wispforest.owo.ui.core.Insets;
import io.wispforest.owo.ui.core.OwoUIAdapter;
import io.wispforest.owo.ui.core.Sizing;
import io.wispforest.owo.ui.core.Surface;
import io.wispforest.owo.ui.core.VerticalAlignment;
import java.util.Locale;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public final class PreCrownScreen extends BaseOwoScreen<FlowLayout> {
	private static final int WIDTH = 236;
	private static final int PADDING = 8;
	private static final int INNER = WIDTH - 2 * PADDING;
	private static final int HEADER_HEIGHT = 30;
	private static final int SCORE_WIDTH = 100;
	private static final int BAR_HEIGHT = 9;
	private static final int BAR_SEGMENTS = 10;
	private static final int ROW_HEIGHT = 20;
	private static final int AMOUNT_WIDTH = 30;
	private static final int BUTTON_GAP = 4;
	private static final int BUTTON_WIDTH = (WIDTH - BUTTON_GAP) / 2;

	private final ReputationView view;
	private LabelComponent advice;

	public PreCrownScreen(ReputationView view) {
		super(Component.translatable("civilizations.precrown.title"));
		this.view = view;
	}

	@Override
	protected OwoUIAdapter<FlowLayout> createAdapter() {
		return OwoUIAdapter.create(this, UIContainers::verticalFlow);
	}

	@Override
	protected void build(FlowLayout root) {
		Theme theme = Theme.current();
		root.surface(Surface.VANILLA_TRANSLUCENT);
		root.alignment(HorizontalAlignment.CENTER, VerticalAlignment.CENTER);
		FlowLayout frame = Sections.column(3);
		frame.surface(Sections.boxed(theme, "frame", "frame_edge"));
		frame.padding(Insets.of(6));
		frame.child(header(theme));
		frame.child(body(theme));
		ClientMembers.invitations().forEach(invitation -> frame.child(Sections.button(
			Component.translatable("civilizations.member.join", invitation.kingdomName()), WIDTH, 20,
			() -> ClientPlayNetworking.send(new JoinKingdom(invitation.kingdomId())))));
		frame.child(buttons());
		root.child(frame);
	}

	public void onResult(ActionResult result) {
		if (advice != null) {
			advice.text(Component.translatable(result.messageKey(), result.args().toArray()));
			advice.color(Theme.current().color(result.ok() ? "positive" : "negative"));
		}
	}

	private FlowLayout header(Theme theme) {
		FlowLayout header = Sections.fixedRow(WIDTH, HEADER_HEIGHT, 6);
		header.surface(Sections.boxed(theme, "header", "frame_edge"));
		header.padding(Insets.left(PADDING));
		header.child(Sections.icon(view.kingdom().isPresent() ? RoyalScreen.crown() : Items.COMPASS, 16));
		FlowLayout names = Sections.column(2);
		names.child(Sections.text(theme, "banner_title", view.kingdom().<Component>map(Component::literal)
			.orElse(Component.translatable("civilizations.precrown.no_kingdom"))));
		names.child(Sections.text(theme, "banner_text", view.village()
			.<Component>map(name -> Component.translatable("civilizations.precrown.nearest", name))
			.orElse(Component.translatable("civilizations.precrown.no_village"))));
		header.child(names);
		return header;
	}

	private FlowLayout body(Theme theme) {
		CrownPath path = CrownPath.of(view.kingdom().isPresent(), view.reputation(), view.threshold(),
			view.eligible());
		FlowLayout body = Sections.panel(theme, Sizing.fixed(WIDTH), Sizing.content());
		body.padding(Insets.of(PADDING));
		body.gap(4);
		if (path.step() != CrownPath.Step.NO_KINGDOM) {
			standing(theme, path, body);
		}
		advice = Sections.cell(theme, path.step() == CrownPath.Step.READY ? "positive" : "ink",
			Component.translatable(path.step().textKey(), path.missing()), INNER);
		body.child(advice);
		if (path.step() == CrownPath.Step.EARN || path.step() == CrownPath.Step.REPAIR) {
			gains(theme, body);
		}
		return body;
	}

	private void standing(Theme theme, CrownPath path, FlowLayout body) {
		String name = view.standing().name().toLowerCase(Locale.ROOT);
		FlowLayout summary = Sections.fixedRow(INNER, 20, 0);
		FlowLayout label = Sections.fixedRow(INNER - SCORE_WIDTH, 20, 0);
		label.child(Sections.big(theme, token(view.standing()),
			Component.translatable("civilizations.standing.label." + name), 2));
		summary.child(label);
		summary.child(Sections.cellRight(theme, "ink", Component.translatable("civilizations.precrown.reputation",
			view.reputation(), view.threshold()), SCORE_WIDTH));
		body.child(summary);
		body.child(Sections.cell(theme, "ink_muted",
			Component.translatable("civilizations.precrown.standing." + name), INNER));
		if (view.hero()) {
			FlowLayout hero = Sections.row(4);
			hero.child(Sections.icon(Items.TOTEM_OF_UNDYING, 12));
			hero.child(Sections.text(theme, "positive", "civilizations.precrown.hero"));
			body.child(hero);
		}
		body.child(Sections.bar(theme, INNER, BAR_HEIGHT, path.percent(), barToken(path.step()))
			.segments(BAR_SEGMENTS));
	}

	private void gains(Theme theme, FlowLayout body) {
		LabelComponent title = Sections.text(theme, "head", "civilizations.precrown.gain");
		title.margins(Insets.top(4));
		body.child(title);
		FlowLayout rows = Sections.column(2);
		view.amounts().forEach((event, amount) -> rows.child(gain(theme, event, amount)));
		body.child(rows);
	}

	private static FlowLayout gain(Theme theme, String event, int amount) {
		FlowLayout row = Sections.fixedRow(INNER, ROW_HEIGHT, 6);
		row.surface(Sections.boxed(theme, "card", "edge"));
		row.padding(Insets.horizontal(6));
		row.child(Sections.icon(gainIcon(event), 16));
		row.child(Sections.cell(theme, "ink", Component.translatable("civilizations.reputation." + event),
			INNER - AMOUNT_WIDTH - 40));
		row.child(Sections.cellRight(theme, "positive", Component.literal("+" + amount), AMOUNT_WIDTH));
		return row;
	}

	private FlowLayout buttons() {
		FlowLayout bar = Sections.fixedRow(WIDTH, 20, BUTTON_GAP);
		bar.horizontalAlignment(HorizontalAlignment.RIGHT);
		if (view.reputation() < 0 && view.fine() > 0) {
			view.kingdomId().ifPresent(id -> bar.child(Sections.button(
				Component.translatable("civilizations.diplomacy.pay_fine", view.fine()), BUTTON_WIDTH, 20,
				() -> ClientPlayNetworking.send(new PayFine(id)))));
		}
		bar.child(Sections.button(Component.translatable("civilizations.realm.close"), BUTTON_WIDTH, 20,
			this::onClose));
		return bar;
	}

	private static String token(Standing standing) {
		return switch (standing) {
			case FRIENDLY -> "positive";
			case NEUTRAL -> "head";
			case WARNED, HOSTILE -> "negative";
		};
	}

	private static String barToken(CrownPath.Step step) {
		return switch (step) {
			case READY -> "positive";
			case REPAIR -> "negative";
			case EARN, NO_KINGDOM -> "accent";
		};
	}

	private static Item gainIcon(String event) {
		return switch (event) {
			case "trade" -> Items.EMERALD;
			case "golem_repair" -> Items.IRON_INGOT;
			case "surface_mob_kill" -> Items.IRON_SWORD;
			default -> Items.PAPER;
		};
	}
}
