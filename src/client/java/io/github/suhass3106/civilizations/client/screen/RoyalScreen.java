package io.github.suhass3106.civilizations.client.screen;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.client.input.CivKeys;
import io.github.suhass3106.civilizations.client.map.FogTexture;
import io.github.suhass3106.civilizations.client.map.ForecastTextures;
import io.github.suhass3106.civilizations.client.map.MapCameraState;
import io.github.suhass3106.civilizations.client.map.MapSpriteRegistry;
import io.github.suhass3106.civilizations.client.map.MapTerrainTexture;
import io.github.suhass3106.civilizations.client.realm.ClientMembers;
import io.github.suhass3106.civilizations.client.realm.ClientRealm;
import io.github.suhass3106.civilizations.client.screen.section.AirSection;
import io.github.suhass3106.civilizations.client.screen.section.ApprovalSection;
import io.github.suhass3106.civilizations.client.screen.section.BuildSection;
import io.github.suhass3106.civilizations.client.screen.section.CitizensSection;
import io.github.suhass3106.civilizations.client.screen.section.DiplomacySection;
import io.github.suhass3106.civilizations.client.screen.section.MembersSection;
import io.github.suhass3106.civilizations.client.screen.section.PlansSection;
import io.github.suhass3106.civilizations.client.screen.section.RealmSection;
import io.github.suhass3106.civilizations.client.screen.section.RailSection;
import io.github.suhass3106.civilizations.client.screen.section.ResearchSection;
import io.github.suhass3106.civilizations.client.screen.section.ResourcesSection;
import io.github.suhass3106.civilizations.client.screen.section.TreasurySection;
import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.ui.view.RealmView;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import io.wispforest.owo.ui.base.BaseOwoScreen;
import io.wispforest.owo.ui.component.LabelComponent;
import io.wispforest.owo.ui.component.TextBoxComponent;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.container.ScrollContainer;
import io.wispforest.owo.ui.container.UIContainers;
import io.wispforest.owo.ui.core.HorizontalAlignment;
import io.wispforest.owo.ui.core.Insets;
import io.wispforest.owo.ui.core.OwoUIAdapter;
import io.wispforest.owo.ui.core.Sizing;
import io.wispforest.owo.ui.core.Surface;
import io.wispforest.owo.ui.core.UIComponent;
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
		DIPLOMACY,
		MEMBERS,
		RESEARCH,
		PLANS,
		AIR
	}

	private static final int MIN_TAB_WIDTH = 80;
	private static final int MIN_CLAMPED_TAB_WIDTH = 64;
	private static final int TAB_CHROME = 28;
	private static final int BODY_WIDTH = Sections.WIDTH + 16;
	private static final int MIN_BODY_WIDTH = 160;
	private static final int MAX_BODY_HEIGHT = 194;
	private static final int MIN_BODY_HEIGHT = 120;
	private static final int BODY_CHROME = 12;
	private static final int FRAME_CHROME = 63 + ResourceStrip.HEIGHT;
	private static final int FRAME_PAD_X = 12;
	private static final int SCREEN_MARGIN = 4;
	private static final int HEADER_SIDE = 100;
	private static final int BOTTOM_BUTTON = 116;

	private static Section last = Section.REALM;

	private final MapTerrainTexture mapTerrain = new MapTerrainTexture();
	private final ForecastTextures mapForecast = new ForecastTextures();
	private final FogTexture mapFog = new FogTexture();
	private final MapCameraState mapCamera = new MapCameraState();
	private final MapCameraState airCamera = new MapCameraState();
	private AirSection air;
	private boolean airShown;
	private Section current = last;
	private final ScrollPositions<Section> positions = new ScrollPositions<>();
	private FlowLayout body;
	private FlowLayout tabList;
	private MapComponent realmMap;
	private LabelComponent headline;
	private FlowLayout resources;
	private int resourcesWidth;
	private int builtWidth;
	private int builtHeight;
	private int currentBodyWidth = BODY_WIDTH;

	public RoyalScreen() {
		super(Component.translatable("civilizations.realm.title"));
		airCamera.setScale(MapCameraState.MapScale.CHUNKS_64);
	}

	@Override
	protected void init() {
		super.init();
		if (body != null && (builtHeight != height || builtWidth != width)) {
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
		airShown = AirSection.isShown(view.get());
		if (current == Section.AIR && !airShown) {
			current = Section.REALM;
			last = current;
		}
		Theme theme = Theme.forEra(view.get().header().era());
		root.surface(Surface.VANILLA_TRANSLUCENT);
		root.alignment(HorizontalAlignment.CENTER, VerticalAlignment.CENTER);
		int availableWidth = Math.max(MIN_CLAMPED_TAB_WIDTH + MIN_BODY_WIDTH, width - 2 * SCREEN_MARGIN - FRAME_PAD_X);
		int wantedTabWidth = tabWidth();
		int activeTabWidth;
		if (wantedTabWidth + BODY_WIDTH <= availableWidth) {
			activeTabWidth = wantedTabWidth;
			currentBodyWidth = BODY_WIDTH;
		} else {
			activeTabWidth = Math.min(wantedTabWidth, Math.max(MIN_CLAMPED_TAB_WIDTH, availableWidth / 4));
			currentBodyWidth = Math.max(MIN_BODY_WIDTH, availableWidth - activeTabWidth);
		}
		int frameWidth = activeTabWidth + currentBodyWidth;
		int activeBodyHeight = bodyHeight();
		FlowLayout frame = UIContainers.verticalFlow(Sizing.content(), Sizing.content());
		frame.surface(Sections.boxed(theme, "frame", "frame_edge"));
		frame.padding(Insets.of(6));
		frame.child(header(theme, view.get(), frameWidth));
		resourcesWidth = frameWidth;
		resources = ResourceStrip.empty(theme, frameWidth);
		resources.margins(Insets.top(1));
		ResourceStrip.fill(resources, theme, view.get(), frameWidth);
		frame.child(resources);
		FlowLayout middle = UIContainers.horizontalFlow(Sizing.content(), Sizing.fixed(activeBodyHeight));
		middle.margins(Insets.vertical(3));
		tabList = UIContainers.verticalFlow(Sizing.content(), Sizing.content());
		tabList.child(tabs(theme, activeTabWidth, activeBodyHeight));
		middle.child(tabList);
		builtWidth = width;
		builtHeight = height;
		body = Sections.panel(theme, Sizing.fixed(currentBodyWidth), Sizing.fixed(activeBodyHeight));
		body.padding(Insets.of(6, 6, 8, 8));
		middle.child(body);
		frame.child(middle);
		frame.child(bottomBar(frameWidth));
		root.child(frame);
		refill();
		onResult();
	}

	private FlowLayout header(Theme theme, RealmView view, int width) {
		int sideWidth = Math.min(HEADER_SIDE, Math.max(54, width / 4));
		int headlineWidth = Math.max(40, width - 2 * sideWidth);
		FlowLayout header = UIContainers.horizontalFlow(Sizing.fixed(width), Sizing.content());
		header.padding(Insets.vertical(1));
		header.verticalAlignment(VerticalAlignment.CENTER);
		header.surface(Sections.boxed(theme, "header", "frame_edge"));
		FlowLayout name = Sections.fixedRow(sideWidth, 22, 4);
		name.padding(Insets.left(6));
		name.child(Sections.icon(crown(), 16));
		name.child(Sections.cell(theme, "banner_text", Component.literal(view.header().villageName()),
			Math.max(24, sideWidth - 28)));
		header.child(name);
		headline = Sections.cell(theme, "banner_title", Component.empty(), headlineWidth);
		headline.maxWidth(headlineWidth);
		headline.horizontalTextAlignment(HorizontalAlignment.CENTER);
		header.child(headline);
		header.child(Sections.fixedRow(sideWidth, 22, 0));
		return header;
	}

	static Item crown() {
		Item crown = BuiltInRegistries.ITEM
			.getValue(Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "crown"));
		return crown == Items.AIR ? Items.GOLDEN_HELMET : crown;
	}

	private ScrollContainer<FlowLayout> tabs(Theme theme, int width, int height) {
		FlowLayout tabs = Sections.column(2);
		for (Section section : Section.values()) {
			if (section != Section.AIR || airShown) {
				tabs.child(tab(theme, section, width - Sections.GUTTER));
			}
		}
		return Sections.scroll(theme, width, height, tabs);
	}

	private FlowLayout tab(Theme theme, Section section, int width) {
		boolean chosen = section == current;
		FlowLayout tab = Sections.fixedRow(width, 26, 4);
		tab.padding(Insets.left(4));
		Surface resting = chosen ? Sections.boxed(theme, "panel", "edge") : Sections.boxed(theme, "tab", "header");
		tab.surface(resting);
		tab.child(tabIcon(section));
		tab.child(Sections.cell(theme, chosen ? "ink" : "banner_text", label(section), Math.max(24, width - TAB_CHROME)));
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
			case MEMBERS -> Sections.icon(Items.PLAYER_HEAD, 16);
			case RESEARCH -> Sections.icon(Items.BOOK, 16);
			case PLANS -> Sections.icon(Items.IRON_SWORD, 16);
			case AIR -> Sections.icon(Items.ELYTRA, 16);
		});
		return holder;
	}

	private int tabWidth() {
		return Math.max(MIN_TAB_WIDTH,
			Sections.widest(Arrays.stream(Section.values()).map(RoyalScreen::label)) + TAB_CHROME) + Sections.GUTTER;
	}

	private static Component label(Section section) {
		return Component.translatable("civilizations.section." + section.name().toLowerCase(Locale.ROOT));
	}

	private FlowLayout bottomBar(int width) {
		int buttonWidth = Math.min(BOTTOM_BUTTON, Math.max(48, (width - 8) / 3));
		FlowLayout bar = Sections.fixedRow(width, 20, 4);
		bar.horizontalAlignment(HorizontalAlignment.RIGHT);
		for (RoyalAction action : RoyalAction.forSection(current)) {
			bar.child(Sections.button(Component.translatable(action.key()), buttonWidth, 20, () -> run(action)));
		}
		return bar;
	}

	private void run(RoyalAction action) {
		switch (action) {
			case ORDER_BUILDING -> {
				BuildSection.showCatalogue();
				show(Section.BUILD);
			}
			case DEPOSIT -> show(Section.TREASURY);
			case CLOSE -> onClose();
		}
	}

	public void show(Section section) {
		if (uiAdapter == null) {
			current = section;
			last = section;
			return;
		}
		if (body != null) {
			positions.keep(current, KeptScroll.offsets(body));
		}
		List<Double> tabPositions = tabList == null ? List.of() : KeptScroll.offsets(tabList);
		current = section;
		last = section;
		uiAdapter.rootComponent.clearChildren();
		build(uiAdapter.rootComponent);
		if (body != null) {
			KeptScroll.restore(body, positions.of(section));
			KeptScroll.restore(tabList, tabPositions);
		}
	}

	public void onParts(List<ViewPart> parts) {
		if (resources != null && parts.stream().anyMatch(ResourceStrip::changes)) {
			ClientRealm.get().view().ifPresent(view ->
				ResourceStrip.fill(resources, Theme.forEra(view.header().era()), view, resourcesWidth));
		}
		if (body == null) {
			return;
		}
		if (ClientRealm.get().view().filter(view -> AirSection.isShown(view) != airShown).isPresent() && !typing()) {
			show(current);
			return;
		}
		if (current == Section.AIR) {
			ClientRealm.get().view().ifPresent(view -> refreshAir(view, parts));
		} else if (parts.stream().anyMatch(this::affectsCurrent)) {
			refillInPlace();
		} else if (current == Section.REALM && parts.stream().anyMatch(RealmSection::changesMap)) {
			ClientRealm.get().view().ifPresent(view -> realmMap.show(view));
		}
	}

	private void refreshAir(RealmView view, List<ViewPart> parts) {
		if (parts.stream().anyMatch(ViewPart.AirPart.class::isInstance)) {
			air.refresh(view);
		}
		if (parts.stream().anyMatch(RealmSection::changesMap)) {
			air.map().show(view);
		}
	}

	private FlowLayout air(RealmView view, int height) {
		air = new AirSection(view, height, mapTerrain, mapForecast, mapFog, airCamera);
		return air.root();
	}

	public void onMembers() {
		if (current == Section.MEMBERS && !typing()) {
			refillInPlace();
		}
	}

	private FlowLayout realm(RealmView view, int width, int height) {
		RealmSection.Built built = RealmSection.build(view, width, height, mapTerrain, mapForecast, mapFog,
			mapCamera);
		realmMap = built.map();
		return built.root();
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

	private void refillInPlace() {
		if (body == null) {
			return;
		}
		List<Double> offsets = KeptScroll.offsets(body);
		refill();
		KeptScroll.restore(body, offsets);
	}

	private void refill() {
		Optional<RealmView> view = ClientRealm.get().view();
		if (view.isEmpty() || body == null) {
			return;
		}
		boolean typing = typing();
		body.clearChildren();
		RealmView v = view.get();
		int contentWidth = currentBodyWidth - 16;
		int content = bodyHeight() - BODY_CHROME;
		FlowLayout section = switch (current) {
			case REALM -> realm(v, Math.min(Sections.WIDTH, contentWidth), content);
			case CITIZENS -> CitizensSection.build(v, content);
			case BUILD -> BuildSection.build(v, content, this::onClose, this::refill, this::refillInPlace);
			case TREASURY -> TreasurySection.build(v, content);
			case RESOURCES -> ResourcesSection.build(v, content);
			case APPROVAL -> ApprovalSection.build(v, content);
			case RAIL -> RailSection.build(v, content, this::refill, this::refillInPlace);
			case DIPLOMACY -> DiplomacySection.build(v, content);
			case MEMBERS -> ClientMembers.sheet()
				.map(sheet -> MembersSection.build(sheet, content, this::refillInPlace))
				.orElseGet(() -> Sections.column(0));
			case RESEARCH -> ResearchSection.build(v, content);
			case PLANS -> PlansSection.build(v, content);
			case AIR -> air(v, content);
		};
		body.child(contentWidth < Sections.WIDTH && current != Section.REALM
			? UIContainers.horizontalScroll(Sizing.fixed(contentWidth), Sizing.fixed(content), section)
			: section);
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
			case REALM -> RealmSection.changesCards(part);
			case CITIZENS -> part instanceof ViewPart.CitizensPart;
			case BUILD -> part instanceof ViewPart.BuildPart;
			case TREASURY -> part instanceof ViewPart.TreasuryPart;
			case RESOURCES -> ResourcesSection.changes(part);
			case APPROVAL -> part instanceof ViewPart.ApprovalPart;
			case RAIL -> part instanceof ViewPart.LinesPart || part instanceof ViewPart.Header
				|| part instanceof ViewPart.TreasuryPart;
			case DIPLOMACY -> part instanceof ViewPart.Header || part instanceof ViewPart.KingdomsPart;
			case MEMBERS -> false;
			case RESEARCH -> part instanceof ViewPart.ResearchPart;
			case PLANS -> part instanceof ViewPart.PlansPart;
			case AIR -> part instanceof ViewPart.AirPart;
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
		mapForecast.close();
		mapFog.close();
		MapSpriteRegistry.clearCache();
		BuildSection.disarm();
		RailSection.reset();
		MembersSection.disarm();
		AirSection.reset();
		ClientRealm.get().closeScreen();
	}
}
