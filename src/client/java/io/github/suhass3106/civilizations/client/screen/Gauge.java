package io.github.suhass3106.civilizations.client.screen;

import io.github.suhass3106.civilizations.client.theme.Shade;
import io.github.suhass3106.civilizations.client.theme.Theme;
import io.wispforest.owo.ui.base.BaseUIComponent;
import io.wispforest.owo.ui.core.OwoUIGraphics;
import io.wispforest.owo.ui.core.Sizing;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class Gauge extends BaseUIComponent {
	private static final int POINTER = 4;
	private static final int LABEL_GAP = 3;
	private static final int LINE = 9;
	private static final int GLOSS_MIN_HEIGHT = 7;

	private record Zone(int from, int to, int colour) {
	}

	private record Mark(int at, Component label) {
	}

	private final Theme theme;
	private final int barWidth;
	private final int barHeight;
	private final int percent;
	private final int fill;
	private final List<Zone> zones = new ArrayList<>();
	private final List<Mark> marks = new ArrayList<>();
	private int segments;

	Gauge(Theme theme, int width, int height, int percent, String fillToken) {
		this.theme = theme;
		this.barWidth = width;
		this.barHeight = Math.max(3, height);
		this.percent = Math.clamp(percent, 0, 100);
		this.fill = theme.colour(fillToken);
	}

	public Gauge segments(int count) {
		segments = count;
		return this;
	}

	public Gauge zone(int from, int to, String token, float strength) {
		zones.add(new Zone(from, to, Shade.mix(theme.colour("track"), theme.colour(token), strength)));
		return this;
	}

	public Gauge mark(int at, Component label) {
		marks.add(new Mark(Math.clamp(at, 0, 100), label));
		return this;
	}

	@Override
	protected int determineHorizontalContentSize(Sizing sizing) {
		return barWidth;
	}

	@Override
	protected int determineVerticalContentSize(Sizing sizing) {
		return barTop() + barHeight + (marks.isEmpty() ? 0 : LABEL_GAP + LINE);
	}

	private int barTop() {
		return marks.isEmpty() ? 0 : POINTER;
	}

	@Override
	public void draw(OwoUIGraphics graphics, int mouseX, int mouseY, float partialTicks, float delta) {
		int top = y + barTop();
		int innerX = x + 1;
		int innerY = top + 1;
		int innerWidth = barWidth - 2;
		int innerHeight = barHeight - 2;
		drawFrame(graphics, top);
		int track = theme.colour("track");
		graphics.fill(innerX, innerY, innerX + innerWidth, innerY + innerHeight, track);
		for (Zone zone : zones) {
			graphics.fill(innerX + along(zone.from(), innerWidth), innerY,
				innerX + along(zone.to(), innerWidth), innerY + innerHeight, zone.colour());
		}
		graphics.fill(innerX, innerY, innerX + innerWidth, innerY + 1, Shade.darken(track, 0.2f));
		int filled = along(percent, innerWidth);
		drawFill(graphics, innerX, innerY, filled, innerWidth, innerHeight);
		drawSegments(graphics, innerX, innerY, filled, innerWidth, innerHeight, track);
		for (Mark mark : marks) {
			drawMark(graphics, mark, innerX + along(mark.at(), innerWidth), top);
		}
	}

	private void drawFrame(OwoUIGraphics graphics, int top) {
		int frame = theme.colour("frame");
		int right = x + barWidth;
		int bottom = top + barHeight;
		graphics.fill(x + 1, top, right - 1, top + 1, frame);
		graphics.fill(x + 1, bottom - 1, right - 1, bottom, frame);
		graphics.fill(x, top + 1, x + 1, bottom - 1, frame);
		graphics.fill(right - 1, top + 1, right, bottom - 1, frame);
	}

	private void drawFill(OwoUIGraphics graphics, int left, int top, int filled, int width, int height) {
		if (filled <= 0) {
			return;
		}
		graphics.fill(left, top, left + filled, top + height, fill);
		graphics.fill(left, top, left + filled, top + 1, Shade.lighten(fill, 0.35f));
		if (height >= GLOSS_MIN_HEIGHT) {
			graphics.fill(left, top + 1, left + filled, top + 2, Shade.lighten(fill, 0.15f));
		}
		graphics.fill(left, top + height - 1, left + filled, top + height, Shade.darken(fill, 0.25f));
		if (filled < width) {
			graphics.fill(left + filled - 1, top, left + filled, top + height, Shade.lighten(fill, 0.5f));
		}
	}

	private void drawSegments(OwoUIGraphics graphics, int left, int top, int filled, int width, int height,
			int track) {
		for (int i = 1; i < segments; i++) {
			int notch = left + width * i / segments;
			int under = notch < left + filled ? fill : track;
			graphics.fill(notch, top + 1, notch + 1, top + height - 1, Shade.darken(under, 0.22f));
		}
	}

	private void drawMark(OwoUIGraphics graphics, Mark mark, int at, int top) {
		int ink = theme.colour("ink");
		graphics.fill(at - 2, top - 4, at + 3, top - 3, ink);
		graphics.fill(at - 1, top - 3, at + 2, top - 2, ink);
		graphics.fill(at, top - 2, at + 1, top - 1, ink);
		graphics.fill(at, top, at + 1, top + barHeight, ink);
		int width = Minecraft.getInstance().font.width(mark.label());
		int labelX = Math.clamp(at - width / 2, x, x + barWidth - width);
		graphics.drawText(mark.label(), labelX, top + barHeight + LABEL_GAP, 1, theme.colour("ink_muted"));
	}

	private static int along(int percentage, int width) {
		return width * Math.clamp(percentage, 0, 100) / 100;
	}
}
