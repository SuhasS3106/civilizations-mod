package io.github.suhass3106.civilizations.client.map;

import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import io.wispforest.owo.ui.core.OwoUIGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

public final class TerritoryLayer {
	private static final int FIRST_HOLDER = 2;
	private static final int FILL_ALPHA = 85;
	private static final int BORDER_ALPHA = 235;
	private static final int ICON_SIZE = 8;

	private static final Identifier WOOD_TEX = Identifier.withDefaultNamespace("textures/block/oak_log.png");
	private static final Identifier RICH_WOOD_TEX = Identifier.withDefaultNamespace("textures/block/jungle_log.png");
	private static final Identifier ORE_TEX = Identifier.withDefaultNamespace("textures/block/iron_ore.png");
	private static final Identifier COAL_TEX = Identifier.withDefaultNamespace("textures/block/coal_ore.png");
	private static final Identifier OIL_TEX = Identifier.withDefaultNamespace("textures/block/black_concrete.png");

	private TerritoryLayer() {
	}

	public static void draw(OwoUIGraphics graphics, Theme theme, int left, int top, int width, int height,
			ViewPart.TerritoryPart territory, int rotation, double camX, double camZ, float pixelScale) {
		int size = territory.size();
		if (size <= 0 || territory.holderIndex().length < size * size) {
			return;
		}
		double centerX = left + width * 0.5;
		double centerY = top + height * 0.5;
		for (int dz = 0; dz < size; dz++) {
			int cz = territory.minChunkZ() + dz;
			for (int dx = 0; dx < size; dx++) {
				int cx = territory.minChunkX() + dx;
				int raw = territory.holderIndex()[dz * size + dx] & 0xFF;
				if (raw < FIRST_HOLDER) {
					continue;
				}
				double xA = screenX(rotation, camX, camZ, centerX, pixelScale, cx * 16.0, cz * 16.0);
				double yA = screenY(rotation, camX, camZ, centerY, pixelScale, cx * 16.0, cz * 16.0);
				double xB = screenX(rotation, camX, camZ, centerX, pixelScale, (cx + 1) * 16.0, (cz + 1) * 16.0);
				double yB = screenY(rotation, camX, camZ, centerY, pixelScale, (cx + 1) * 16.0, (cz + 1) * 16.0);
				int x0 = (int) Math.floor(Math.min(xA, xB));
				int y0 = (int) Math.floor(Math.min(yA, yB));
				int x1 = (int) Math.ceil(Math.max(xA, xB));
				int y1 = (int) Math.ceil(Math.max(yA, yB));
				if (x1 <= left || x0 >= left + width || y1 <= top || y0 >= top + height) {
					continue;
				}
				int holderIdx = raw - FIRST_HOLDER;
				if (holderIdx >= territory.holders().size()) {
					continue;
				}
				int rgb = territory.holders().get(holderIdx).colour();
				graphics.fill(x0, y0, x1, y1, ARGB.color(FILL_ALPHA, rgb));
				int border = ARGB.color(BORDER_ALPHA, rgb);
				drawBorders(graphics, territory, dx, dz, cx, cz, raw, rotation, camX, camZ, centerX, centerY,
					pixelScale, border);
			}
		}
		drawResources(graphics, theme, left, top, width, height, territory, rotation, camX, camZ, centerX, centerY,
			pixelScale);
	}

