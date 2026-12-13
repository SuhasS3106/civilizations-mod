package io.github.suhass3106.civilizations.ui.view;

public final class MapTerrain {
	public enum Kind {
		VOID,
		GRASS,
		MEADOW,
		FOREST_FLOOR,
		TREE_CANOPY,
		WATER,
		DEEP_WATER,
		SAND,
		PATH_STONE,
		PATH_DIRT,
		FARMLAND,
		CROPS,
		SNOW,
		STONE,
		WOOD,
		ROOF
	}

	public static final int SHADE_FLAT = 0;
	public static final int SHADE_RAISED = 1;
	public static final int SHADE_SLOPE = 2;
	public static final int SHADE_DROP = 3;

	public static final int VARIANT_OAK = 0;
	public static final int VARIANT_PINE = 1;
	public static final int VARIANT_BIRCH = 2;
	public static final int VARIANT_DARK = 3;

	private static final Kind[] KINDS = Kind.values();

	private MapTerrain() {
	}

	public static byte pack(Kind kind, int shade, int variant) {
		int k = kind.ordinal() & 0x0F;
		int s = (shade & 0x03) << 4;
		int v = (variant & 0x03) << 6;
		return (byte) (k | s | v);
	}

	public static Kind kind(byte packed) {
		return KINDS[packed & 0x0F];
	}

	public static int shade(byte packed) {
		return (packed >>> 4) & 0x03;
	}

	public static int variant(byte packed) {
		return (packed >>> 6) & 0x03;
	}
}
