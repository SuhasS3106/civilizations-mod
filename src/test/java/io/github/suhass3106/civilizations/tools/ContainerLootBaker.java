package io.github.suhass3106.civilizations.tools;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public final class ContainerLootBaker {
	static final int MOST_USUAL_STACKS = 6;
	private static final String ENCHANTED = "enchanted";
	private static final Pattern TEMPLATE = Pattern.compile("([a-z_]+)[\\\\/]level_(\\d+)(_[a-z])?\\.txt");
	private static final Pattern STORAGE = Pattern.compile("(?m)^key \\S minecraft:(chest|barrel)\\b");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

	record Entry(String item, int least, int most, int weight, String extra) {
	}

	static final class Loot {
		int fewestStacks;
		int mostStacks;
		double rareChance;
		double gunChance;
		final List<Entry> usual = new ArrayList<>();
		final List<Entry> rare = new ArrayList<>();
		final List<Entry> guns = new ArrayList<>();
	}

	private ContainerLootBaker() {
	}

	public static void main(String[] args) throws IOException {
		Path target = Path.of(args[2]);
		for (Map.Entry<Path, String> file : files(Path.of(args[0]), Path.of(args[1])).entrySet()) {
			Path path = target.resolve(file.getKey());
			Files.createDirectories(path.getParent());
			Files.writeString(path, file.getValue());
		}
	}

	static Map<Path, String> files(Path source, Path templates) throws IOException {
		Map<String, Loot> lists = read(Files.readAllLines(source));
		Map<Path, String> files = new TreeMap<>();
		levelsWithStorage(templates).forEach((building, levels) -> {
			Loot loot = lists.get(building);
			if (loot == null) {
				throw new IllegalStateException("no loot for " + building);
			}
			levels.forEach(level -> files.put(Path.of(building, "level_" + level + ".json"), json(loot, level)));
		});
		return files;
	}

	static Map<String, List<Integer>> levelsWithStorage(Path templates) throws IOException {
		Map<String, List<Integer>> levels = new TreeMap<>();
		try (Stream<Path> paths = Files.walk(templates)) {
			for (Path path : paths.sorted().toList()) {
				Matcher name = TEMPLATE.matcher(templates.relativize(path).toString());
				if (name.matches() && STORAGE.matcher(Files.readString(path)).find()) {
					List<Integer> found = levels.computeIfAbsent(name.group(1), each -> new ArrayList<>());
					int level = Integer.parseInt(name.group(2));
					if (!found.contains(level)) {
						found.add(level);
					}
				}
			}
		}
		return levels;
	}

	static Map<String, Loot> read(List<String> lines) {
		Map<String, Loot> lists = new HashMap<>();
		Loot loot = new Loot();
		for (String line : lines) {
			String[] words = line.trim().split(" ");
			switch (words[0]) {
				case "" -> { }
				case "building" -> {
					loot = new Loot();
					for (int i = 1; i < words.length; i++) {
						lists.put(words[i], loot);
					}
				}
				case "stacks" -> {
					loot.fewestStacks = Integer.parseInt(words[1]);
					loot.mostStacks = Integer.parseInt(words[2]);
				}
				case "chance" -> loot.rareChance = Double.parseDouble(words[1]) / 100;
				case "finished" -> loot.gunChance = Double.parseDouble(words[1]) / 100;
				case "usual" -> loot.usual.add(entry(words));
				case "rare" -> loot.rare.add(entry(words));
				case "gun" -> loot.guns.add(entry(words));
				default -> throw new IllegalArgumentException("unknown line: " + line);
			}
		}
		return lists;
	}

	private static Entry entry(String[] words) {
		return new Entry(words[1], Integer.parseInt(words[2]), Integer.parseInt(words[3]), Integer.parseInt(words[4]),
			words.length > 5 ? words[5] : "");
	}

	private static String json(Loot loot, int level) {
		JsonArray pools = new JsonArray();
		pools.add(pool(uniform(loot.fewestStacks, Math.min(MOST_USUAL_STACKS, loot.mostStacks + level - 1)), loot.usual));
		addChancePool(pools, loot.rareChance, level, loot.rare);
		addChancePool(pools, loot.gunChance, level, loot.guns);
		JsonObject table = new JsonObject();
		table.addProperty("type", "minecraft:chest");
		table.add("pools", pools);
		return GSON.toJson(table) + "\n";
	}

	private static void addChancePool(JsonArray pools, double chance, int level, List<Entry> entries) {
		if (entries.isEmpty()) {
			return;
		}
		JsonObject condition = new JsonObject();
		condition.addProperty("condition", "minecraft:random_chance");
		condition.addProperty("chance", Math.round(Math.min(1, chance * (1 + (level - 1) / 2.0)) * 1000) / 1000.0);
		JsonArray conditions = new JsonArray();
		conditions.add(condition);
		JsonObject pool = pool(uniform(1, 1), entries);
		pool.add("conditions", conditions);
		pools.add(pool);
	}

	private static JsonObject pool(JsonObject rolls, List<Entry> loot) {
		JsonArray entries = new JsonArray();
		loot.forEach(each -> entries.add(json(each)));
		JsonObject pool = new JsonObject();
		pool.add("rolls", rolls);
		pool.add("entries", entries);
		return pool;
	}

	private static JsonObject json(Entry entry) {
		JsonArray functions = new JsonArray();
		if (entry.most() > 1) {
			JsonObject count = function("minecraft:set_count");
			count.add("count", uniform(entry.least(), entry.most()));
			functions.add(count);
		}
		if (entry.extra().equals(ENCHANTED)) {
			JsonObject enchant = function("minecraft:enchant_with_levels");
			enchant.addProperty("levels", 15);
			enchant.addProperty("options", "#minecraft:on_random_loot");
			functions.add(enchant);
		} else if (!entry.extra().isEmpty()) {
			JsonObject potion = function("minecraft:set_potion");
			potion.addProperty("id", entry.extra());
			functions.add(potion);
		}
		JsonObject item = new JsonObject();
		item.addProperty("type", "minecraft:item");
		item.addProperty("name", entry.item());
		item.addProperty("weight", entry.weight());
		if (!functions.isEmpty()) {
			item.add("functions", functions);
		}
		return item;
	}

	private static JsonObject function(String id) {
		JsonObject function = new JsonObject();
		function.addProperty("function", id);
		return function;
	}

	private static JsonObject uniform(int least, int most) {
		JsonObject number = new JsonObject();
		number.addProperty("type", "minecraft:uniform");
		number.addProperty("min", least);
		number.addProperty("max", most);
		return number;
	}
}
