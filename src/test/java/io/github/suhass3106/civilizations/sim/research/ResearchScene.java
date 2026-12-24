package io.github.suhass3106.civilizations.sim.research;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.persist.TopicCodecs;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

public final class ResearchScene {
	private static final Path DIRECTORY = Path.of("src/main/resources/data/civilizations/civ_topic");
	private static final MilitaryCatalog CATALOG = TestCatalogs.withTestPack(error -> { });
	public static final List<Topic> TOPICS = read();
	public static final TopicTree TREE = new TopicTree(TOPICS, CATALOG::era);

	public final ArmyScene scene = new ArmyScene();
	public final CivWorldState state = scene.state;

	private static List<Topic> read() {
		List<Topic> topics = new ArrayList<>();
		try (Stream<Path> files = Files.list(DIRECTORY)) {
			for (Path file : files.sorted().toList()) {
				topics.addAll(TopicCodecs.ERA_FILE.parse(JsonOps.INSTANCE, JsonParser.parseString(Files.readString(file)))
					.getOrThrow());
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		return topics;
	}

	public Kingdom kingdom(String name) {
		Kingdom kingdom = scene.kingdom(name, 10);
		Village capital = scene.capital(kingdom);
		capital.treasury.deposit(100_000);
		capital.stockpile.setCapacity(1_000_000);
		capital.stockpile.add(Goods.WOOD, 100_000);
		capital.stockpile.add(Goods.METAL, 100_000);
		return kingdom;
	}

	public Kingdom learned(String name) {
		Kingdom kingdom = kingdom(name);
		build(kingdom, Knowledge.LIBRARY, 3);
		for (int i = 0; i < 6; i++) {
			build(kingdom, "test:building_" + i, 3);
		}
		return kingdom;
	}

	public Building build(Kingdom kingdom, String definitionId, int level) {
		Village capital = scene.capital(kingdom);
		Building building = new Building(capital.newId(), definitionId, level, new Pos(0, 64, 0), 0, Set.of(), 0, 0);
		capital.buildings.add(building);
		return building;
	}

	public void keyBuildings(Kingdom kingdom) {
		build(kingdom, "civilizations:army_camp", 2);
		build(kingdom, "civilizations:refinery", 2);
		build(kingdom, "civilizations:gunpowder_factory", 1);
	}

	public ResearchState research(Kingdom kingdom) {
		return state.military.research.computeIfAbsent(kingdom.id, id -> new ResearchState());
	}

	public void finishMedieval(Kingdom kingdom) {
		TOPICS.stream().filter(t -> t.era().equals("medieval") && !t.last())
			.forEach(t -> research(kingdom).finished.add(t.id()));
	}

	static Topic topic(String id) {
		return TREE.topic(id).orElseThrow();
	}
}
