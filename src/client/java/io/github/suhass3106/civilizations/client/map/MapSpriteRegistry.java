package io.github.suhass3106.civilizations.client.map;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.Job;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class MapSpriteRegistry {
	public record Sprite(Identifier texture, Identifier maskTexture, int width, int height) {
	}

	private static final Logger LOGGER = LoggerFactory.getLogger(MapSpriteRegistry.class);
	private static final int DEFAULT_BUILDING_SIZE = 32;
	private static final int TREE_WIDTH = 24;
	private static final int TREE_HEIGHT = 28;
	private static final int CITIZEN_SIZE = 8;
	private static final String[] DIR_SUFFIXES = {"n", "e", "s", "w"};

	private static final Sprite CONSTRUCTION_OVERLAY = new Sprite(
		id("textures/gui/map/buildings/construction_overlay.png"), null, DEFAULT_BUILDING_SIZE, DEFAULT_BUILDING_SIZE);
	private static final Sprite TREE_OAK = new Sprite(
		id("textures/gui/map/trees/oak.png"), null, TREE_WIDTH, TREE_HEIGHT);
	private static final Sprite TREE_PINE = new Sprite(
		id("textures/gui/map/trees/pine.png"), null, TREE_WIDTH, TREE_HEIGHT);

	private static final Map<String, Sprite> BUILDING_CACHE = new HashMap<>();
	private static final Map<Identifier, Sprite> LOADED_TEXTURES = new HashMap<>();
	private static final Set<Identifier> REGISTERED_MASKS = new HashSet<>();

	private MapSpriteRegistry() {
	}

	public static Sprite building(String definitionId) {
		return building(definitionId, 0);
	}

	public static Sprite building(String definitionId, int rotation) {
		String key = shortId(definitionId);
		String dir = DIR_SUFFIXES[rotation & 3];
		return BUILDING_CACHE.computeIfAbsent(key + ":" + dir, ignored -> resolveBuilding(key, dir));
	}

	public static Sprite constructionOverlay() {
		return CONSTRUCTION_OVERLAY;
	}

	public static Sprite tree(boolean pine) {
		return pine ? TREE_PINE : TREE_OAK;
	}

	static CanopyBaker.Stamp treeStamp(boolean pine) {
		Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(tree(pine).texture());
		if (resource.isPresent()) {
			try (InputStream in = resource.get().open(); NativeImage image = NativeImage.read(in)) {
				return new CanopyBaker.Stamp(image.getWidth(), image.getHeight(), image.getPixels());
			} catch (IOException unreadable) {
				LOGGER.warn("The map cannot read the tree {}", tree(pine).texture(), unreadable);
			}
		}
		return new CanopyBaker.Stamp(1, 1, new int[] {MapTerrainBaker.CLEAR});
	}

	public static Sprite citizen(Job job) {
		Identifier texture = id("textures/gui/map/citizens/" + job.name().toLowerCase(Locale.ROOT) + ".png");
		Minecraft mc = Minecraft.getInstance();
		if (mc != null && mc.getResourceManager() != null && mc.getResourceManager().getResource(texture).isEmpty()) {
			texture = id("textures/gui/map/citizens/idle.png");
		}
		return new Sprite(texture, null, CITIZEN_SIZE, CITIZEN_SIZE);
	}

	public static void clearCache() {
		Minecraft mc = Minecraft.getInstance();
		if (mc != null && mc.getTextureManager() != null) {
			for (Identifier maskId : REGISTERED_MASKS) {
				mc.getTextureManager().release(maskId);
			}
		}
		REGISTERED_MASKS.clear();
		LOADED_TEXTURES.clear();
		BUILDING_CACHE.clear();
	}

	private static Sprite resolveBuilding(String key, String dir) {
		ResourceManager resources = Minecraft.getInstance().getResourceManager();
		if (!key.isEmpty()) {
			Identifier directional = id("textures/gui/map/buildings/" + key + "_" + dir + ".png");
			if (resources.getResource(directional).isPresent()) {
				return loadOrCached(directional, key + "_" + dir);
			}
			Identifier base = id("textures/gui/map/buildings/" + key + ".png");
			if (resources.getResource(base).isPresent()) {
				return loadOrCached(base, key);
			}
		}
		Identifier fallback = id("textures/gui/map/buildings/fallback.png");
		return loadOrCached(fallback, "fallback");
	}

	private static Sprite loadOrCached(Identifier textureId, String maskKey) {
		return LOADED_TEXTURES.computeIfAbsent(textureId, tid -> buildSprite(tid, maskKey));
	}

	private static Sprite buildSprite(Identifier textureId, String maskKey) {
		Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(textureId);
		if (resource.isEmpty()) {
			return new Sprite(textureId, textureId, DEFAULT_BUILDING_SIZE, DEFAULT_BUILDING_SIZE);
		}
		try (InputStream in = resource.get().open(); NativeImage src = NativeImage.read(in)) {
			int w = src.getWidth();
			int h = src.getHeight();
			NativeImage mask = new NativeImage(w, h, false);
			for (int py = 0; py < h; py++) {
				for (int px = 0; px < w; px++) {
					int argb = src.getPixel(px, py);
					mask.setPixel(px, py, (argb >>> 24) > 0 ? 0xFFFFFFFF : 0);
				}
			}
			Identifier maskId = id("dynamic/map_mask/" + maskKey);
			DynamicTexture maskTex = new DynamicTexture(() -> "civilizations_map_mask_" + maskKey, mask);
			Minecraft.getInstance().getTextureManager().register(maskId, maskTex);
			REGISTERED_MASKS.add(maskId);
			return new Sprite(textureId, maskId, w, h);
		} catch (IOException e) {
			return new Sprite(textureId, textureId, DEFAULT_BUILDING_SIZE, DEFAULT_BUILDING_SIZE);
		}
	}

	private static String shortId(String definitionId) {
		if (definitionId == null) {
			return "";
		}
		int colon = definitionId.indexOf(':');
		return colon < 0 ? definitionId : definitionId.substring(colon + 1);
	}

	private static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, path);
	}
}
