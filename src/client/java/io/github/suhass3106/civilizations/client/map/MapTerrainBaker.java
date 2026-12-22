package io.github.suhass3106.civilizations.client.map;

import io.github.suhass3106.civilizations.ui.view.MapTerrain;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class MapTerrainBaker {
	public static final int TEX_SCALE = 2;
	public static final int TREE_MIN_SPACING = 5;

	public record TreeAnchor(int worldX, int worldZ, boolean pine) {
	}

	private record TreeCandidate(int worldX, int worldZ, boolean pine, int score) {
	}

	static final int CLEAR = 0;

	private static final int GRASS_SUNLIT = 0xFF6B8C42;
	private static final int GRASS_MID = 0xFF577836;
	private static final int GRASS_DEEP = 0xFF46632C;
	private static final int GRASS_TUFT_DARK = 0xFF3A5224;
	private static final int GRASS_TUFT_TIP = 0xFF799D4C;
	private static final int PATH_BORDER = 0xFF5C442B;
	private static final int SUN_TINT = 0xFFFFF5D8;
	private static final int SHADOW_TINT = 0xFF241A12;
	private static final int SHORE_BANK = 0xFF33362E;
	private static final int SHORE_FOAM = 0xFF69A8B3;
	private static final int DAMP_BANK = 0xFF4E6338;

	private MapTerrainBaker() {
	}

	public static int[] bakePixels(ViewPart.MapPart map) {
		return bakePixels(map, 0);
	}

	public static int[] bakePixels(ViewPart.MapPart map, int rotation) {
		int size = map.size();
		if (size <= 0 || map.colours().length < size * size) {
			return new int[0];
		}
		int rot = rotation & 3;
		int texSize = size * TEX_SCALE;
		int[] pixels = new int[texSize * texSize];
		byte[] tiles = map.colours();
		for (int rz = 0; rz < size; rz++) {
			for (int rx = 0; rx < size; rx++) {
				int dx = sourceX(rot, rx, rz, size);
				int dz = sourceZ(rot, rx, rz, size);
				byte packed = tiles[dz * size + dx];
				MapTerrain.Kind kind = MapTerrain.kind(packed);
				int shade = MapTerrain.shade(packed);
				int variant = MapTerrain.variant(packed);
				int worldX = map.minX() + dx;
				int worldZ = map.minZ() + dz;
				MapTerrain.Kind north = screenNeighbor(tiles, size, rot, rx, rz - 1, kind);
				MapTerrain.Kind south = screenNeighbor(tiles, size, rot, rx, rz + 1, kind);
				MapTerrain.Kind west = screenNeighbor(tiles, size, rot, rx - 1, rz, kind);
				MapTerrain.Kind east = screenNeighbor(tiles, size, rot, rx + 1, rz, kind);
				for (int rsz = 0; rsz < TEX_SCALE; rsz++) {
					int py = rz * TEX_SCALE + rsz;
					for (int rsx = 0; rsx < TEX_SCALE; rsx++) {
						int px = rx * TEX_SCALE + rsx;
						int wsx = subSourceX(rot, rsx, rsz);
						int wsz = subSourceZ(rot, rsx, rsz);
						int subX = worldX * TEX_SCALE + wsx;
						int subZ = worldZ * TEX_SCALE + wsz;
						pixels[py * texSize + px] = sampleSubpixel(kind, shade, variant, rot,
							worldX, worldZ, subX, subZ, rsx, rsz, north, south, west, east);
					}
				}
			}
		}
		return pixels;
	}

	public static List<TreeAnchor> extractTrees(ViewPart.MapPart map) {
		int size = map.size();
		if (size <= 0 || map.colours().length < size * size) {
			return List.of();
		}
		byte[] tiles = map.colours();
		List<TreeCandidate> candidates = new ArrayList<>();
		for (int dz = 0; dz < size; dz++) {
			for (int dx = 0; dx < size; dx++) {
				byte packed = tiles[dz * size + dx];
				if (MapTerrain.kind(packed) != MapTerrain.Kind.TREE_CANOPY) {
					continue;
				}
				int worldX = map.minX() + dx;
				int worldZ = map.minZ() + dz;
				boolean pine = MapTerrain.variant(packed) == MapTerrain.VARIANT_PINE;
				int interior = canopyNeighbors(tiles, size, dx, dz);
				int jitter = hash(worldX, worldZ) & 0xFF;
				int score = (interior << 8) + jitter;
				candidates.add(new TreeCandidate(worldX, worldZ, pine, score));
			}
		}
		candidates.sort(Comparator.comparingInt(TreeCandidate::score).reversed()
			.thenComparingInt(TreeCandidate::worldZ)
			.thenComparingInt(TreeCandidate::worldX));
		boolean[] trees = new boolean[size * size];
		List<TreeAnchor> accepted = new ArrayList<>();
		for (TreeCandidate candidate : candidates) {
			int dx = candidate.worldX() - map.minX();
			int dz = candidate.worldZ() - map.minZ();
			if (isFarEnough(trees, size, dx, dz)) {
				trees[dz * size + dx] = true;
				accepted.add(new TreeAnchor(candidate.worldX(), candidate.worldZ(), candidate.pine()));
			}
		}
		accepted.sort(Comparator.comparingInt(TreeAnchor::worldZ).thenComparingInt(TreeAnchor::worldX));
		return List.copyOf(accepted);
	}

	private static int sourceX(int rot, int rx, int rz, int size) {
		return switch (rot) {
			case 1 -> rz;
			case 2 -> size - 1 - rx;
			case 3 -> size - 1 - rz;
			default -> rx;
		};
	}

	private static int sourceZ(int rot, int rx, int rz, int size) {
		return switch (rot) {
			case 1 -> size - 1 - rx;
			case 2 -> size - 1 - rz;
			case 3 -> rx;
			default -> rz;
		};
	}

	private static int subSourceX(int rot, int rsx, int rsz) {
		return switch (rot) {
			case 1 -> rsz;
			case 2 -> 1 - rsx;
			case 3 -> 1 - rsz;
			default -> rsx;
		};
	}

	private static int subSourceZ(int rot, int rsx, int rsz) {
		return switch (rot) {
			case 1 -> 1 - rsx;
			case 2 -> 1 - rsz;
			case 3 -> rsx;
			default -> rsz;
		};
	}

	private static boolean isFarEnough(boolean[] trees, int size, int dx, int dz) {
		int reach = TREE_MIN_SPACING - 1;
		for (int z = Math.max(0, dz - reach); z <= Math.min(size - 1, dz + reach); z++) {
			for (int x = Math.max(0, dx - reach); x <= Math.min(size - 1, dx + reach); x++) {
				int awayX = x - dx;
				int awayZ = z - dz;
				if (trees[z * size + x] && awayX * awayX + awayZ * awayZ < TREE_MIN_SPACING * TREE_MIN_SPACING) {
					return false;
				}
			}
		}
		return true;
	}

	private static int canopyNeighbors(byte[] tiles, int size, int dx, int dz) {
		int count = 0;
		for (int oz = -1; oz <= 1; oz++) {
			for (int ox = -1; ox <= 1; ox++) {
				if (ox == 0 && oz == 0) {
					continue;
				}
				int nx = dx + ox;
				int nz = dz + oz;
				if (nx >= 0 && nx < size && nz >= 0 && nz < size
					&& MapTerrain.kind(tiles[nz * size + nx]) == MapTerrain.Kind.TREE_CANOPY) {
					count++;
				}
			}
		}
		return count;
	}

	private static MapTerrain.Kind screenNeighbor(byte[] tiles, int size, int rot, int rx, int rz,
			MapTerrain.Kind fallback) {
		if (rx < 0 || rx >= size || rz < 0 || rz >= size) {
			return fallback;
		}
		int dx = sourceX(rot, rx, rz, size);
		int dz = sourceZ(rot, rx, rz, size);
		MapTerrain.Kind kind = MapTerrain.kind(tiles[dz * size + dx]);
		return kind == MapTerrain.Kind.VOID ? fallback : kind;
	}

	private static int sampleSubpixel(MapTerrain.Kind kind, int shade, int variant, int rot,
			int worldX, int worldZ, int subX, int subZ, int rsx, int rsz,
			MapTerrain.Kind north, MapTerrain.Kind south, MapTerrain.Kind west, MapTerrain.Kind east) {
		if (kind == MapTerrain.Kind.VOID) {
			return CLEAR;
		}
		int h = hash(subX, subZ);
		if (isWater(kind)) {
			return waterColor(kind, h, rsx, rsz, north, south, west, east);
		}
		int color = baseTerrainColor(kind, variant, worldX, worldZ, subX, subZ, h, rsx, rsz,
			north, south, west, east);
		if ((rsz == 0 && isWater(north)) || (rsz == 1 && isWater(south))
			|| (rsx == 0 && isWater(west)) || (rsx == 1 && isWater(east))) {
			if (isGrassLike(kind)) {
				color = lerp(color, DAMP_BANK, 0.35f);
			}
		}
		int effectiveShade = rot == 0 ? shade : MapTerrain.SHADE_FLAT;
		return applyShade(color, kind, effectiveShade);
	}

	private static int waterColor(MapTerrain.Kind kind, int h, int rsx, int rsz,
			MapTerrain.Kind north, MapTerrain.Kind south, MapTerrain.Kind west, MapTerrain.Kind east) {
		boolean edgeN = !isWater(north);
		boolean edgeS = !isWater(south);
		boolean edgeW = !isWater(west);
		boolean edgeE = !isWater(east);
		boolean onBank = (rsz == 0 && edgeN) || (rsz == 1 && edgeS) || (rsx == 0 && edgeW) || (rsx == 1 && edgeE);
		if (onBank) {
			return SHORE_BANK;
		}
		int base = kind == MapTerrain.Kind.DEEP_WATER ? 0xFF2A5B6B : 0xFF3E7F8C;
		if (edgeN || edgeW) {
			base = lerp(base, SHORE_FOAM, 0.55f);
		} else if (edgeS || edgeE) {
			base = lerp(base, SHORE_FOAM, 0.25f);
		} else if ((h & 15) == 0) {
			base = kind == MapTerrain.Kind.DEEP_WATER ? 0xFF346B7C : 0xFF5499A6;
		} else if ((h & 15) == 1) {
			base = kind == MapTerrain.Kind.DEEP_WATER ? 0xFF244F5E : 0xFF35717E;
		}
		return base;
	}

	private static int baseTerrainColor(MapTerrain.Kind kind, int variant, int worldX, int worldZ,
			int subX, int subZ, int h, int rsx, int rsz,
			MapTerrain.Kind north, MapTerrain.Kind south, MapTerrain.Kind west, MapTerrain.Kind east) {
		int roll = h & 63;
		return switch (kind) {
			case GRASS -> painterlyGrass(worldX, worldZ, subX, subZ, rsx, rsz, roll, false);
			case MEADOW -> painterlyGrass(worldX, worldZ, subX, subZ, rsx, rsz, roll, variant == 1);
			case FOREST_FLOOR -> {
				int base = lerp(GRASS_DEEP, 0xFF425C2A, 0.4f);
				if (roll < 7) {
					yield 0xFF635238;
				}
				if (roll < 15) {
					yield 0xFF537238;
				}
				yield base;
			}
			case TREE_CANOPY -> lerp(GRASS_DEEP, 0xFF3D5828, valueNoise(subX / 16.0, subZ / 16.0) * 0.5f);
			case SAND -> {
				if (roll < 5) {
					yield 0xFFC4A974;
				}
				yield roll < 14 ? 0xFFE5CE9E : 0xFFD9C08C;
			}
			case PATH_STONE -> pathStoneColor(roll, rsx, rsz, north, south, west, east);
			case PATH_DIRT -> pathDirtColor(roll, rsx, rsz, north, south, west, east);
			case FARMLAND -> rsz == 1 ? 0xFF533925 : 0xFF6B4C32;
			case CROPS -> {
				if (rsz == 1) {
					yield 0xFF987331;
				}
				if (variant == 1) {
					yield roll < 16 ? 0xFF6BA048 : 0xFF588A38;
				}
				if (variant == 2) {
					yield roll < 16 ? 0xFFB45B4E : 0xFF689342;
				}
				yield roll < 20 ? 0xFFE8C462 : 0xFFD4A844;
			}
			case SNOW -> roll < 9 ? 0xFFCCD8E2 : 0xFFE7EDF0;
			case STONE -> {
				if (roll < 7) {
					yield 0xFF666562;
				}
				yield roll > 50 ? 0xFF94928D : 0xFF807E7A;
			}
			case WOOD -> rsz == 1 && roll < 20 ? 0xFF724A2A : (roll > 48 ? 0xFFA17047 : 0xFF8C5E38);
			case ROOF -> roll < 10 ? 0xFF823C2E : (roll > 50 ? 0xFFBE6450 : 0xFFA85240);
			default -> CLEAR;
		};
	}

	private static int painterlyGrass(int worldX, int worldZ, int subX, int subZ, int rsx, int rsz,
			int roll, boolean flowers) {
		float patch = 0.70f * valueNoise(subX / 20.0, subZ / 20.0)
			+ 0.30f * valueNoise(subX / 10.0 + 17.3, subZ / 10.0 - 9.1);
		int base = patch < 0.5f
			? lerp(GRASS_DEEP, GRASS_MID, patch * 2.0f)
			: lerp(GRASS_MID, GRASS_SUNLIT, (patch - 0.5f) * 2.0f);
		if (flowers && roll == 0) {
			return 0xFFF2E2A8;
		}
		if (roll == 1) {
			return 0xFFF2E2A8;
		}
		if (roll == 2 && flowers) {
			return 0xFFE8BC52;
		}
		if (roll == 3 && flowers) {
			return 0xFFC9787E;
		}
		int clusterHash = hash(Math.floorDiv(worldX, 2), Math.floorDiv(worldZ, 2));
		if ((clusterHash & 15) == 0) {
			int tx = Math.floorMod(clusterHash >>> 4, 2);
			int tz = Math.floorMod(clusterHash >>> 5, 2);
			if (Math.floorMod(worldX, 2) == tx && Math.floorMod(worldZ, 2) == tz) {
				if (rsx == 0 && rsz == 0) {
					return lerp(base, GRASS_TUFT_TIP, 0.7f);
				}
				return lerp(base, GRASS_TUFT_DARK, 0.65f);
			}
		}
		if (((subX + subZ) & 1) == 0 && roll < 18) {
			return lerp(base, GRASS_SUNLIT, 0.16f);
		}
		return base;
	}

	private static int pathStoneColor(int roll, int rsx, int rsz,
			MapTerrain.Kind north, MapTerrain.Kind south, MapTerrain.Kind west, MapTerrain.Kind east) {
		if (touchesGrass(rsx, rsz, north, south, west, east)) {
			return PATH_BORDER;
		}
		int base;
		if (roll < 10) {
			base = 0xFF7D7466;
		} else if (roll > 48) {
			base = 0xFFB5AB9B;
		} else {
			base = 0xFF9B9182;
		}
		if (rsx == 0 || rsz == 0) {
			return lerp(base, SUN_TINT, 0.10f);
		}
		return lerp(base, SHADOW_TINT, 0.08f);
	}

	private static int pathDirtColor(int roll, int rsx, int rsz,
			MapTerrain.Kind north, MapTerrain.Kind south, MapTerrain.Kind west, MapTerrain.Kind east) {
		if (touchesGrass(rsx, rsz, north, south, west, east)) {
			return PATH_BORDER;
		}
		int base;
		if (roll < 10) {
			base = 0xFF8C6942;
		} else if (roll > 48) {
			base = 0xFFC0996A;
		} else {
			base = 0xFFA98357;
		}
		if (rsx == 0 || rsz == 0) {
			return lerp(base, SUN_TINT, 0.08f);
		}
		return lerp(base, SHADOW_TINT, 0.08f);
	}

	private static boolean touchesGrass(int rsx, int rsz,
			MapTerrain.Kind north, MapTerrain.Kind south, MapTerrain.Kind west, MapTerrain.Kind east) {
		return (rsz == 0 && isGrassLike(north))
			|| (rsz == 1 && isGrassLike(south))
			|| (rsx == 0 && isGrassLike(west))
			|| (rsx == 1 && isGrassLike(east));
	}

	private static boolean isGrassLike(MapTerrain.Kind kind) {
		return kind == MapTerrain.Kind.GRASS
			|| kind == MapTerrain.Kind.MEADOW
			|| kind == MapTerrain.Kind.FOREST_FLOOR;
	}

	static float valueNoise(double x, double z) {
		int ix = (int) Math.floor(x);
		int iz = (int) Math.floor(z);
		double fx = x - ix;
		double fz = z - iz;
		double ux = fx * fx * (3.0 - 2.0 * fx);
		double uz = fz * fz * (3.0 - 2.0 * fz);
		double v00 = hashUnit(ix, iz);
		double v10 = hashUnit(ix + 1, iz);
		double v01 = hashUnit(ix, iz + 1);
		double v11 = hashUnit(ix + 1, iz + 1);
		double a = v00 + (v10 - v00) * ux;
		double b = v01 + (v11 - v01) * ux;
		return (float) (a + (b - a) * uz);
	}

	private static double hashUnit(int x, int z) {
		return (hash(x, z) & 0xFFFF) / 65535.0;
	}

	private static int applyShade(int color, MapTerrain.Kind kind, int shade) {
		float scale = (kind == MapTerrain.Kind.TREE_CANOPY || kind == MapTerrain.Kind.CROPS) ? 0.45f : 1.0f;
		return switch (shade) {
			case MapTerrain.SHADE_RAISED -> lerp(color, SUN_TINT, 0.11f * scale);
			case MapTerrain.SHADE_SLOPE -> lerp(color, SHADOW_TINT, 0.13f * scale);
			case MapTerrain.SHADE_DROP -> lerp(color, SHADOW_TINT, 0.24f * scale);
			default -> color;
		};
	}

	private static boolean isWater(MapTerrain.Kind kind) {
		return kind == MapTerrain.Kind.WATER || kind == MapTerrain.Kind.DEEP_WATER;
	}

	private static int lerp(int a, int b, float t) {
		int ar = (a >>> 16) & 0xFF;
		int ag = (a >>> 8) & 0xFF;
		int ab = a & 0xFF;
		int br = (b >>> 16) & 0xFF;
		int bg = (b >>> 8) & 0xFF;
		int bb = b & 0xFF;
		int r = Math.round(ar + (br - ar) * t);
		int g = Math.round(ag + (bg - ag) * t);
		int bl = Math.round(ab + (bb - ab) * t);
		return 0xFF000000 | (r << 16) | (g << 8) | bl;
	}

	static int hash(int x, int z) {
		int h = x * 374761393 + z * 668265263;
		h = (h ^ (h >>> 13)) * 1274126177;
		return h ^ (h >>> 16);
	}
}
