package io.github.suhass3106.civilizations.client.screen;

import io.github.suhass3106.civilizations.client.input.CivKeys;
import io.github.suhass3106.civilizations.client.realm.ClientRealm;
import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.network.RealmPayloads.Welcome;
import io.wispforest.owo.ui.base.BaseOwoScreen;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.container.UIContainers;
import io.wispforest.owo.ui.core.HorizontalAlignment;
import io.wispforest.owo.ui.core.Insets;
import io.wispforest.owo.ui.core.OwoUIAdapter;
import io.wispforest.owo.ui.core.Sizing;
import io.wispforest.owo.ui.core.Surface;
import io.wispforest.owo.ui.core.VerticalAlignment;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public final class WelcomeScreen extends BaseOwoScreen<FlowLayout> {
	private static final int WIDTH = 296;
	private static final int PADDING = 8;
	private static final int ICON_SIZE = 16;
	private static final int ICON_GAP = 8;
	private static final int TEXT_WIDTH = WIDTH - 2 * PADDING - ICON_SIZE - ICON_GAP;
	private static final int HEADER_HEIGHT = 30;
	private static final int BUTTON_GAP = 4;
	private static final int BUTTON_WIDTH = (WIDTH - BUTTON_GAP) / 2;
	private static final int BUTTON_HEIGHT = 20;

	private final Welcome welcome;

	public WelcomeScreen(Welcome welcome) {
		super(Component.translatable("civilizations.welcome.title"));
		this.welcome = welcome;
	}

	static Component keyText(boolean unbound, Component key) {
		return unbound ? Component.translatable("civilizations.welcome.no_key")
			: Component.translatable("civilizations.welcome.key", key);
	}

	static Component startText(boolean nearSettlement) {
		return nearSettlement ? Component.translatable("civilizations.welcome.near")
			: Component.translatable("civilizations.welcome.far");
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
		frame.child(buttons());
		root.child(frame);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (CivKeys.ROYAL.matches(event)) {
			openRoyalScreen();
			return true;
		}
		return super.keyPressed(event);
	}

	private void openRoyalScreen() {
		onClose();
		ClientRealm.requestScreen();
	}

	private static FlowLayout header(Theme theme) {
		FlowLayout header = Sections.fixedRow(WIDTH, HEADER_HEIGHT, 6);
		header.surface(Sections.boxed(theme, "header", "frame_edge"));
		header.padding(Insets.left(PADDING));
		header.child(Sections.icon(RoyalScreen.crown(), ICON_SIZE));
		FlowLayout names = Sections.column(2);
		names.child(Sections.text(theme, "banner_title", "civilizations.welcome.title"));
		names.child(Sections.text(theme, "banner_text", "civilizations.welcome.subtitle"));
		header.child(names);
		return header;
	}

	private FlowLayout body(Theme theme) {
		FlowLayout body = Sections.panel(theme, Sizing.fixed(WIDTH), Sizing.content());
		body.padding(Insets.of(PADDING));
		body.gap(7);
		body.child(line(theme, Items.EMERALD, Component.translatable("civilizations.welcome.goal")));
		body.child(line(theme, Items.BELL, Component.translatable("civilizations.welcome.crown")));
		body.child(line(theme, Items.WRITABLE_BOOK,
			keyText(CivKeys.ROYAL.isUnbound(), CivKeys.ROYAL.getTranslatedKeyMessage())));
		body.child(line(theme, Items.COMPASS, startText(welcome.nearSettlement())));
		return body;
	}

	private static FlowLayout line(Theme theme, Item icon, Component text) {
		FlowLayout line = Sections.row(ICON_GAP);
		line.child(Sections.icon(icon, ICON_SIZE));
		line.child(Sections.cell(theme, "ink", text, TEXT_WIDTH));
		return line;
	}

	private FlowLayout buttons() {
		FlowLayout bar = Sections.fixedRow(WIDTH, BUTTON_HEIGHT, BUTTON_GAP);
		bar.child(Sections.button(Component.translatable("civilizations.welcome.open"), BUTTON_WIDTH, BUTTON_HEIGHT,
			this::openRoyalScreen));
		bar.child(Sections.button(Component.translatable("civilizations.realm.close"), BUTTON_WIDTH, BUTTON_HEIGHT,
			this::onClose));
		return bar;
	}
}
