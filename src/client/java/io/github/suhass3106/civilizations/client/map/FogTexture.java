package io.github.suhass3106.civilizations.client.map;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.suhass3106.civilizations.client.map.MapProjection.Box;
import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.ui.view.ViewPart.SightPart;
import io.wispforest.owo.ui.core.OwoUIGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;

public final class FogTexture implements AutoCloseable {
	private static final long DRIFT_FRAME_NANOS = 50_000_000L;
	private static final double NANOS = 1_000_000_000.0;
	private static final float LONGEST_STEP = 0.1f;

	private final FogVeil veil = new FogVeil();
	private final long openedAt = System.nanoTime();
	private long liftedAt = openedAt;
	private long paintedAt;
	private MapProjection painted;
	private int[] pixels = new int[0];
	private int width;
	private int height;
	private DynamicTexture texture;

	public void draw(OwoUIGraphics graphics, Theme theme, Box frame, SightPart sight, MapProjection view) {
		long now = System.nanoTime();
		veil.follow(sight);
		boolean lifting = veil.lift(Math.min((float) ((now - liftedAt) / NANOS), LONGEST_STEP));
		liftedAt = now;
		boolean resized = resize(frame.right() - frame.left(), frame.bottom() - frame.top());
		if (resized || lifting || !view.equals(painted) || now - paintedAt >= DRIFT_FRAME_NANOS) {
			veil.soften();
			FogPainter.paint(pixels, width, height, view, veil, (now - openedAt) / NANOS,
				new FogPainter.Palette(theme.colour("map_fog_deep"), theme.colour("map_fog_light")));
			upload();
			painted = view;
			paintedAt = now;
		}
		graphics.blit(texture.getTextureView(), texture.getSampler(), frame.left(), frame.top(), frame.right(),
			frame.bottom(), 0f, 1f, 0f, 1f);
	}

	private boolean resize(int nextWidth, int nextHeight) {
		if (texture != null && width == nextWidth && height == nextHeight) {
			return false;
		}
		close();
		width = nextWidth;
		height = nextHeight;
		pixels = new int[width * height];
		texture = new DynamicTexture(() -> "civilizations_map_fog", new NativeImage(width, height, false));
		return true;
	}

	private void upload() {
		NativeImage image = texture.getPixels();
		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				image.setPixel(x, y, pixels[y * width + x]);
			}
		}
		texture.upload();
	}

	@Override
	public void close() {
		if (texture != null) {
			texture.close();
			texture = null;
		}
	}
}
