package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.growth.FullTowns;
import io.github.suhass3106.civilizations.sim.growth.Need;
import io.github.suhass3106.civilizations.sim.growth.OutpostNeeds;
import io.github.suhass3106.civilizations.sim.military.Recruitment;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.research.Knowledge;
import io.github.suhass3106.civilizations.sim.research.Research;
import io.github.suhass3106.civilizations.sim.research.Topic;
import io.github.suhass3106.civilizations.sim.research.TopicTree;
import io.github.suhass3106.civilizations.sim.world.DepositLand;
import io.github.suhass3106.civilizations.sim.world.Deposits.Kind;
import io.github.suhass3106.civilizations.sim.world.ResourceLands.Resource;
import io.github.suhass3106.civilizations.sim.world.StarFort;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

public final class KingBuildings {
	private static final Set<String> NAVAL_BUILDINGS = Set.of("civilizations:dock", "civilizations:shipyard", "civilizations:coast_battery");
	private static final String PORTAL_BUILDING = "civilizations:portal_building";
	private static final Map<Need, String> BUILDING_OF = Map.of(Need.KNOWLEDGE, Knowledge.LIBRARY, Need.SOLDIERS,
		Building.ARMY_CAMP, Need.HORSES, Building.STABLE, Need.SIEGE, Building.SIEGE_WORKSHOP);
	private static final Set<String> ONLY_IN_THE_CAPITAL = Set.of(Building.ARMY_CAMP, Building.STABLE,
		Building.SIEGE_WORKSHOP, PORTAL_BUILDING);
	public static final double PORTAL_DISTANCE = 1000;

	private static boolean wantsPortal(CivWorldState state, Kingdom kingdom, Village capital) {
		if (capital.id != kingdom.capitalId) {
			return false;
		}
		boolean farOwn = kingdom.villageIds.stream()
			.filter(id -> id != capital.id)
			.flatMap(id -> Villages.byId(state, id).stream())
			.anyMatch(v -> v.centre.horizontalDistance(capital.centre) > PORTAL_DISTANCE);
		if (farOwn) {
			return true;
		}
		return state.kingdoms.stream()
			.filter(other -> other.id != kingdom.id && Relations.state(kingdom, other) == RelationState.ALLIANCE)
			.flatMap(ally -> ally.villageIds.stream())
			.flatMap(id -> Villages.byId(state, id).stream())
			.anyMatch(v -> v.centre.horizontalDistance(capital.centre) > PORTAL_DISTANCE);
	}

	private static boolean isNavalBuilding(String building) {
		return NAVAL_BUILDINGS.contains(building);
	}

	private KingBuildings() {
	}

	static Optional<KingOrder> order(CivWorldState state, Kingdom kingdom, TopicTree topics, long day) {
		return Villages.byId(state, kingdom.capitalId).flatMap(capital -> {
			List<String> wanted = wantedBuildings(state, kingdom, capital, topics).stream()
				.filter(building -> place(state, kingdom, capital, building, day).isPresent()).toList();
			List<Need> wishes = wishes(state, kingdom, capital, topics).stream()
				.filter(wish -> wish == Need.WANTED_BUILDING ? !wanted.isEmpty()
					: place(state, kingdom, capital, BUILDING_OF.get(wish), day).isPresent()).toList();
			int turn = Math.floorMod(day - 1, wishes.size() + 1);
			boolean turnOfTheTown = turn == wishes.size();
			if (turnOfTheTown) {
				return Optional.empty();
			}
			Need wish = wishes.get(turn);
			String building = wish == Need.WANTED_BUILDING
				? wanted.get(Math.floorMod((day - 1) / (wishes.size() + 1), wanted.size())) : BUILDING_OF.get(wish);
			return place(state, kingdom, capital, building, day).map(town -> wish == Need.WANTED_BUILDING
				? new KingOrder.AskFor(town.id, wish, building) : new KingOrder.AskFor(town.id, wish));
		});
	}

	private static Optional<Village> place(CivWorldState state, Kingdom kingdom, Village capital, String building,
			long day) {
		if (ONLY_IN_THE_CAPITAL.contains(building) || StarFort.isPart(building)) {
			return Optional.of(capital).filter(town -> FullTowns.canTry(town, building, day));
		}
		return KingSupply.towns(state, kingdom).stream()
			.filter(town -> FullTowns.canTry(town, building, day))
			.min(Comparator.comparingInt((Village town) -> -level(town, building))
				.thenComparing(town -> town.id != capital.id));
	}

	static List<String> wantedBuildings(CivWorldState state, Kingdom kingdom, Village capital, TopicTree topics) {
		Set<String> finished = Research.finished(state, kingdom.id);
		List<Village> towns = KingSupply.towns(state, kingdom);
		List<String> wanted = new ArrayList<>();
		keyBuildings(kingdom, topics, finished).forEach((building, level) -> {
			if (!OutpostNeeds.isCamp(building) && Knowledge.level(state, kingdom, building) < level) {
				wanted.add(building);
			}
		});
		higherLibrary(state, kingdom, capital, topics, finished).ifPresent(wanted::add);
		topics.all().stream().filter(topic -> finished.contains(topic.id()))
			.flatMap(topic -> Stream.concat(topic.kingBuilds().stream(), answers(state, kingdom, topic)))
			.filter(building -> !wanted.contains(building))
			.filter(building -> towns.stream().noneMatch(town -> has(town, building)))
			.filter(building -> !isNavalBuilding(building) || has(capital, "civilizations:army_camp"))
			.filter(building -> !PORTAL_BUILDING.equals(building) || wantsPortal(state, kingdom, capital))
			.forEach(wanted::add);
		wanted.removeIf(building -> towns.stream().anyMatch(town -> builds(town, building)));
		return wanted;
	}

