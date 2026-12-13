package io.github.suhass3106.civilizations.client.screen;

import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.ui.view.Meters;
import io.wispforest.owo.ui.component.ButtonComponent;
import io.wispforest.owo.ui.component.LabelComponent;
import io.wispforest.owo.ui.component.UIComponents;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.container.UIContainers;
import io.wispforest.owo.ui.core.Insets;
import io.wispforest.owo.ui.core.Sizing;
import io.wispforest.owo.ui.core.Surface;
import net.minecraft.network.chat.Component;

public final class Sections {
	private Sections() {
	}

	public static LabelComponent text(Theme theme, String token, Component text) {
		LabelComponent label = UIComponents.label(text);
		label.color(theme.color(token));
		label.shadow(false);
		return label;
	}

	public static LabelComponent text(Theme theme, String token, String key, Object... args) {
		return text(theme, token, Component.translatable(key, args));
	}

	public static FlowLayout column(int gap) {
		FlowLayout flow = UIContainers.verticalFlow(Sizing.content(), Sizing.content());
		flow.gap(gap);
		return flow;
	}

	public static FlowLayout row(int gap) {
		FlowLayout flow = UIContainers.horizontalFlow(Sizing.content(), Sizing.content());
		flow.gap(gap);
		return flow;
	}

	public static FlowLayout panel(Theme theme, Sizing width, Sizing height) {
		FlowLayout flow = UIContainers.verticalFlow(width, height);
		flow.surface(Surface.flat(theme.colour("panel")).and(Surface.outline(theme.colour("frame_light"))));
		flow.padding(Insets.of(4));
		flow.gap(2);
		return flow;
	}

	public static FlowLayout bar(Theme theme, int width, int height, int percent, String fillToken) {
		FlowLayout track = UIContainers.horizontalFlow(Sizing.fixed(width), Sizing.fixed(height));
		track.surface(Surface.flat(theme.colour("ink_muted")));
		FlowLayout fill = UIContainers.horizontalFlow(Sizing.fixed(width * percent / 100), Sizing.fixed(height));
		fill.surface(Surface.flat(theme.colour(fillToken)));
		track.child(fill);
		return track;
	}

	public static String tierToken(Meters.Tier tier) {
		return switch (tier) {
			case POSITIVE -> "positive";
			case ACCENT -> "accent";
			case NEGATIVE -> "negative";
		};
	}

	public static ButtonComponent button(Component text, Runnable action) {
		return UIComponents.button(text, b -> action.run());
	}

	public static String shortId(String definitionId) {
		int colon = definitionId.indexOf(':');
		return colon < 0 ? definitionId : definitionId.substring(colon + 1);
	}

	public static Component buildingName(String definitionId) {
		return Component.translatable("civilizations.building." + shortId(definitionId));
	}
}
