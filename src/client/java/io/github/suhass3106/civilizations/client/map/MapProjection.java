package io.github.suhass3106.civilizations.client.map;

public record MapProjection(
	int rotation,
	double camX,
	double camZ,
	double centerX,
	double centerY,
	float pixelScale
) {
	public record Box(int left, int top, int right, int bottom) {
		public boolean touches(int x0, int y0, int x1, int y1) {
			return right > x0 && left < x1 && bottom > y0 && top < y1;
		}
	}

	public double screenX(double wx, double wz) {
		return centerX + MapCameraState.rotateX(rotation, wx - camX, wz - camZ) * pixelScale;
	}

	public double screenY(double wx, double wz) {
		return centerY + MapCameraState.rotateZ(rotation, wx - camX, wz - camZ) * pixelScale;
	}

	public double worldX(double sx, double sy) {
		return camX + MapCameraState.unrotateX(rotation, sx - centerX, sy - centerY) / pixelScale;
	}

	public double worldZ(double sx, double sy) {
		return camZ + MapCameraState.unrotateZ(rotation, sx - centerX, sy - centerY) / pixelScale;
	}

	public Box box(double minX, double minZ, double maxX, double maxZ) {
		double xA = screenX(minX, minZ);
		double yA = screenY(minX, minZ);
		double xB = screenX(maxX, maxZ);
		double yB = screenY(maxX, maxZ);
		return new Box((int) Math.round(Math.min(xA, xB)), (int) Math.round(Math.min(yA, yB)),
			(int) Math.round(Math.max(xA, xB)), (int) Math.round(Math.max(yA, yB)));
	}
}
