package io.github.suhass3106.civilizations.sim.military.type;

import io.github.suhass3106.civilizations.sim.military.craft.HoverMovement;
import io.github.suhass3106.civilizations.sim.military.craft.HullMovement;
import io.github.suhass3106.civilizations.sim.military.craft.RailMovement;
import io.github.suhass3106.civilizations.sim.military.craft.TetherMovement;
import io.github.suhass3106.civilizations.sim.military.craft.TrackMovement;
import io.github.suhass3106.civilizations.sim.military.craft.WingMovement;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class Kinds<T> {
	public static final String TOWED = "wheel";
	public static final Kinds<MovementFactory> MOVEMENT = new Kinds<>();
	public static final Kinds<OrderKind> ORDER = new Kinds<>();
	public static final Kinds<Behaviour> BEHAVIOUR = new Kinds<>();
	public static final Kinds<BodyKind> BODY = new Kinds<>();

	static {
		MOVEMENT.register("foot", length -> (now, control, profile, ground) -> now);
		MOVEMENT.register("horse", length -> (now, control, profile, ground) -> now);
		MOVEMENT.register("track", length -> new TrackMovement());
		MOVEMENT.register(TOWED, length -> new TrackMovement());
		MOVEMENT.register("rail", RailMovement::new);
		MOVEMENT.register("wing", length -> new WingMovement());
		MOVEMENT.register("hover", length -> new HoverMovement());
		MOVEMENT.register("tether", length -> new TetherMovement());
		MOVEMENT.register("hull", length -> new HullMovement(length / 2));
		ORDER.register("stay", OrderKind.STAY);
		ORDER.register("go", OrderKind.GO);
		ORDER.register("fight", OrderKind.FIGHT);
		ORDER.register("accompany", OrderKind.ACCOMPANY);
		ORDER.register("work", OrderKind.WORK);
		BEHAVIOUR.register("soldier", Behaviour.OBEYS);
		BEHAVIOUR.register("crew", Behaviour.OBEYS);
		BODY.register("soldier", BodyKind.SOLDIER);
		BODY.register("craft", BodyKind.CRAFT);
		BODY.register("long_craft", BodyKind.LONG_CRAFT);
	}

	private final Map<String, T> byId = new ConcurrentHashMap<>();

	private Kinds() {
	}

	public void register(String id, T kind) {
		if (byId.putIfAbsent(id, kind) != null) {
			throw new IllegalArgumentException("already registered: " + id);
		}
	}

	public Optional<T> get(String id) {
		return Optional.ofNullable(byId.get(id));
	}
}
