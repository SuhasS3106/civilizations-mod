package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Production;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.CraftShape;
import io.github.suhass3106.civilizations.sim.military.craft.RailMovement;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.train.CraftSections;
import io.github.suhass3106.civilizations.sim.rail.train.CraftSections.Place;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

final class RailCrafts {
	private final Map<Integer, Place> places = new HashMap<>();

	List<Place> places() {
		return List.copyOf(places.values());
	}

	void tick(CivServer civ, Map<Integer, CraftBody> bodies, boolean alsoWithoutABody) {
		RailNetwork network = civ.state().rail;
		Map<Integer, CraftShape> trains = shapes(civ);
		places.keySet().retainAll(trains.keySet());
		CraftSections.retain(network, trains.keySet());
		for (Craft craft : civ.state().military.crafts) {
			Optional<CraftBody> body = Optional.ofNullable(bodies.get(craft.id)).filter(found -> !found.isRemoved());
			if (!trains.containsKey(craft.id) || body.isEmpty() && !alsoWithoutABody) {
				continue;
			}
			CraftMotion motion = body.map(CraftBody::motion).orElse(craft.motion);
			Place place = RailMovement.place(motion, trains.get(craft.id));
			places.put(craft.id, place);
			CraftSections.Red red = CraftSections.update(network, craft.id, place);
			body.ifPresent(found -> found.showSignals(red));
		}
	}

	private static Map<Integer, CraftShape> shapes(CivServer civ) {
		return civ.state().military.crafts.stream()
			.filter(craft -> !craft.stowed && !craft.motion.position().equals(Vec3d.ZERO))
			.flatMap(craft -> CivilizationsMod.MILITARY.catalog().unit(craft.typeId).filter(Production::needsRails)
				.map(type -> Map.entry(craft.id, CraftShape.of(type))).stream())
			.collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
	}
}
