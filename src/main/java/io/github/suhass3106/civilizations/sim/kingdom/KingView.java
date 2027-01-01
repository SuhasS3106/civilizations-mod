package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import io.github.suhass3106.civilizations.sim.research.TopicTree;
import java.util.Optional;

public record KingView(Optional<Pos> flagSpot, SimConfig config, TopicTree topics, Optional<Pos> baseSpot,
		RailSettings rail) {
	public KingView(Optional<Pos> flagSpot, SimConfig config, TopicTree topics) {
		this(flagSpot, config, topics, Optional.empty(), RailSettings.defaults());
	}

	public KingView(Optional<Pos> flagSpot, SimConfig config) {
		this(flagSpot, config, TopicTree.EMPTY);
	}
}