	public static boolean wantsADeposit(CivWorldState state, Kingdom kingdom, TopicTree topics, Kind kind) {
		Resource resource = DepositLand.resource(kind);
		return keyBuildings(kingdom, topics, Research.finished(state, kingdom.id))
			.containsKey(OutpostNeeds.campFor(resource)) && kingdom.villageIds.stream()
				.flatMap(id -> Villages.byId(state, id).stream()).noneMatch(village -> village.resource == resource);
	}

	private static Optional<String> higherLibrary(CivWorldState state, Kingdom kingdom, Village capital, TopicTree topics,
			Set<String> finished) {
		int level = Knowledge.libraryLevel(state, kingdom);
		if (level < Knowledge.HIGHEST_LIBRARY) {
			return Optional.empty();
		}
		return topics.all().stream()
			.filter(topic -> !finished.contains(topic.id()) && topics.hasEra(kingdom, topic) && topic.libraryLevel() > level)
			.map(topic -> Knowledge.ladderBuilding(topic.libraryLevel())).findFirst();
	}

	private static Stream<String> answers(CivWorldState state, Kingdom kingdom, Topic topic) {
		return topic.kingAnswers().entrySet().stream()
			.filter(answer -> anEnemyKnows(state, kingdom, answer.getValue())).map(Map.Entry::getKey);
	}

	private static boolean anEnemyKnows(CivWorldState state, Kingdom kingdom, String topic) {
		return state.kingdoms.stream()
			.filter(other -> other.id != kingdom.id && (Wars.atWar(state, kingdom.id, other.id)
				|| Relations.state(kingdom, other) == RelationState.HOSTILE))
			.anyMatch(other -> Research.finished(state, other.id).contains(topic));
	}

	private static Map<String, Integer> keyBuildings(Kingdom kingdom, TopicTree topics, Set<String> finished) {
		List<Topic> open = topics.all().stream()
			.filter(topic -> !finished.contains(topic.id()) && topics.hasEra(kingdom, topic)).toList();
		return open.size() == 1 && open.getFirst().last() ? open.getFirst().buildings() : Map.of();
	}

	private static int level(Village capital, String definitionId) {
		return capital.buildings.stream().filter(building -> building.definitionId().equals(definitionId))
			.mapToInt(Building::level).max().orElse(0);
	}

	private static List<Need> wishes(CivWorldState state, Kingdom kingdom, Village capital, TopicTree topics) {
		List<Need> wishes = new ArrayList<>();
		boolean buildsALibrary = KingSupply.towns(state, kingdom).stream().anyMatch(town -> builds(town, Knowledge.LIBRARY));
		if (wantsALibrary(state, kingdom, topics) && !buildsALibrary) {
			wishes.add(Need.KNOWLEDGE);
		}
		if (wantsACamp(state, kingdom, capital) && !builds(capital, Building.ARMY_CAMP)) {
			wishes.add(Need.SOLDIERS);
		}
		if (wantsUnlocked(state, kingdom, capital, topics, Building.STABLE)) {
			wishes.add(Need.HORSES);
		}
		if (wantsUnlocked(state, kingdom, capital, topics, Building.SIEGE_WORKSHOP)) {
			wishes.add(Need.SIEGE);
		}
		if (!wantedBuildings(state, kingdom, capital, topics).isEmpty()) {
			wishes.add(Need.WANTED_BUILDING);
		}
		return wishes;
	}

	private static boolean wantsALibrary(CivWorldState state, Kingdom kingdom, TopicTree topics) {
		int level = Knowledge.libraryLevel(state, kingdom);
		if (level == 0) {
			return !topics.all().isEmpty();
		}
		if (level >= Knowledge.HIGHEST_LIBRARY) {
			return false;
		}
		Set<String> finished = Research.finished(state, kingdom.id);
		List<Topic> open = topics.all().stream()
			.filter(topic -> !finished.contains(topic.id()) && topics.hasEra(kingdom, topic)).toList();
		return !open.isEmpty() && open.stream().allMatch(topic -> topic.libraryLevel() > level);
	}

	private static boolean wantsACamp(CivWorldState state, Kingdom kingdom, Village capital) {
		if (!has(capital, Building.ARMY_CAMP)) {
			return true;
		}
		int places = Recruitment.places(capital, Building.ARMY_CAMP);
		return kingdom.personality != Personality.TRADER && places > 0
			&& Recruitment.soldiers(state, kingdom) >= places && Recruitment.largestArmy(state, kingdom) > places;
	}

	private static boolean wantsUnlocked(CivWorldState state, Kingdom kingdom, Village capital, TopicTree topics,
			String building) {
		return !has(capital, building) && !builds(capital, building)
			&& topics.all().stream().anyMatch(topic -> topic.unlocks().contains(building))
			&& !Recruitment.isLocked(state, topics, kingdom.id, building);
	}

	private static boolean has(Village capital, String definitionId) {
		return capital.buildings.stream().anyMatch(building -> building.definitionId().equals(definitionId));
	}

	private static boolean builds(Village capital, String definitionId) {
		return capital.constructionQueue.stream()
			.anyMatch(job -> job.target != null && job.target.definitionId().equals(definitionId));
	}
}
