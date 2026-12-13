package io.github.suhass3106.civilizations.client.screen;

import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import io.wispforest.owo.ui.base.BaseUIComponent;
import io.wispforest.owo.ui.core.OwoUIGraphics;
import io.wispforest.owo.ui.core.Sizing;
import java.util.List;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.material.MapColor;

public final class MapComponent extends BaseUIComponent {
	private static final int RING_STEPS = 90;

	private final ViewPart.MapPart map;
	private final ViewPart.MarkersPart markers;
	private final List<ViewPart.JobRow> jobs;
	private final Theme theme;

	public MapComponent(int side, ViewPart.MapPart map, ViewPart.MarkersPart markers, List<ViewPart.JobRow> jobs,
			Theme theme) {
		this.map = map;
		this.markers = markers;
		this.jobs = jobs;
		this.theme = theme;
		horizontalSizing(Sizing.fixed(side));
		verticalSizing(Sizing.fixed(side));
	}

	@Override
	public void draw(OwoUIGraphics graphics, int mouseX, int mouseY, float partialTicks, float delta) {
		float scale = width / (float) map.size();
		graphics.fill(x, y, x + width, y + height, theme.colour("frame"));
		drawTiles(graphics, scale);
		drawRing(graphics, scale);
		for (ViewPart.Outline outline : markers.buildings()) {
			int left = px(outline.minX(), map.minX(), scale) + x;
			int top = px(outline.minZ(), map.minZ(), scale) + y;
			int right = px(outline.maxX() + 1, map.minX(), scale) + x;
			int bottom = px(outline.maxZ() + 1, map.minZ(), scale) + y;
			graphics.drawRectOutline(left, top, right - left, bottom - top,
				theme.colour(outline.site() ? "accent" : "ink"));
		}
		for (ViewPart.Marker marker : markers.citizens()) {
			int cx = px(marker.x(), map.minX(), scale) + x;
			int cz = px(marker.z(), map.minZ(), scale) + y;
			graphics.fill(cx - 1, cz - 1, cx + 2, cz + 2, theme.colour(markerToken(marker.job())));
		}
		updateTooltip(mouseX, mouseY, scale);
	}

	private void drawTiles(OwoUIGraphics graphics, float scale) {
		int size = map.size();
		for (int row = 0; row < size; row++) {
			int top = y + Math.round(row * scale);
			int bottom = y + Math.round((row + 1) * scale);
			int start = 0;
			while (start < size) {
				int colour = argb(map.colours()[row * size + start]);
				int end = start + 1;
				while (end < size && argb(map.colours()[row * size + end]) == colour) {
					end++;
				}
				if (colour != 0) {
					graphics.fill(x + Math.round(start * scale), top, x + Math.round(end * scale), bottom, colour);
				}
				start = end;
			}
		}
	}

	private void drawRing(OwoUIGraphics graphics, float scale) {
		double centreX = (markers.centre().x() + 0.5 - map.minX()) * scale + x;
		double centreZ = (markers.centre().z() + 0.5 - map.minZ()) * scale + y;
		double radius = markers.radius() * scale;
		for (int i = 0; i < RING_STEPS; i += 2) {
			double angle = Math.TAU * i / RING_STEPS;
			int dotX = (int) Math.round(centreX + Math.cos(angle) * radius);
			int dotZ = (int) Math.round(centreZ + Math.sin(angle) * radius);
			if (dotX >= x && dotX < x + width && dotZ >= y && dotZ < y + height) {
				graphics.fill(dotX, dotZ, dotX + 2, dotZ + 2, theme.colour("accent"));
			}
		}
	}

	private void updateTooltip(int mouseX, int mouseY, float scale) {
		List<ClientTooltipComponent> none = List.of();
		tooltip(none);
		for (ViewPart.Outline outline : markers.buildings()) {
			if (!outline.site() || !inside(outline, mouseX, mouseY, scale)) {
				continue;
			}
			Component line = Component.translatable("civilizations.map.building");
			Component progress = jobs.stream().filter(j -> j.id() == outline.id()).findFirst()
				.map(j -> (Component) Component.literal(j.next() + "/" + j.total()))
				.orElse(Component.empty());
			tooltip(List.of(Sections.buildingName(outline.definitionId()), line, progress));
			return;
		}
	}

	private boolean inside(ViewPart.Outline outline, int mouseX, int mouseY, float scale) {
		int left = px(outline.minX(), map.minX(), scale) + x;
		int top = px(outline.minZ(), map.minZ(), scale) + y;
		int right = px(outline.maxX() + 1, map.minX(), scale) + x;
		int bottom = px(outline.maxZ() + 1, map.minZ(), scale) + y;
		return mouseX >= left && mouseX < right && mouseY >= top && mouseY < bottom;
	}

	private static int px(int world, int origin, float scale) {
		return Math.round((world - origin) * scale);
	}

	private static int argb(byte packed) {
		int id = packed & 0xFF;
		if (id == 0) {
			return 0;
		}
		int abgr = MapColor.getColorFromPackedId(id);
		return 0xFF << 24 |(abgr & 0xFF) << 16 | (abgr & 0xFF00) | (abgr >> 16 & 0xFF);
	}

	private static String markerToken(io.github.suhass3106.civilizations.sim.Job job) {
		return switch (job) {
			case BUILDER -> "accent";
			case FARMER -> "positive";
			case TRADER -> "negative";
			case IDLE -> "ink_muted";
		};
	}
}
