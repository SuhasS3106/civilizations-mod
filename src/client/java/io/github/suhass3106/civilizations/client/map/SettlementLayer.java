package io.github.suhass3106.civilizations.client.map;

import io.github.suhass3106.civilizations.client.map.MapProjection.Box;
import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.ui.view.ViewPart.SettlementShape;
import io.wispforest.owo.ui.core.OwoUIGraphics;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.Font;
import net.minecraft.util.ARGB;

public final class SettlementLayer {
	private static final int CAPITAL_RADIUS = 3;
	private static final int VILLAGE_RADIUS = 2;
	private static final int HOVER_REACH = 5;
	private static final int LABEL_GAP = 2;

	private record Pin(SettlementShape shape, int x, int y) {
		int radius() {
			return shape.capital() ? CAPITAL_RADIUS : VILLAGE_RADIUS;
		}

		double distance(int mouseX, int mouseY) {
			return Math.hypot(x - mouseX, y - mouseY);
		}
	}

	private SettlementLayer() {
	}

	public static void drawPins(OwoUIGraphics graphics, Font font, Theme theme, Box frame,
			List<SettlementShape> settlements, MapProjection projection) {
		List<Pin> pins = pins(frame, settlements, projection);
		List<Box> taken = new ArrayList<>();
		for (Pin pin : pins) {
			int r = pin.radius();
			taken.add(new Box(pin.x() - r - 1, pin.y() - r - 1, pin.x() + r + 2, pin.y() + r + 2));
			graphics.fill(pin.x() - r - 1, pin.y() - r - 1, pin.x() + r + 2, pin.y() + r + 2, theme.colour("header"));
			graphics.fill(pin.x() - r, pin.y() - r, pin.x() + r + 1, pin.y() + r + 1,
				ARGB.opaque(pin.shape().colour()));
			if (pin.shape().capital()) {
				graphics.fill(pin.x() - 1, pin.y() - 1, pin.x() + 2, pin.y() + 2, theme.colour("callout_gold"));
			}
		}
		for (Pin pin : pins) {
			if (pin.shape().capital()) {
				label(graphics, font, frame, taken, pin.shape().kingdom(), pin.x(),
					pin.y() - pin.radius() - LABEL_GAP - font.lineHeight, theme.colour("banner_title"));
			}
		}
		for (Pin pin : pins) {
			label(graphics, font, frame, taken, pin.shape().name(), pin.x(), pin.y() + pin.radius() + LABEL_GAP,
				theme.colour("banner_text"));
		}
	}

	public static void drawNames(OwoUIGraphics graphics, Font font, Theme theme, Box frame,
			List<SettlementShape> settlements, MapProjection projection) {
		List<Box> taken = new ArrayList<>();
		for (Pin pin : pins(frame, settlements, projection)) {
			label(graphics, font, frame, taken, pin.shape().name(), pin.x(), pin.y() - font.lineHeight,
				theme.colour("banner_title"));
			label(graphics, font, frame, taken, pin.shape().kingdom(), pin.x(), pin.y() + 1,
				theme.colour("banner_text"));
		}
	}

	public static Optional<SettlementShape> pinAt(int mouseX, int mouseY, Box frame, List<SettlementShape> settlements,
			MapProjection projection) {
		return pins(frame, settlements, projection).stream()
			.filter(pin -> pin.distance(mouseX, mouseY) <= HOVER_REACH)
			.min(Comparator.comparingDouble(pin -> pin.distance(mouseX, mouseY)))
			.map(Pin::shape);
	}

	private static List<Pin> pins(Box frame, List<SettlementShape> settlements, MapProjection projection) {
		return settlements.stream()
			.map(shape -> new Pin(shape, (int) Math.round(projection.screenX(shape.x() + 0.5, shape.z() + 0.5)),
				(int) Math.round(projection.screenY(shape.x() + 0.5, shape.z() + 0.5))))
			.filter(pin -> frame.touches(pin.x() - CAPITAL_RADIUS, pin.y() - CAPITAL_RADIUS,
				pin.x() + CAPITAL_RADIUS, pin.y() + CAPITAL_RADIUS))
			.sorted(Comparator.comparing((Pin pin) -> !pin.shape().capital()))
			.toList();
	}

	private static void label(OwoUIGraphics graphics, Font font, Box frame, List<Box> taken, String text, int middle,
			int top, int colour) {
		if (text.isEmpty()) {
			return;
		}
		int width = font.width(text);
		int left = Math.clamp(middle - width / 2, frame.left() + 3, Math.max(frame.left() + 3, frame.right() - width - 3));
		Box box = new Box(left, top, left + width, top + font.lineHeight);
		if (taken.stream().anyMatch(other -> other.touches(box.left(), box.top(), box.right(), box.bottom()))) {
			return;
		}
		taken.add(box);
		graphics.text(font, text, left, top, colour, true);
	}
}
