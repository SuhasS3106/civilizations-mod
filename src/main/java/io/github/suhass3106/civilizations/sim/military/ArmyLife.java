package io.github.suhass3106.civilizations.sim.military;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.air.AirDrop;
import io.github.suhass3106.civilizations.sim.military.air.AirFire;
import io.github.suhass3106.civilizations.sim.military.air.KingAir;
import io.github.suhass3106.civilizations.sim.military.air.CarrierDeck;
import io.github.suhass3106.civilizations.sim.military.air.Missions;
import io.github.suhass3106.civilizations.sim.military.air.TetherFlight;
import io.github.suhass3106.civilizations.sim.military.siege.Minefields;
import io.github.suhass3106.civilizations.sim.military.siege.TrenchLine;
import io.github.suhass3106.civilizations.sim.military.battle.BattleRules;
import io.github.suhass3106.civilizations.sim.military.craft.CraftLife;
import io.github.suhass3106.civilizations.sim.military.march.Marches;
import io.github.suhass3106.civilizations.sim.military.march.Supply;
import io.github.suhass3106.civilizations.sim.military.siege.Bombardment;
import io.github.suhass3106.civilizations.sim.military.siege.Posts;
import io.github.suhass3106.civilizations.sim.military.siege.StructureHealth;
import io.github.suhass3106.civilizations.sim.military.tactic.Generals;
import io.github.suhass3106.civilizations.sim.military.tactic.Strategies;

public final class ArmyLife {
	private ArmyLife() {
	}

	public static void step(CivWorldState state, BattleRules rules, long tick, long ticks) {
		if (!state.military.armies.isEmpty()) {
			Marches.advance(state, rules.catalog(), ticks);
			Supply.step(state, rules.catalog(), ticks);
			Generals.step(state);
			Strategies.step(state, rules.catalog(), rules.strategies(), tick, ticks);
			Upgrades.step(state, rules.catalog(), ticks);
		}
		CraftLife.step(state, rules.catalog(), ticks);
		for (Craft craft : state.military.crafts) {
			rules.catalog().unit(craft.typeId)
				.filter(t -> CarrierDeck.aircraftCapacity(t) > 0 || CarrierDeck.helicopterCapacity(t) > 0)
				.ifPresent(t -> {
					CarrierDeck.sendHome(state, rules.catalog(), craft);
					CarrierDeck.moveWithCarrier(state, rules.catalog(), craft);
				});
		}
		if (!state.military.records.minefields.isEmpty()) {
			for (Army army : state.military.armies) {
				for (Squad squad : army.squads) {
					if (TrenchLine.isEngineer(rules.catalog(), squad) && !squad.members.isEmpty()) {
						Minefields.clear(state, rules.catalog(), army, squad, squad.members.getFirst().position);
					}
				}
			}
		}
		Riders.step(state, rules.catalog());
		KingAir.step(state, rules.catalog(), tick, ticks);
		TetherFlight.step(state, rules.catalog(), tick);
		Missions.step(state, rules.catalog(), ticks);
		AirFire.step(state, rules.catalog(), tick, ticks);
		AirDrop.step(state, tick, ticks);
	}

	public static void daily(CivWorldState state, BattleRules rules, long tick) {
		Pay.daily(state);
		Healing.daily(state);
		Horses.daily(state, rules.catalog());
		Rest.daily(state);
		Recruitment.daily(state, rules.catalog());
		CraftLife.daily(state, rules.catalog());
		Production.daily(state, rules.catalog());
		Bombardment.daily(state, rules.catalog());
		Posts.daily(state, rules.catalog());
		KingAir.daily(state, rules.catalog(), tick);
		StructureHealth.daily(state);
	}
}
