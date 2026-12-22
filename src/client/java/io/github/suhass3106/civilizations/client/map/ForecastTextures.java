package io.github.suhass3106.civilizations.client.map;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
import io.github.suhass3106.civilizations.client.map.ForecastBaker.Baked;
import io.github.suhass3106.civilizations.client.map.ForecastBaker.Detail;
import io.github.suhass3106.civilizations.client.map.ForecastBaker.Paint;
import io.github.suhass3106.civilizations.ui.view.ForecastTile;
import io.github.suhass3106.civilizations.ui.view.MapWindow.TileKey;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.Util;

public final class ForecastTextures implements AutoCloseable {
	private static final int MAX_NEAR = 24;
	private static final int MAX_FAR = 256;
	private static final int NEAR_UPLOADS_PER_FRAME = 1;
	private static final int FAR_UPLOADS_PER_FRAME = 8;

	private record Slot(TileKey key, int rotation) {
	}

	public static final int CANOPY_MARGIN = CanopyBaker.MARGIN;

	public record Layer(GpuTextureView view, GpuSampler sampler) {
		private static Layer of(DynamicTexture texture) {
			return new Layer(texture.getTextureView(), texture.getSampler());
		}
	}

	public record Drawn(Layer ground, Optional<Layer> canopy) {
	}

	private static final class Entry {
		private ForecastTile tile;
		private ViewPart.SettlementsPart settlements;
		private Paint paint;
		private CompletableFuture<Baked> baking;
		private DynamicTexture texture;
		private DynamicTexture canopy;

		private void close() {
			if (texture != null) {
				texture.close();
				texture = null;
			}
			if (canopy != null) {
				canopy.close();
				canopy = null;
			}
		}
	}

	private final Map<Detail, LinkedHashMap<Slot, Entry>> layers = new EnumMap<>(Detail.class);
	private CanopyBaker.Stamps stamps;
	private int uploadsLeft;

	public ForecastTextures() {
		for (Detail detail : Detail.values()) {
			layers.put(detail, new LinkedHashMap<>(16, 0.75f, true));
		}
	}

	public void beginFrame(Detail detail) {
		uploadsLeft = detail == Detail.NEAR ? NEAR_UPLOADS_PER_FRAME : FAR_UPLOADS_PER_FRAME;
		Iterator<Entry> oldest = layers.get(detail).values().iterator();
		int excess = layers.get(detail).size() - (detail == Detail.NEAR ? MAX_NEAR : MAX_FAR);
		for (int i = 0; i < excess; i++) {
			oldest.next().close();
			oldest.remove();
		}
	}

	public Optional<Drawn> get(ForecastTile tile, ViewPart.SettlementsPart settlements, Detail detail, int rotation) {
		Entry entry = layers.get(detail).computeIfAbsent(new Slot(tile.key(), rotation), ignored -> new Entry());
		upload(entry);
		if (entry.baking == null && (entry.tile != tile || entry.settlements != settlements)) {
			bakeIfChanged(entry, tile, settlements, detail, rotation);
		}
		return Optional.ofNullable(entry.texture)
			.map(texture -> new Drawn(Layer.of(texture), Optional.ofNullable(entry.canopy).map(Layer::of)));
	}

	private void bakeIfChanged(Entry entry, ForecastTile tile, ViewPart.SettlementsPart settlements,
			Detail detail, int rotation) {
		Paint paint = Paint.of(tile, settlements.rows(), detail);
		boolean changed = entry.tile != tile || !paint.equals(entry.paint);
		entry.tile = tile;
		entry.settlements = settlements;
		entry.paint = paint;
		if (changed) {
			CanopyBaker.Stamps trees = stamps();
			entry.baking = CompletableFuture.supplyAsync(
				() -> ForecastBaker.bake(tile, paint, detail, rotation, trees), Util.backgroundExecutor());
		}
	}

	private CanopyBaker.Stamps stamps() {
		if (stamps == null) {
			stamps = new CanopyBaker.Stamps(MapSpriteRegistry.treeStamp(false), MapSpriteRegistry.treeStamp(true));
		}
		return stamps;
	}

	private void upload(Entry entry) {
		if (entry.baking == null || !entry.baking.isDone() || uploadsLeft == 0) {
			return;
		}
		uploadsLeft--;
		Baked baked = entry.baking.join();
		entry.baking = null;
		entry.close();
		entry.texture = texture(baked.size(), baked.pixels());
		entry.canopy = baked.canopy().map(pixels -> texture(CanopyBaker.SIZE, pixels)).orElse(null);
	}

	private static DynamicTexture texture(int size, int[] pixels) {
		NativeImage image = new NativeImage(size, size, false);
		for (int y = 0; y < size; y++) {
			for (int x = 0; x < size; x++) {
				image.setPixel(x, y, pixels[y * size + x]);
			}
		}
		return new DynamicTexture(() -> "civilizations_map_forecast", image);
	}

	@Override
	public void close() {
		layers.values().forEach(layer -> {
			layer.values().forEach(Entry::close);
			layer.clear();
		});
	}
}
