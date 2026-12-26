package io.github.suhass3106.civilizations.client.screen;

import io.github.suhass3106.civilizations.client.input.CivKeys;
import io.github.suhass3106.civilizations.client.realm.ClientMembers;
import io.github.suhass3106.civilizations.client.screen.section.MembersSection;
import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.network.RealmPayloads.ActionResult;
import io.github.suhass3106.civilizations.ui.view.MemberSheet;
import io.wispforest.owo.ui.base.BaseOwoScreen;
import io.wispforest.owo.ui.component.LabelComponent;
import io.wispforest.owo.ui.component.TextBoxComponent;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.container.UIContainers;
import io.wispforest.owo.ui.core.HorizontalAlignment;
import io.wispforest.owo.ui.core.Insets;
import io.wispforest.owo.ui.core.OwoUIAdapter;
import io.wispforest.owo.ui.core.Sizing;
import io.wispforest.owo.ui.core.Surface;
import io.wispforest.owo.ui.core.VerticalAlignment;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

public final class MembersScreen extends BaseOwoScreen<FlowLayout> {
	private static final int PADDING = 8;
	private static final int WIDTH = Sections.WIDTH + 2 * PADDING;
	private static final int BODY_HEIGHT = 194;
	private static final int MIN_BODY_HEIGHT = 120;
	private static final int CHROME = 68;
	private static final int HEADER_HEIGHT = 22;
	private static final int CLOSE_WIDTH = 116;

	private FlowLayout body;
	private LabelComponent headline;

	public MembersScreen() {
		super(Component.translatable("civilizations.member.title"));
	}

	@Override
	protected OwoUIAdapter<FlowLayout> createAdapter() {
		return OwoUIAdapter.create(this, UIContainers::verticalFlow);
	}

	@Override
	protected void build(FlowLayout root) {
		Optional<MemberSheet> sheet = ClientMembers.sheet();
		if (sheet.isEmpty()) {
			return;
		}
		Theme theme = Theme.forEra(sheet.get().era());
		root.surface(Surface.VANILLA_TRANSLUCENT);
		root.alignment(HorizontalAlignment.CENTER, VerticalAlignment.CENTER);
		FlowLayout frame = Sections.column(3);
		frame.surface(Sections.boxed(theme, "frame", "frame_edge"));
		frame.padding(Insets.of(6));
		FlowLayout header = Sections.fixedRow(WIDTH, HEADER_HEIGHT, 0);
		header.surface(Sections.boxed(theme, "header", "frame_edge"));
		headline = Sections.cell(theme, "banner_title", Component.literal(sheet.get().kingdomName()), WIDTH);
		headline.horizontalTextAlignment(HorizontalAlignment.CENTER);
		header.child(headline);
		frame.child(header);
		body = Sections.panel(theme, Sizing.fixed(WIDTH), Sizing.fixed(bodyHeight()));
		body.padding(Insets.of(6, 6, PADDING, PADDING));
		frame.child(body);
		FlowLayout bar = Sections.fixedRow(WIDTH, 20, 0);
		bar.horizontalAlignment(HorizontalAlignment.RIGHT);
		bar.child(Sections.button(Component.translatable("civilizations.realm.close"), CLOSE_WIDTH, 20,
			this::onClose));
		frame.child(bar);
		root.child(frame);
		refill();
	}

	private int bodyHeight() {
		return Math.clamp(height - CHROME, MIN_BODY_HEIGHT, BODY_HEIGHT);
	}

	private void refill() {
		if (body == null) {
			return;
		}
		List<Double> offsets = KeptScroll.offsets(body);
		body.clearChildren();
		ClientMembers.sheet().ifPresent(sheet ->
			body.child(MembersSection.build(sheet, bodyHeight() - 12, this::refill)));
		KeptScroll.restore(body, offsets);
	}

	public void onMembers() {
		if (ClientMembers.sheet().isEmpty()) {
			onClose();
		} else if (!typing()) {
			refill();
		}
	}

	public void onResult(ActionResult result) {
		if (headline != null) {
			headline.text(Component.translatable(result.messageKey(), result.args().toArray()));
			headline.color(Theme.current().color(result.ok() ? "banner_title" : "banner_bad"));
		}
	}

	private boolean typing() {
		return uiAdapter != null && uiAdapter.rootComponent.focusHandler() != null
			&& uiAdapter.rootComponent.focusHandler().focused() instanceof TextBoxComponent;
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
		MembersSection.disarm();
	}
}
