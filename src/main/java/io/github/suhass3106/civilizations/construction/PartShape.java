package io.github.suhass3106.civilizations.construction;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.block.MovingPart;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

public record PartShape(float scale, Vec3 offset, List<Cell> cut, List<Cell> added) {
	public static final PartShape EMPTY = new PartShape(1, Vec3.ZERO, List.of(), List.of());
	private static final String FOLDER = "/assets/" + CivilizationsMod.MOD_ID + "/moving_part/";
	private static final Map<MovingPart, PartShape> LOADED = new ConcurrentHashMap<>();

	public record Cell(BlockPos place, String block) {
	}

	public static PartShape of(MovingPart part) {
		return LOADED.computeIfAbsent(part, PartShape::load);
	}

	private static PartShape load(MovingPart part) {
		try (InputStream file = PartShape.class.getResourceAsStream(FOLDER + part.getSerializedName() + ".json")) {
			if (file == null) {
				return EMPTY;
			}
			Reader reader = new InputStreamReader(file, StandardCharsets.UTF_8);
			return read(JsonParser.parseReader(reader).getAsJsonObject());
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	public static PartShape read(JsonObject json) {
		JsonArray offset = json.getAsJsonArray("offset");
		JsonArray palette = json.getAsJsonArray("palette");
		return new PartShape(json.get("scale").getAsFloat(),
			new Vec3(offset.get(0).getAsDouble(), offset.get(1).getAsDouble(), offset.get(2).getAsDouble()),
			cells(json.getAsJsonArray("cut"), palette), cells(json.getAsJsonArray("added"), palette));
	}

	private static List<Cell> cells(JsonArray cells, JsonArray palette) {
		List<Cell> read = new ArrayList<>();
		for (JsonElement cell : cells) {
			JsonArray numbers = cell.getAsJsonArray();
			read.add(new Cell(new BlockPos(numbers.get(0).getAsInt(), numbers.get(1).getAsInt(), numbers.get(2).getAsInt()),
				palette.get(numbers.get(3).getAsInt()).getAsString()));
		}
		return List.copyOf(read);
	}

	public List<Cell> all() {
		List<Cell> all = new ArrayList<>(cut);
		all.addAll(added);
		return all;
	}
}
