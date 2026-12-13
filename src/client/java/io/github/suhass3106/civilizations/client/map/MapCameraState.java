package io.github.suhass3106.civilizations.client.map;

public final class MapCameraState {
	public static final int ROTATIONS = 4;
	public static final float MIN_ZOOM = 1.0f;
	public static final float MAX_ZOOM = 4.0f;
	public static final float DEFAULT_ZOOM = 1.5f;
	public static final float ZOOM_STEP = 1.25f;

	private static final String[] LABELS = {"N", "E", "S", "W"};
	private static final String[] DIR_SUFFIXES = {"n", "e", "s", "w"};

	private int rotation;
	private float zoom = DEFAULT_ZOOM;
	private float panX;
	private float panZ;
	private boolean dragging;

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
		setZoom(zoom * ZOOM_STEP);
	}

	public void zoomOut() {
		setZoom(zoom / ZOOM_STEP);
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
		panX = 0f;
		panZ = 0f;
	}

	public void panByScreenDelta(double screenDx, double screenDy, float pixelScale, float maxPanRadius) {
		if (pixelScale <= 0f) {
			return;
		}
		double rx = -screenDx / pixelScale;
		double rz = -screenDy / pixelScale;
		panX += (float) unrotateX(rotation, rx, rz);
		panZ += (float) unrotateZ(rotation, rx, rz);
		clampPan(maxPanRadius);
	}

	public void clampPan(float maxPanRadius) {
		float limit = Math.max(0f, maxPanRadius);
		panX = Math.clamp(panX, -limit, limit);
		panZ = Math.clamp(panZ, -limit, limit);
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
