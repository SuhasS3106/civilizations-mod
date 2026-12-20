package io.github.suhass3106.civilizations.client.screen;

import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.network.RealmPayloads.CoronationConfirm;
import io.github.suhass3106.civilizations.network.RealmPayloads.CoronationOffer;
import io.github.suhass3106.civilizations.network.RealmPayloads.CoronationResult;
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
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.chat.Component;

public final class CoronationScreen extends BaseOwoScreen<FlowLayout> {
	private static final String ERA = "medieval";

	private final CoronationOffer offer;
	private LabelComponent status;

	public CoronationScreen(CoronationOffer offer) {
		super(Component.translatable("civilizations.coronation.title"));
		this.offer = offer;
	}

	@Override
	protected OwoUIAdapter<FlowLayout> createAdapter() {
		return OwoUIAdapter.create(this, UIContainers::verticalFlow);
	}

	@Override
	protected void build(FlowLayout root) {
		Theme theme = Theme.forEra(ERA);
		root.alignment(HorizontalAlignment.CENTER, VerticalAlignment.CENTER);
		FlowLayout card = Sections.panel(theme, Sizing.fixed(260), Sizing.content());
		card.surface(Surface.flat(theme.colour("panel")).and(Surface.outline(theme.colour("frame"))));
		card.padding(Insets.of(8));
		card.child(Sections.text(theme, "head", "civilizations.coronation.title"));
		card.child(Sections.text(theme, "ink", Component.literal(offer.name())));
		card.child(Sections.text(theme, "ink", "civilizations.coronation.settlements", offer.settlements()));
		card.child(Sections.text(theme, "ink", "civilizations.coronation.villagers", offer.villagers()));
		card.child(Sections.text(theme, "ink", "civilizations.coronation.grant", offer.grant()));
		status = Sections.text(theme, "negative", Component.empty());
		card.child(status);
		FlowLayout buttons = Sections.row(6);
		buttons.child(Sections.button(Component.translatable("civilizations.coronation.confirm"),
			() -> ClientPlayNetworking.send(new CoronationConfirm(offer.villageId()))));
		buttons.child(Sections.button(Component.translatable("civilizations.coronation.cancel"), this::onClose));
		card.child(buttons);
		root.child(card);
	}

	public void onResult(CoronationResult result) {
		if (result.ok()) {
			onClose();
		} else if (status != null) {
			status.text(Component.translatable(result.message()));
		}
	}
}
