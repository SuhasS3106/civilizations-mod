package io.github.suhass3106.civilizations.client.map;

import io.github.suhass3106.civilizations.client.map.MapProjection.Box;
import io.github.suhass3106.civilizations.client.theme.Theme;
import io.wispforest.owo.ui.core.OwoUIGraphics;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.Level;

public final class PlayerMarker {
	private static final int FACE = 8;
	private static final int HALF_FRAME = FACE / 2 + 1;
	private static final int POINTER_DISTANCE = 8;
	private static final int EDGE_MARGIN = 12;

	record Spot(int x, int y, double pointX, double pointY) {
	}

	private PlayerMarker() {
	}

	public static void draw(OwoUIGraphics graphics, Theme theme, Box frame, MapProjection projection,
			LocalPlayer player) {
		if (player == null || player.level().dimension() != Level.OVERWORLD) {
			return;
		}
		Spot spot = spot(frame, projection, player.getX(), player.getZ(), player.getYRot());
		int pointerX = spot.x() + (int) Math.round(spot.pointX() * POINTER_DISTANCE);
		int pointerY = spot.y() + (int) Math.round(spot.pointY() * POINTER_DISTANCE);
		int shadow = theme.colour("callout_shadow");
		int highlight = theme.colour("map_highlight");
		graphics.nextStratum();
		graphics.fill(pointerX - 2, pointerY - 2, pointerX + 2, pointerY + 2, shadow);
		graphics.fill(pointerX - 1, pointerY - 1, pointerX + 1, pointerY + 1, highlight);
		graphics.fill(spot.x() - HALF_FRAME - 1, spot.y() - HALF_FRAME - 1, spot.x() + HALF_FRAME + 1,
			spot.y() + HALF_FRAME + 1, shadow);
		graphics.fill(spot.x() - HALF_FRAME, spot.y() - HALF_FRAME, spot.x() + HALF_FRAME, spot.y() + HALF_FRAME,
			highlight);
		PlayerFaceExtractor.extractRenderState(graphics, player.getSkin(), spot.x() - FACE / 2, spot.y() - FACE / 2,
			FACE);
	}

	static Spot spot(Box frame, MapProjection projection, double worldX, double worldZ, float yaw) {
		int x = (int) Math.round(projection.screenX(worldX, worldZ));
		int y = (int) Math.round(projection.screenY(worldX, worldZ));
		if (x >= frame.left() && x < frame.right() && y >= frame.top() && y < frame.bottom()) {
			double lookX = -Math.sin(Math.toRadians(yaw));
			double lookZ = Math.cos(Math.toRadians(yaw));
			return new Spot(x, y, MapCameraState.rotateX(projection.rotation(), lookX, lookZ),
				MapCameraState.rotateZ(projection.rotation(), lookX, lookZ));
		}
		int edgeX = Math.clamp(x, frame.left() + EDGE_MARGIN, frame.right() - EDGE_MARGIN);
		int edgeY = Math.clamp(y, frame.top() + EDGE_MARGIN, frame.bottom() - EDGE_MARGIN);
		double distance = Math.hypot(x - edgeX, y - edgeY);
		return new Spot(edgeX, edgeY, (x - edgeX) / distance, (y - edgeY) / distance);
	}
}
