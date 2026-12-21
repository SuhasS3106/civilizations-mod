package io.github.suhass3106.civilizations.client.screen;

import io.wispforest.owo.ui.base.BaseUIComponent;
import io.wispforest.owo.ui.core.OwoUIGraphics;
import io.wispforest.owo.ui.core.Sizing;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class BigText extends BaseUIComponent {
	private static final int GLYPH_HEIGHT = 8;
	private static final int HEADROOM = 1;

	private final Component text;
	private final int scale;
	private final int colour;

	BigText(Component text, int scale, int colour) {
		this.text = text;
		this.scale = scale;
		this.colour = colour;
	}

	@Override
	protected int determineHorizontalContentSize(Sizing sizing) {
		return Minecraft.getInstance().font.width(text) * scale;
	}

	@Override
	protected int determineVerticalContentSize(Sizing sizing) {
		return (GLYPH_HEIGHT + 2 * HEADROOM) * scale;
	}

	@Override
	public void draw(OwoUIGraphics graphics, int mouseX, int mouseY, float partialTicks, float delta) {
		graphics.drawText(text, x, y + HEADROOM * scale, scale, colour);
	}
}
