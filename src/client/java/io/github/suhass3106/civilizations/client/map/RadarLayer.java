package io.github.suhass3106.civilizations.client.map;

import io.github.suhass3106.civilizations.client.map.MapProjection.Box;
import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.ui.view.ViewPart.ContactRow;
import io.github.suhass3106.civilizations.ui.view.ViewPart.RadarArea;
import io.github.suhass3106.civilizations.ui.view.ViewPart.RadarPart;
import io.github.suhass3106.civilizations.sim.military.type.UnitType.Domain;
import io.wispforest.owo.ui.core.OwoUIGraphics;

public final class RadarLayer {
	private static final int DOTS_IN_A_RING = 120;
	private static final int CONTACT_RADIUS = 2;

	private RadarLayer() {
	}

	public static void draw(OwoUIGraphics graphics, Theme theme, Box frame, RadarPart radar, MapProjection projection) {
		for (RadarArea area : radar.areas()) {
			ring(graphics, theme, frame, area, projection);
		}
		for (ContactRow contact : radar.contacts()) {
			int x = (int) Math.round(projection.screenX(contact.x(), contact.z()));
			int y = (int) Math.round(projection.screenY(contact.x(), contact.z()));
			if (frame.touches(x - CONTACT_RADIUS, y - CONTACT_RADIUS, x + CONTACT_RADIUS + 1, y + CONTACT_RADIUS + 1)) {
				mark(graphics, theme, contact.domain(), x, y);
			}
		}
	}

	private static void ring(OwoUIGraphics graphics, Theme theme, Box frame, RadarArea area, MapProjection projection) {
		for (int dot = 0; dot < DOTS_IN_A_RING; dot++) {
			double angle = 2 * Math.PI * dot / DOTS_IN_A_RING;
			double worldX = area.x() + Math.cos(angle) * area.radius();
			double worldZ = area.z() + Math.sin(angle) * area.radius();
			int x = (int) Math.round(projection.screenX(worldX, worldZ));
			int y = (int) Math.round(projection.screenY(worldX, worldZ));
			if (frame.touches(x, y, x + 1, y + 1)) {
				graphics.fill(x, y, x + 1, y + 1, theme.colour("callout_gold"));
			}
		}
	}

	private static void mark(OwoUIGraphics graphics, Theme theme, Domain domain, int x, int y) {
		int r = CONTACT_RADIUS;
		graphics.fill(x - r - 1, y - r - 1, x + r + 2, y + r + 2, theme.colour("header"));
		graphics.fill(x - r, y, x + r + 1, y + 1, theme.colour("negative"));
		if (domain == Domain.AIR) {
			graphics.fill(x, y - r, x + 1, y + r + 1, theme.colour("negative"));
		}
	}
}
