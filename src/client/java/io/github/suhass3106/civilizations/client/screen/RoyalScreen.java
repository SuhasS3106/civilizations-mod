package io.github.suhass3106.civilizations.client.screen;

import io.github.suhass3106.civilizations.client.input.CivKeys;
import io.github.suhass3106.civilizations.client.realm.ClientRealm;
import io.github.suhass3106.civilizations.client.screen.section.ApprovalSection;
import io.github.suhass3106.civilizations.client.screen.section.BuildSection;
import io.github.suhass3106.civilizations.client.screen.section.CitizensSection;
import io.github.suhass3106.civilizations.client.screen.section.RealmSection;
import io.github.suhass3106.civilizations.client.screen.section.TreasurySection;
import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.ui.view.RealmView;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import io.wispforest.owo.ui.base.BaseOwoScreen;
import io.wispforest.owo.ui.component.ButtonComponent;
import io.wispforest.owo.ui.component.LabelComponent;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.container.UIContainers;
import io.wispforest.owo.ui.core.HorizontalAlignment;
import io.wispforest.owo.ui.core.Insets;
import io.wispforest.owo.ui.core.OwoUIAdapter;
import io.wispforest.owo.ui.core.Sizing;
import io.wispforest.owo.ui.core.Surface;
import io.wispforest.owo.ui.core.VerticalAlignment;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

public final class RoyalScreen extends BaseOwoScreen<FlowLayout> {
	public enum Section {
		REALM,
		CITIZENS,
		BUILD,
		TREASURY,
		APPROVAL
	}

	private static Section last = Section.REALM;

	private Section current = last;
	private FlowLayout body;
	private LabelComponent status;

	public RoyalScreen() {
		super(Component.translatable("civilizations.realm.title"));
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
		root.surface(Surface.flat(theme.colour("frame")));
		root.padding(Insets.of(6));
		root.gap(4);
		root.alignment(HorizontalAlignment.CENTER, VerticalAlignment.CENTER);
		root.child(banner(theme));
		FlowLayout middle = UIContainers.horizontalFlow(Sizing.content(), Sizing.content());
		middle.gap(4);
		middle.child(ribbon(theme));
		body = Sections.panel(theme, Sizing.fixed(380), Sizing.fixed(170));
		middle.child(body);
		root.child(middle);
		status = Sections.text(theme, "banner_text", Component.empty());
		root.child(status);
		root.child(bottomBar(theme));
		refill();
		onResult();
	}

	private FlowLayout banner(Theme theme) {
		FlowLayout banner = UIContainers.horizontalFlow(Sizing.fixed(430), Sizing.fixed(22));
		banner.surface(Surface.flat(theme.colour("frame_light")));
		banner.alignment(HorizontalAlignment.CENTER, VerticalAlignment.CENTER);
		banner.child(Sections.text(theme, "banner_text", "civilizations.realm.title"));
		return banner;
	}

	private FlowLayout ribbon(Theme theme) {
		FlowLayout ribbon = Sections.column(2);
		for (Section section : Section.values()) {
			Component label = Component.translatable("civilizations.section." + section.name().toLowerCase(Locale.ROOT));
			ButtonComponent tab = Sections.button(label, () -> show(section));
			tab.horizontalSizing(Sizing.fixed(46));
			tab.active(section != current);
			ribbon.child(tab);
		}
		return ribbon;
	}

	private FlowLayout bottomBar(Theme theme) {
		FlowLayout bar = Sections.row(6);
		ButtonComponent crown = Sections.button(Component.translatable("civilizations.realm.crown"), () -> { });
		crown.active(false);
		bar.child(crown);
		bar.child(Sections.button(Component.translatable("civilizations.realm.order_building"),
			() -> show(Section.BUILD)));
		bar.child(Sections.button(Component.translatable("civilizations.realm.deposit"),
			() -> show(Section.TREASURY)));
		bar.child(Sections.button(Component.translatable("civilizations.realm.close"), this::onClose));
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
		if (body != null && parts.stream().anyMatch(this::affectsCurrent)) {
			refill();
		}
	}

	public void onResult() {
		if (status == null) {
			return;
		}
		Optional<Theme> theme = ClientRealm.get().view().map(v -> Theme.forEra(v.header().era()));
		ClientRealm.get().lastResult().ifPresentOrElse(result -> {
			status.text(Component.translatable(result.messageKey(), result.args().toArray()));
			theme.ifPresent(t -> status.color(t.color(result.ok() ? "banner_text" : "negative")));
		}, () -> status.text(Component.empty()));
	}

	private void refill() {
		Optional<RealmView> view = ClientRealm.get().view();
		if (view.isEmpty() || body == null) {
			return;
		}
		body.clearChildren();
		RealmView v = view.get();
		body.child(switch (current) {
			case REALM -> RealmSection.build(v);
			case CITIZENS -> CitizensSection.build(v);
			case BUILD -> BuildSection.build(v, this::onClose, this::refill);
			case TREASURY -> TreasurySection.build(v);
			case APPROVAL -> ApprovalSection.build(v);
		});
	}

	private boolean affectsCurrent(ViewPart part) {
		return switch (current) {
			case REALM -> part instanceof ViewPart.Header || part instanceof ViewPart.MarkersPart
				|| part instanceof ViewPart.MapPart || part instanceof ViewPart.TreasuryPart
				|| part instanceof ViewPart.ApprovalPart || part instanceof ViewPart.BuildPart;
			case CITIZENS -> part instanceof ViewPart.CitizensPart;
			case BUILD -> part instanceof ViewPart.BuildPart;
			case TREASURY -> part instanceof ViewPart.TreasuryPart;
			case APPROVAL -> part instanceof ViewPart.ApprovalPart;
		};
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (CivKeys.ROYAL.matches(event)) {
			onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void removed() {
		super.removed();
		BuildSection.disarm();
		ClientRealm.get().closeScreen();
	}
}
