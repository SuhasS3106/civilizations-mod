package io.github.suhass3106.civilizations.client.theme;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.suhass3106.civilizations.CivilizationsMod;
import java.io.IOException;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class TopicIcons {
	private static final Logger LOGGER = LoggerFactory.getLogger(TopicIcons.class);
	private static final Identifier FILE = Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "topic_icons.json");

	private final Map<String, ItemStack> icons;

	private TopicIcons(Map<String, ItemStack> icons) {
		this.icons = icons;
	}

	public static TopicIcons load() {
		Map<String, ItemStack> icons = new HashMap<>();
		Minecraft.getInstance().getResourceManager().getResource(FILE).ifPresent(resource -> {
			try (Reader reader = resource.openAsReader()) {
				JsonObject file = JsonParser.parseReader(reader).getAsJsonObject();
				file.entrySet().forEach(e -> icons.put(e.getKey(),
					new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(e.getValue().getAsString())))));
			} catch (IOException e) {
				LOGGER.warn("Cannot read {}", FILE, e);
			}
		});
		return new TopicIcons(icons);
	}

	public ItemStack of(String topicId) {
		ItemStack icon = icons.getOrDefault(topicId, ItemStack.EMPTY);
		return icon.isEmpty() ? new ItemStack(Items.BOOK) : icon;
	}
}
