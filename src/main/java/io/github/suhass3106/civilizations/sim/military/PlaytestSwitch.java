package io.github.suhass3106.civilizations.sim.military;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import java.util.List;
import java.util.Locale;

public enum PlaytestSwitch {
	PLAYER_COMBAT("hero", "counter"),
	LONE_CAPTURE("off", "on"),
	SOLDIER_BRAIN("rules", "networks"),
	NPC_PORTALS("ruined", "building");

	private final List<String> choices;

	PlaytestSwitch(String... choices) {
		this.choices = List.of(choices);
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public List<String> choices() {
		return choices;
	}

	public String value(CivWorldState state) {
		String saved = state.military.switches.get(id());
		return saved != null && choices.contains(saved) ? saved : choices.getFirst();
	}

	public void set(CivWorldState state, String choice) {
		if (!choices.contains(choice)) {
			throw new IllegalArgumentException(id() + " cannot be " + choice);
		}
		state.military.switches.put(id(), choice);
	}
}
