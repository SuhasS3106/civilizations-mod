package io.github.suhass3106.civilizations.client.toast;

import io.github.suhass3106.civilizations.client.input.CivKeys;
import io.github.suhass3106.civilizations.client.screen.Sections;
import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.network.RealmPayloads.BuildingToast;
import io.github.suhass3106.civilizations.network.RealmPayloads.HintToast;
import io.wispforest.owo.ui.base.BaseOwoToast;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.container.UIContainers;
import io.wispforest.owo.ui.core.Insets;
import io.wispforest.owo.ui.core.Sizing;
import io.wispforest.owo.ui.core.Surface;
import java.time.Duration;
import net.minecraft.network.chat.Component;

public final class CivToast extends BaseOwoToast<FlowLayout> {
	private static final String ERA = "medieval";
	private static final int WIDTH = 200;
	private static final Duration SHOWN = Duration.ofSeconds(5);

	private CivToast(Component text) {
		super(() -> content(text), SHOWN);
	}

	public static CivToast building(BuildingToast toast) {
		return new CivToast(Component.translatable("civilizations.toast." + toast.kind(),
			Sections.buildingName(toast.definitionId()), toast.level()));
	}

	public static CivToast hint(HintToast toast) {
		return new CivToast(Component.translatable("civilizations.hint." + toast.hintId(),
			CivKeys.ROYAL.getTranslatedKeyMessage()));
	}

	private static FlowLayout content(Component text) {
		Theme theme = Theme.forEra(ERA);
		FlowLayout box = UIContainers.verticalFlow(Sizing.fixed(WIDTH), Sizing.content());
		box.surface(Surface.flat(theme.colour("panel")).and(Surface.outline(theme.colour("accent"))));
		box.padding(Insets.of(6));
		box.child(Sections.text(theme, "ink", text));
		return box;
	}
}
