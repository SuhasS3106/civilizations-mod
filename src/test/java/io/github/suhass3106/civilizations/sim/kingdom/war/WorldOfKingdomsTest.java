package io.github.suhass3106.civilizations.sim.kingdom.war;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.KingdomSettings;
import io.github.suhass3106.civilizations.sim.kingdom.Relations;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.War;
import io.github.suhass3106.civilizations.sim.military.air.Mission;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.battle.BattleScene;
import io.github.suhass3106.civilizations.sim.military.battle.FarBattle;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class WorldOfKingdomsTest {
	private static final int KINGDOMS = 20;
	private static final int DAYS = 200;
	private static final int LONGEST_WAR = 100;
	private static final long DAY = 24_000;
	private static final String RIFLEMAN = "civilizations:rifleman";

	private final ArmyScene scene = new ArmyScene();
	private final CivWorldState state = scene.state;

	private Kingdom kingdom(int number) {
		Kingdom kingdom = scene.kingdom("Kingdom " + number, 60);
		boolean isModern = number % 4 == 3;
		kingdom.era = isModern ? "modern" : "machine";
		Village capital = scene.capital(kingdom);
		KingDomainsTest.airfield(capital);
		capital.food = 60_000;
		capital.treasury.deposit(20_000);
		army(kingdom, isModern ? "civilizations:mechanised_infantry" : RIFLEMAN, number % 2 == 1 ? 3 : 1);
		if (number % 8 == 1) {
			army(kingdom, "civilizations:paratrooper", 1);
			for (String unit : List.of("fighter", "fighter", "bomber", "transport_plane")) {
				craft(kingdom, "civilizations:" + unit);
			}
		}
		return kingdom;
	}

	private void army(Kingdom kingdom, String unit, int squads) {
		Village capital = scene.capital(kingdom);
		Army army = Armies.create(state, kingdom.id, kingdom.name);
		army.homeVillageId = capital.id;
		for (int i = 0; i < squads; i++) {
			Squad squad = Armies.addSquad(state, army, unit, TownHallClock.hallPlace(capital));
			for (Citizen citizen : capital.citizens.stream().filter(Citizen::civilianAdult)
					.filter(citizen -> citizen.job != Job.STAFF).limit(12).toList()) {
				Soldier soldier = Armies.enlist(state, squad.id, new SoldierId(capital.id, citizen.id), unit).orElseThrow();
				soldier.position = TownHallClock.hallPlace(capital);
				soldier.ammunition = 200;
			}
		}
	}

	private void craft(Kingdom kingdom, String unit) {
		Craft craft = new Craft(state.military.newId(), unit, unit, kingdom.id,
			CraftMotion.at(TownHallClock.hallPlace(scene.capital(kingdom)), 0));
		craft.homeVillageId = kingdom.capitalId;
		state.military.crafts.add(craft);
	}

	@Test
	void worldOf20KingdomsRuns200Days() {
		List<Kingdom> kingdoms = IntStream.range(0, KINGDOMS).mapToObj(this::kingdom).toList();
		for (int i = 0; i + 1 < KINGDOMS; i++) {
			Relations.event(kingdoms.get(i), kingdoms.get(i + 1).id, "attack", 3 * WarReason.REVENGE_AT);
			Relations.event(kingdoms.get(i + 1), kingdoms.get(i).id, "attack", 3 * WarReason.REVENGE_AT);
		}
		Simulation simulation = new Simulation(SimConfig.defaults(), RailSettings.defaults(), KingdomSettings.defaults(),
			() -> BattleScene.RULES);
		simulation.setRoutePlanner(new KingDomainsTest.LandAndSea());
		Map<Integer, Integer> daysOfWar = new HashMap<>();
		Set<Integer> now = new HashSet<>();
		Set<Mission.Kind> missions = EnumSet.noneOf(Mission.Kind.class);
		int battles = 0;
		for (int day = 1; day <= DAYS; day++) {
			for (long sub = (day - 1) * DAY + 1200; sub <= day * DAY; sub += 1200) {
				simulation.advance(state, sub);
				for (Battle battle : state.military.battles) {
					assertTrue(state.lastTick - battle.lastHurtTick < FarBattle.STALEMATE_TICKS,
						"battle " + battle.id + " open without a hit for " + (state.lastTick - battle.lastHurtTick));
				}
			}
			now.clear();
			state.military.wars.stream().map((War war) -> war.id).forEach(now::add);
			now.forEach(war -> daysOfWar.merge(war, 1, Integer::sum));
			battles += state.military.battles.size();
			state.military.crafts.stream().filter(craft -> craft.mission != null)
				.forEach(craft -> missions.add(craft.mission.kind()));
		}
		System.out.println("Wars " + daysOfWar + ", still open " + now + ", battle days " + battles + ", missions " + missions
			+ ", crafts " + state.military.crafts.size() + ", kingdoms "
			+ state.kingdoms.size() + ", soldiers " + state.military.armies.stream()
				.flatMap(army -> army.squads.stream()).mapToInt(squad -> squad.members.size()).sum());
		assertTrue(missions.contains(Mission.Kind.PATROL) && missions.contains(Mission.Kind.STRIKE), "missions " + missions);
		assertFalse(daysOfWar.isEmpty(), "no war started");
		assertTrue(daysOfWar.size() > now.size(), "no war ended");
		assertTrue(daysOfWar.values().stream().allMatch(days -> days <= LONGEST_WAR), "a war does not end: " + daysOfWar);
	}
}
