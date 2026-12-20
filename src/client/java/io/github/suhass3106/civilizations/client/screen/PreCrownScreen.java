package io.github.suhass3106.civilizations.client.screen;

import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.network.RealmPayloads.PayFine;
import io.github.suhass3106.civilizations.network.RealmPayloads.ReputationView;
import io.wispforest.owo.ui.base.BaseOwoScreen;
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

public final class PreCrownScreen extends BaseOwoScreen<FlowLayout> {
	private static final String ERA = "medieval";

	private final ReputationView view;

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
		Theme theme = Theme.forEra(ERA);
		root.alignment(HorizontalAlignment.CENTER, VerticalAlignment.CENTER);
		FlowLayout card = Sections.panel(theme, Sizing.fixed(260), Sizing.content());
		card.surface(Surface.flat(theme.colour("panel")).and(Surface.outline(theme.colour("frame"))));
		card.padding(Insets.of(8));
		card.child(Sections.text(theme, "head", "civilizations.precrown.title"));
		card.child(view.kingdom()
			.map(name -> Sections.text(theme, "ink", "civilizations.precrown.kingdom", name))
			.orElse(Sections.text(theme, "ink_muted", "civilizations.precrown.no_kingdom")));
		card.child(view.village()
			.map(name -> Sections.text(theme, "ink_muted", Component.literal(name)))
			.orElse(Sections.text(theme, "ink_muted", "civilizations.precrown.no_village")));
		card.child(Sections.text(theme, "ink", "civilizations.precrown.reputation", view.reputation(),
			view.threshold()));
		String standingKey = "civilizations.standing.label." + view.standing().name().toLowerCase(Locale.ROOT);
		card.child(Sections.text(theme, "ink", "civilizations.precrown.standing", Component.translatable(standingKey)));
		if (view.hero()) {
			card.child(Sections.text(theme, "positive", "civilizations.precrown.hero"));
		}
		card.child(Sections.text(theme, "ink_muted", "civilizations.precrown.gain"));
		view.amounts().forEach((event, amount) -> card.child(Sections.text(theme, "ink",
			"civilizations.precrown.event", Component.translatable("civilizations.reputation." + event), amount)));
		if (view.eligible()) {
			card.child(Sections.text(theme, "positive", "civilizations.precrown.bell"));
		}
		if (view.reputation() < 0 && view.fine() > 0 && view.kingdomId().isPresent()) {
			int id = view.kingdomId().get();
			card.child(Sections.button(Component.translatable("civilizations.diplomacy.pay_fine", view.fine()),
				() -> ClientPlayNetworking.send(new PayFine(id))));
		}
		card.child(Sections.button(Component.translatable("civilizations.realm.close"), this::onClose));
		root.child(card);
	}
}
