package io.github.suhass3106.civilizations.client.map;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.ui.view.MapWindow;
import io.github.suhass3106.civilizations.ui.view.ViewPart.Rect;

public final class MapCameraState {
	public enum MapScale {
		LOCAL(0),
		CHUNKS_64(64),
		CHUNKS_128(128);

		private final int chunks;

		MapScale(int chunks) {
			this.chunks = chunks;
		}

		public int chunks() {
			return chunks;
		}
	}

	public static final int ROTATIONS = 4;
	public static final float MIN_ZOOM = 1.0f;
	public static final float MAX_ZOOM = 4.0f;
	public static final float DEFAULT_ZOOM = 1.5f;
	public static final float ZOOM_STEP = 1.25f;

	private static final String[] LABELS = {"N", "E", "S", "W"};
	private static final String[] DIR_SUFFIXES = {"n", "e", "s", "w"};

	private int rotation;
	private float zoom = DEFAULT_ZOOM;
	private MapScale scale = MapScale.LOCAL;
	private float panX;
	private float panZ;
	private boolean dragging;
	private MapWindow window;
	private Pos centre = new Pos(0, 0, 0);
	private Rect reach = new Rect(0, 0, 0, 0);

	public int rotation() {
		return rotation;
	}

	public String compassLabel() {
		return LABELS[rotation];
	}

	public String directionSuffix() {
		return DIR_SUFFIXES[rotation];
	}

	public float zoom() {
		return zoom;
	}

	public MapScale scale() {
		return scale;
	}

	public void setScale(MapScale next) {
		scale = next;
	}

	public void cycleScale() {
		scale = switch (scale) {
			case LOCAL -> MapScale.CHUNKS_64;
			case CHUNKS_64 -> MapScale.CHUNKS_128;
			case CHUNKS_128 -> MapScale.LOCAL;
		};
	}

	public float panX() {
		return panX;
	}

	public float panZ() {
		return panZ;
	}

	public boolean dragging() {
		return dragging;
	}

	public void setDragging(boolean dragging) {
		this.dragging = dragging;
	}

	public void rotateClockwise() {
		rotation = (rotation + 1) & 3;
	}

	public void rotateCounterClockwise() {
		rotation = (rotation + 3) & 3;
	}

	public void zoomIn() {
		if (scale == MapScale.CHUNKS_128) {
			scale = MapScale.CHUNKS_64;
			return;
		}
		if (scale == MapScale.CHUNKS_64) {
			scale = MapScale.LOCAL;
			zoom = MIN_ZOOM;
			return;
		}
		setZoom(zoom * ZOOM_STEP);
	}

	public void zoomOut() {
		if (scale == MapScale.LOCAL) {
			if (zoom <= MIN_ZOOM + 0.01f) {
				scale = MapScale.CHUNKS_64;
			} else {
				setZoom(zoom / ZOOM_STEP);
			}
			return;
		}
		if (scale == MapScale.CHUNKS_64) {
			scale = MapScale.CHUNKS_128;
		}
	}

	public void zoomByScroll(double amount) {
		if (amount > 0) {
			zoomIn();
		} else if (amount < 0) {
			zoomOut();
		}
	}

	public void setZoom(float next) {
		zoom = Math.clamp(next, MIN_ZOOM, MAX_ZOOM);
	}

	public void reset() {
		zoom = DEFAULT_ZOOM;
		scale = MapScale.LOCAL;
		panX = 0f;
		panZ = 0f;
	}

	public void follow(Pos nextCentre, Rect nextReach) {
		if (!centre.equals(nextCentre)) {
			panX = 0f;
			panZ = 0f;
		}
		centre = nextCentre;
		reach = nextReach;
		clampPan();
	}

	public boolean enters(MapWindow next) {
		if (next.equals(window)) {
			return false;
		}
		window = next;
		return true;
	}

	public void panByScreenDelta(double screenDx, double screenDy, float pixelScale) {
		if (pixelScale <= 0f) {
			return;
		}
		double rx = -screenDx / pixelScale;
		double rz = -screenDy / pixelScale;
		panX += (float) unrotateX(rotation, rx, rz);
		panZ += (float) unrotateZ(rotation, rx, rz);
		clampPan();
	}

	private void clampPan() {
		panX = Math.clamp(panX, reach.minX() - centre.x(), reach.maxX() - centre.x());
		panZ = Math.clamp(panZ, reach.minZ() - centre.z(), reach.maxZ() - centre.z());
	}

	public static double rotateX(int rotation, double dx, double dz) {
		return switch (rotation & 3) {
			case 1 -> -dz;
			case 2 -> -dx;
			case 3 -> dz;
			default -> dx;
		};
	}

	public static double rotateZ(int rotation, double dx, double dz) {
		return switch (rotation & 3) {
			case 1 -> dx;
			case 2 -> -dz;
			case 3 -> -dx;
			default -> dz;
		};
	}

	public static double unrotateX(int rotation, double rx, double rz) {
		return switch (rotation & 3) {
			case 1 -> rz;
			case 2 -> -rx;
			case 3 -> -rz;
			default -> rx;
		};
	}

	public static double unrotateZ(int rotation, double rx, double rz) {
		return switch (rotation & 3) {
			case 1 -> -rx;
			case 2 -> -rz;
			case 3 -> rx;
			default -> rz;
		};
	}
}
