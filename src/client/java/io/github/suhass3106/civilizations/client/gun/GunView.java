package io.github.suhass3106.civilizations.client.gun;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.military.gun.GunItem;
import io.github.suhass3106.civilizations.military.gun.GunParts;
import java.io.IOException;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public record GunView(Vec3 muzzle, double ironSight, double ringSight, double pull) {
	private static final Logger LOGGER = LoggerFactory.getLogger(GunView.class);
	private static final Identifier FILE = Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "gun_views.json");
	private static final GunView USUAL = new GunView(new Vec3(0.404, -0.3, -1.808), -0.25, -0.25, 0.1);
	private static final String SIGHT_SLOT = "sight";

	private static Map<String, GunView> views;

	public static GunView of(ItemStack stack) {
		if (views == null) {
			views = load();
		}
		return stack.getItem() instanceof GunItem gun
			? views.getOrDefault(Identifier.parse(gun.weaponId()).getPath(), USUAL) : USUAL;
	}

	public static Map<String, GunView> read(JsonObject file) {
		Map<String, GunView> read = new HashMap<>();
		file.entrySet().forEach(entry -> read.put(entry.getKey(), view(entry.getValue().getAsJsonObject())));
		return read;
	}

	private static GunView view(JsonObject json) {
		JsonArray muzzle = json.getAsJsonArray("muzzle");
		double iron = json.get("iron").getAsDouble();
		return new GunView(
			new Vec3(muzzle.get(0).getAsDouble(), muzzle.get(1).getAsDouble(), muzzle.get(2).getAsDouble()),
			iron, json.has("ring") ? json.get("ring").getAsDouble() : iron, json.get("pull").getAsDouble());
	}

	private static Map<String, GunView> load() {
		return Minecraft.getInstance().getResourceManager().getResource(FILE).map(resource -> {
			try (Reader reader = resource.openAsReader()) {
				return read(JsonParser.parseReader(reader).getAsJsonObject());
			} catch (IOException e) {
				LOGGER.warn("Cannot read {}", FILE, e);
				return Map.<String, GunView>of();
			}
		}).orElse(Map.of());
	}

	public Vec3 toEye(ItemStack stack) {
		boolean ring = GunParts.build(stack).filter(build -> build.attachments().containsKey(SIGHT_SLOT)).isPresent();
		return new Vec3(-muzzle.x, -(ring ? ringSight : ironSight), pull);
	}
}