	private static void drawBorders(OwoUIGraphics graphics, ViewPart.TerritoryPart territory, int dx, int dz, int cx,
			int cz, int raw, int rotation, double camX, double camZ, double centerX, double centerY,
			float pixelScale, int border) {
		int size = territory.size();
		if (dx == 0 || (territory.holderIndex()[dz * size + dx - 1] & 0xFF) != raw) {
			drawEdge(graphics, rotation, camX, camZ, centerX, centerY, pixelScale, cx * 16.0, cz * 16.0,
				cx * 16.0, (cz + 1) * 16.0, border);
		}
		if (dx + 1 == size || (territory.holderIndex()[dz * size + dx + 1] & 0xFF) != raw) {
			drawEdge(graphics, rotation, camX, camZ, centerX, centerY, pixelScale, (cx + 1) * 16.0, cz * 16.0,
				(cx + 1) * 16.0, (cz + 1) * 16.0, border);
		}
		if (dz == 0 || (territory.holderIndex()[(dz - 1) * size + dx] & 0xFF) != raw) {
			drawEdge(graphics, rotation, camX, camZ, centerX, centerY, pixelScale, cx * 16.0, cz * 16.0,
				(cx + 1) * 16.0, cz * 16.0, border);
		}
		if (dz + 1 == size || (territory.holderIndex()[(dz + 1) * size + dx] & 0xFF) != raw) {
			drawEdge(graphics, rotation, camX, camZ, centerX, centerY, pixelScale, cx * 16.0, (cz + 1) * 16.0,
				(cx + 1) * 16.0, (cz + 1) * 16.0, border);
		}
	}

	private static void drawEdge(OwoUIGraphics graphics, int rotation, double camX, double camZ, double centerX,
			double centerY, float pixelScale, double wx0, double wz0, double wx1, double wz1, int colour) {
		int x0 = (int) Math.round(screenX(rotation, camX, camZ, centerX, pixelScale, wx0, wz0));
		int y0 = (int) Math.round(screenY(rotation, camX, camZ, centerY, pixelScale, wx0, wz0));
		int x1 = (int) Math.round(screenX(rotation, camX, camZ, centerX, pixelScale, wx1, wz1));
		int y1 = (int) Math.round(screenY(rotation, camX, camZ, centerY, pixelScale, wx1, wz1));
		int minX = Math.min(x0, x1);
		int minY = Math.min(y0, y1);
		int maxX = Math.max(x0, x1);
		int maxY = Math.max(y0, y1);
		graphics.fill(minX, minY, Math.max(minX + 1, maxX), Math.max(minY + 1, maxY), colour);
	}

	private static void drawResources(OwoUIGraphics graphics, Theme theme, int left, int top, int width,
			int height, ViewPart.TerritoryPart territory, int rotation, double camX, double camZ, double centerX,
			double centerY, float pixelScale) {
		for (ViewPart.PlaceRow place : territory.places()) {
			int px = (int) Math.round(screenX(rotation, camX, camZ, centerX, pixelScale, place.x() + 0.5,
				place.z() + 0.5));
			int py = (int) Math.round(screenY(rotation, camX, camZ, centerY, pixelScale, place.x() + 0.5,
				place.z() + 0.5));
			if (px < left - 16 || px > left + width + 16 || py < top - 16 || py > top + height + 16) {
				continue;
			}
			Identifier resourceTex = resourceTexture(place.kind());
			if (resourceTex != null) {
				graphics.fill(px - 5, py - 5, px + 5, py + 5, ARGB.color(180, theme.colour("header")));
				graphics.blit(RenderPipelines.GUI_TEXTURED, resourceTex, px - ICON_SIZE / 2, py - ICON_SIZE / 2,
					0, 0, ICON_SIZE, ICON_SIZE, 16, 16, 16, 16, -1);
			}
		}
	}

	private static Identifier resourceTexture(String kind) {
		return switch (kind) {
			case "wood" -> WOOD_TEX;
			case "rich_wood" -> RICH_WOOD_TEX;
			case "ore" -> ORE_TEX;
			case "coal" -> COAL_TEX;
			case "oil" -> OIL_TEX;
			default -> null;
		};
	}

	private static double screenX(int rotation, double camX, double camZ, double centerX, float pixelScale,
			double wx, double wz) {
		return centerX + MapCameraState.rotateX(rotation, wx - camX, wz - camZ) * pixelScale;
	}

	private static double screenY(int rotation, double camX, double camZ, double centerY, float pixelScale,
			double wx, double wz) {
		return centerY + MapCameraState.rotateZ(rotation, wx - camX, wz - camZ) * pixelScale;
	}
}
