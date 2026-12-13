package io.github.suhass3106.civilizations.client.map;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

public final class MapTerrainTexture implements AutoCloseable {
	private static final Identifier TEXTURE_ID = Identifier.fromNamespaceAndPath(
		CivilizationsMod.MOD_ID, "dynamic/realm_map");

	private int revision = -1;
	private int rotation = -1;
	private int minX;
	private int minZ;
	private int size;
	private int treeRevision = -1;
	private DynamicTexture texture;
	private List<MapTerrainBaker.TreeAnchor> trees = List.of();

	public void ensure(ViewPart.MapPart map, int targetRotation) {
		int mapSize = map.size();
		if (mapSize <= 0 || map.colours().length < mapSize * mapSize) {
			return;
		}
		int rot = targetRotation & 3;
		if (texture != null && revision == map.revision() && rotation == rot
			&& minX == map.minX() && minZ == map.minZ() && size == mapSize) {
			return;
		}
		int texSize = mapSize * MapTerrainBaker.TEX_SCALE;
		int[] pixels = MapTerrainBaker.bakePixels(map, rot);
		NativeImage image = new NativeImage(texSize, texSize, false);
		for (int py = 0; py < texSize; py++) {
			int row = py * texSize;
			for (int px = 0; px < texSize; px++) {
				image.setPixel(px, py, pixels[row + px]);
			}
		}
		DynamicTexture next = new DynamicTexture(() -> "civilizations_realm_map", image);
		Minecraft.getInstance().getTextureManager().register(TEXTURE_ID, next);
		texture = next;
		boolean gridChanged = treeRevision != map.revision() || minX != map.minX()
			|| minZ != map.minZ() || size != mapSize;
		revision = map.revision();
		rotation = rot;
		minX = map.minX();
		minZ = map.minZ();
		size = mapSize;
		if (gridChanged) {
			trees = MapTerrainBaker.extractTrees(map);
			treeRevision = map.revision();
		}
	}

	public GpuTextureView textureView() {
		return texture == null ? null : texture.getTextureView();
	}

	public GpuSampler sampler() {
		return texture == null ? null : texture.getSampler();
	}

	public List<MapTerrainBaker.TreeAnchor> trees() {
		return trees;
	}

	@Override
	public void close() {
		if (texture != null) {
			Minecraft.getInstance().getTextureManager().release(TEXTURE_ID);
			texture = null;
			revision = -1;
			rotation = -1;
			treeRevision = -1;
			trees = List.of();
		}
	}
}
