package io.github.suhass3106.civilizations.sim.military.news;

import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.march.March;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.Optional;

public record Message(int id, int kingdomId, int battleId, String event, List<String> words, Optional<Report> report,
		Optional<SoldierId> carrier, March march, long sentTick, long travelTicks, boolean lost, boolean secondTry) {
	public Message {
		words = List.copyOf(words);
	}

	public Vec3d place() {
		return march.place(march.done());
	}

	Message on(March newMarch) {
		return new Message(id, kingdomId, battleId, event, words, report, carrier, newMarch, sentTick, travelTicks, lost, secondTry);
	}

	Message asLost() {
		return new Message(id, kingdomId, battleId, event, words, report, carrier, march, sentTick, travelTicks, true, secondTry);
	}
}
