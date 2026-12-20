package io.github.suhass3106.civilizations.client.screen;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.client.input.CivKeys;
import io.github.suhass3106.civilizations.client.map.MapCameraState;
import io.github.suhass3106.civilizations.client.map.MapSpriteRegistry;
import io.github.suhass3106.civilizations.client.map.MapTerrainTexture;
import io.github.suhass3106.civilizations.client.realm.ClientRealm;
import io.github.suhass3106.civilizations.client.screen.section.ApprovalSection;
import io.github.suhass3106.civilizations.client.screen.section.BuildSection;
import io.github.suhass3106.civilizations.client.screen.section.CitizensSection;
import io.github.suhass3106.civilizations.client.screen.section.DiplomacySection;
import io.github.suhass3106.civilizations.client.screen.section.RealmSection;
import io.github.suhass3106.civilizations.client.screen.section.RailSection;
import io.github.suhass3106.civilizations.client.screen.section.ResourcesSection;
import io.github.suhass3106.civilizations.client.screen.section.TreasurySection;
import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.ui.view.RealmView;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import io.wispforest.owo.ui.base.BaseOwoScreen;
import io.wispforest.owo.ui.component.LabelComponent;
import io.wispforest.owo.ui.component.TextBoxComponent;
import io.wispforest.owo.ui.core.UIComponent;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.container.UIContainers;
import io.wispforest.owo.ui.core.HorizontalAlignment;
import io.wispforest.owo.ui.core.Insets;
import io.wispforest.owo.ui.core.OwoUIAdapter;
import io.wispforest.owo.ui.core.Sizing;
import io.wispforest.owo.ui.core.Surface;
import io.wispforest.owo.ui.core.VerticalAlignment;
import io.wispforest.owo.ui.util.UISounds;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public final class RoyalScreen extends BaseOwoScreen<FlowLayout> {
	public enum Section {
		REALM,
		CITIZENS,
		BUILD,
		TREASURY,
		RESOURCES,
		APPROVAL,
		RAIL,
		DIPLOMACY
	}

	private static final int MIN_TAB_WIDTH = 80;
	private static final int TAB_CHROME = 28;
	private static final int BODY_WIDTH = Sections.WIDTH + 16;
	private static final int MAX_BODY_HEIGHT = 194;
	private static final int MIN_BODY_HEIGHT = 120;
	private static final int BODY_CHROME = 12;
	private static final int FRAME_CHROME = 60;
	private static final int SCREEN_MARGIN = 4;
	private static final int HEADER_SIDE = 100;
	private static final int BOTTOM_BUTTON = 116;

	private static Section last = Section.REALM;

	private final MapTerrainTexture mapTerrain = new MapTerrainTexture();
	private final MapCameraState mapCamera = new MapCameraState();
	private Section current = last;
	private FlowLayout body;
	private LabelComponent headline;
	private LabelComponent coins;
	private int builtHeight;

	public RoyalScreen() {
		super(Component.translatable("civilizations.realm.title"));
	}

	@Override
	protected void init() {
		super.init();
		if (body != null && builtHeight != height) {
			show(current);
		}
	}

	private int bodyHeight() {
		return Math.clamp(height - FRAME_CHROME - 2 * SCREEN_MARGIN, MIN_BODY_HEIGHT, MAX_BODY_HEIGHT);
	}

	@Override
	protected OwoUIAdapter<FlowLayout> createAdapter() {
		return OwoUIAdapter.create(this, UIContainers::verticalFlow);
	}

	@Override
	protected void build(FlowLayout root) {
		Optional<RealmView> view = ClientRealm.get().view();
		if (view.isEmpty()) {
			return;
		}
		Theme theme = Theme.forEra(view.get().header().era());
		root.surface(Surface.VANILLA_TRANSLUCENT);
		root.alignment(HorizontalAlignment.CENTER, VerticalAlignment.CENTER);
		int width = tabWidth() + BODY_WIDTH;
		FlowLayout frame = UIContainers.verticalFlow(Sizing.content(), Sizing.content());
		frame.surface(Sections.boxed(theme, "frame", "frame_edge"));
		frame.padding(Insets.of(6));
		frame.child(header(theme, view.get(), width));
		FlowLayout middle = UIContainers.horizontalFlow(Sizing.content(), Sizing.content());
		middle.margins(Insets.vertical(3));
		middle.child(tabs(theme));
		builtHeight = height;
		body = Sections.panel(theme, Sizing.fixed(BODY_WIDTH), Sizing.fixed(bodyHeight()));
		body.padding(Insets.of(6, 6, 8, 8));
		middle.child(body);
		frame.child(middle);
		frame.child(bottomBar(width));
		root.child(frame);
		refill();
		onResult();
	}

	private FlowLayout header(Theme theme, RealmView view, int width) {
		FlowLayout header = UIContainers.horizontalFlow(Sizing.fixed(width), Sizing.content());
		header.padding(Insets.vertical(1));
		header.verticalAlignment(VerticalAlignment.CENTER);
		header.surface(Sections.boxed(theme, "header", "frame_edge"));
		FlowLayout name = Sections.fixedRow(HEADER_SIDE, 22, 4);
		name.padding(Insets.left(6));
		name.child(Sections.icon(crown(), 16));
		name.child(Sections.cell(theme, "banner_text", Component.literal(view.header().villageName()), 72));
		header.child(name);
		headline = Sections.cell(theme, "banner_title", Component.empty(), width - 2 * HEADER_SIDE);
		headline.maxWidth(width - 2 * HEADER_SIDE);
		headline.horizontalTextAlignment(HorizontalAlignment.CENTER);
		header.child(headline);
		FlowLayout treasury = Sections.fixedRow(HEADER_SIDE, 22, 4);
		treasury.padding(Insets.right(6));
		treasury.horizontalAlignment(HorizontalAlignment.RIGHT);
		coins = Sections.text(theme, "banner_text", coins(view));
		treasury.child(coins);
		treasury.child(Sections.icon(Items.GOLD_INGOT, 12));
		header.child(treasury);
		return header;
	}

	private static Component coins(RealmView view) {
		return Component.literal(String.format(Locale.ROOT, "%,d", view.header().coins()));
	}

	private static Item crown() {
		Item crown = BuiltInRegistries.ITEM
			.getValue(Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "crown"));
		return crown == Items.AIR ? Items.GOLDEN_HELMET : crown;
	}

	private FlowLayout tabs(Theme theme) {
		FlowLayout tabs = Sections.column(2);
		int width = tabWidth();
		for (Section section : Section.values()) {
			tabs.child(tab(theme, section, width));
		}
		return tabs;
	}

	private FlowLayout tab(Theme theme, Section section, int width) {
		boolean chosen = section == current;
		FlowLayout tab = Sections.fixedRow(width, 26, 4);
		tab.padding(Insets.left(4));
		Surface resting = chosen ? Sections.boxed(theme, "panel", "edge") : Sections.boxed(theme, "tab", "header");
		tab.surface(resting);
		tab.child(tabIcon(section));
		tab.child(Sections.text(theme, chosen ? "ink" : "banner_text", label(section)));
		if (!chosen) {
			tab.mouseEnter().subscribe(() -> tab.surface(Sections.boxed(theme, "tab_hover", "header")));
			tab.mouseLeave().subscribe(() -> tab.surface(resting));
			tab.mouseDown().subscribe((event, doubled) -> {
				UISounds.playButtonSound();
				show(section);
				return true;
			});
		}
		return tab;
	}

	private static FlowLayout tabIcon(Section section) {
		FlowLayout holder = Sections.fixedRow(16, 16, 0);
		holder.horizontalAlignment(HorizontalAlignment.CENTER);
		holder.child(switch (section) {
			case REALM -> Sections.icon(crown(), 16);
			case CITIZENS -> Sections.face();
			case BUILD -> Sections.icon(Items.BRICK, 16);
			case TREASURY -> Sections.icon(Items.GOLD_INGOT, 16);
			case RESOURCES -> Sections.icon(Items.CHEST, 16);
			case APPROVAL -> Sections.icon(Items.EMERALD, 16);
			case RAIL -> Sections.icon(Items.RAIL, 16);
			case DIPLOMACY -> Sections.icon(Items.SHIELD, 16);
		});
		return holder;
	}

	private int tabWidth() {
		return Math.max(MIN_TAB_WIDTH,
			Sections.widest(Arrays.stream(Section.values()).map(RoyalScreen::label)) + TAB_CHROME);
	}

	private static Component label(Section section) {
		return Component.translatable("civilizations.section." + section.name().toLowerCase(Locale.ROOT));
	}

	private FlowLayout bottomBar(int width) {
		FlowLayout bar = Sections.fixedRow(width, 20, 4);
		bar.horizontalAlignment(HorizontalAlignment.RIGHT);
		bar.child(Sections.button(Component.translatable("civilizations.realm.order_building"), BOTTOM_BUTTON, 20,
			() -> {
				BuildSection.showCatalogue();
				show(Section.BUILD);
			}));
		bar.child(Sections.button(Component.translatable("civilizations.realm.deposit"), BOTTOM_BUTTON, 20,
			() -> show(Section.TREASURY)));
		bar.child(Sections.button(Component.translatable("civilizations.realm.close"), BOTTOM_BUTTON, 20,
			this::onClose));
		return bar;
	}

	public void show(Section section) {
		current = section;
		last = section;
		if (uiAdapter != null) {
			uiAdapter.rootComponent.clearChildren();
			build(uiAdapter.rootComponent);
		}
	}

	public void onParts(List<ViewPart> parts) {
		if (coins != null && parts.stream().anyMatch(part -> part instanceof ViewPart.Header)) {
			ClientRealm.get().view().ifPresent(view -> coins.text(coins(view)));
		}
		if (body != null && parts.stream().anyMatch(this::affectsCurrent)) {
			refill();
		}
	}

	public void onResult() {
		if (headline == null) {
			return;
		}
		Optional<Theme> theme = ClientRealm.get().view().map(v -> Theme.forEra(v.header().era()));
		ClientRealm.get().lastResult().ifPresentOrElse(result -> {
			headline.text(Component.translatable(result.messageKey(), result.args().toArray()));
			theme.ifPresent(t -> headline.color(t.color(result.ok() ? "banner_title" : "banner_bad")));
		}, () -> headline.text(getTitle()));
	}

	private void refill() {
		Optional<RealmView> view = ClientRealm.get().view();
		if (view.isEmpty() || body == null) {
			return;
		}
		boolean typing = typing();
		body.clearChildren();
		RealmView v = view.get();
		int content = bodyHeight() - BODY_CHROME;
		body.child(switch (current) {
			case REALM -> RealmSection.build(v, content, mapTerrain, mapCamera);
			case CITIZENS -> CitizensSection.build(v, content);
			case BUILD -> BuildSection.build(v, content, this::onClose, this::refill);
			case TREASURY -> TreasurySection.build(v, content);
			case RESOURCES -> ResourcesSection.build(v, content);
			case APPROVAL -> ApprovalSection.build(v, content);
			case RAIL -> RailSection.build(v, content, this::refill);
			case DIPLOMACY -> DiplomacySection.build(v, content);
		});
		if (typing && current == Section.BUILD) {
			BuildSection.searchBox().ifPresent(box ->
				uiAdapter.rootComponent.focusHandler().focus(box, UIComponent.FocusSource.MOUSE_CLICK));
		}
	}

	private boolean typing() {
		return uiAdapter != null && uiAdapter.rootComponent.focusHandler() != null
			&& uiAdapter.rootComponent.focusHandler().focused() instanceof TextBoxComponent;
	}

	private boolean affectsCurrent(ViewPart part) {
		return switch (current) {
			case REALM -> part instanceof ViewPart.Header || part instanceof ViewPart.MarkersPart
				|| part instanceof ViewPart.MapPart || part instanceof ViewPart.TerritoryPart
				|| part instanceof ViewPart.TreasuryPart || part instanceof ViewPart.ApprovalPart
				|| part instanceof ViewPart.BuildPart || part instanceof ViewPart.ResourcesPart;
			case CITIZENS -> part instanceof ViewPart.CitizensPart;
			case BUILD -> part instanceof ViewPart.BuildPart;
			case TREASURY -> part instanceof ViewPart.TreasuryPart;
			case RESOURCES -> part instanceof ViewPart.ResourcesPart || part instanceof ViewPart.Header;
			case APPROVAL -> part instanceof ViewPart.ApprovalPart;
			case RAIL -> part instanceof ViewPart.LinesPart || part instanceof ViewPart.Header
				|| part instanceof ViewPart.TreasuryPart;
			case DIPLOMACY -> part instanceof ViewPart.Header || part instanceof ViewPart.KingdomsPart;
		};
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (CivKeys.ROYAL.matches(event) && !typing()) {
			onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void removed() {
		super.removed();
		mapTerrain.close();
		MapSpriteRegistry.clearCache();
		BuildSection.disarm();
		RailSection.reset();
		ClientRealm.get().closeScreen();
	}
}
