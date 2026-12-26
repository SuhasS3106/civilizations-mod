package io.github.suhass3106.civilizations.sim.military.news;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.economy.Power;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.air.AirDrop;
import io.github.suhass3106.civilizations.sim.military.craft.SeaSight;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType.Domain;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

public final class Radar {
	public static final long LOOK_TICKS = 100;
	public static final long FORGET_TICKS = 600;
	private static final double DISH_HEIGHT = 20;
	private static final double SAMPLE_EVERY = 32;

	public record Circle(Vec3d centre, double radius) {
		boolean contains(Vec3d place) {
			return place.subtract(centre).horizontalLength() <= radius;
		}
	}

	public record Contact(Vec3d place, Domain domain) {
	}

	public record Track(int kingdomId, int craftId, Vec3d place, Domain domain, long seenTick) {
		private boolean isSameAs(Track other) {
			return kingdomId == other.kingdomId && craftId == other.craftId;
		}
	}

	private Radar() {
	}

	public static List<Circle> areas(CivWorldState state, int kingdomId) {
		return Kingdoms.byId(state, kingdomId).stream().flatMap(kingdom -> kingdom.villageIds.stream())
			.flatMap(id -> Villages.byId(state, id).stream()).flatMap(Radar::areas).toList();
	}

	private static Stream<Circle> areas(Village village) {
		return village.buildings.stream()
			.filter(building -> range(village, building) > 0 && Power.isOn(village, building))
			.map(building -> new Circle(new Vec3d(building.origin().x(), building.origin().y() + DISH_HEIGHT,
				building.origin().z()), range(village, building)));
	}

	private static double range(Village village, Building building) {
		return village.buildingEffects.getOrDefault(building.id(), Effects.NONE).works().radarRange();
	}

	public static void step(CivWorldState state, MilitaryCatalog catalog, Optional<AirDrop.Ground> ground, long tick) {
		state.military.radarTracks.removeIf(track -> tick - track.seenTick() > FORGET_TICKS);
		for (Kingdom kingdom : state.kingdoms) {
			List<Circle> areas = areas(state, kingdom.id);
			if (areas.isEmpty()) {
				continue;
			}
			for (Craft craft : state.military.crafts) {
				domain(state, catalog, kingdom.id, craft).filter(domain -> isSeen(areas, craft, domain, ground))
					.ifPresent(domain -> remember(state, new Track(kingdom.id, craft.id, craft.motion.position(), domain,
						tick)));
			}
		}
	}

	private static void remember(CivWorldState state, Track track) {
		state.military.radarTracks.removeIf(track::isSameAs);
		state.military.radarTracks.add(track);
	}

	private static Optional<Domain> domain(CivWorldState state, MilitaryCatalog catalog, int kingdomId, Craft craft) {
		if (craft.kingdomId == kingdomId || !Wars.atWar(state, kingdomId, craft.kingdomId)) {
			return Optional.empty();
		}
		return catalog.unit(craft.typeId).map(type -> type.domain()).filter(domain -> switch (domain) {
			case AIR -> craft.mission != null && craft.mission.manoeuvre().flies();
			case SEA -> SeaSight.sees(state, catalog, kingdomId, craft);
			case LAND -> false;
		});
	}

	private static boolean isSeen(List<Circle> areas, Craft craft, Domain domain, Optional<AirDrop.Ground> ground) {
		Vec3d place = craft.motion.position();
		return areas.stream().filter(area -> area.contains(place))
			.anyMatch(area -> domain != Domain.AIR || ground.isEmpty() || isFree(ground.get(), area.centre(), place));
	}

	private static boolean isFree(AirDrop.Ground ground, Vec3d from, Vec3d to) {
		Vec3d way = to.subtract(from);
		int samples = (int) Math.ceil(way.horizontalLength() / SAMPLE_EVERY);
		for (int i = 1; i < samples; i++) {
			Vec3d at = from.add(way.scale((double) i / samples));
			if (ground.dry(at.x(), at.z()).orElse(at.y()) > at.y()) {
				return false;
			}
		}
		return true;
	}

	public static List<Contact> contacts(CivWorldState state, int kingdomId) {
		return tracks(state, kingdomId).sorted(Comparator.comparingInt(Track::craftId))
			.map(track -> new Contact(track.place(), track.domain())).toList();
	}

	public static boolean isAContact(CivWorldState state, int kingdomId, int craftId) {
		return tracks(state, kingdomId).anyMatch(track -> track.craftId() == craftId);
	}

	public static Optional<Vec3d> nearestEnemyAircraft(CivWorldState state, int kingdomId, Vec3d from) {
		return tracks(state, kingdomId).filter(track -> track.domain() == Domain.AIR && isAnEnemy(state, kingdomId, track))
			.min(Comparator.comparingDouble((Track track) -> track.place().subtract(from).horizontalLength())
				.thenComparingInt(Track::craftId)).map(Track::place);
	}

	private static boolean isAnEnemy(CivWorldState state, int kingdomId, Track track) {
		return state.military.crafts.stream().anyMatch(craft -> craft.id == track.craftId()
			&& Wars.atWar(state, kingdomId, craft.kingdomId));
	}

	private static Stream<Track> tracks(CivWorldState state, int kingdomId) {
		Map<Integer, Track> newest = new HashMap<>();
		Stream.concat(Stream.of(kingdomId), DataLink.shared(state, kingdomId).stream())
			.flatMap(id -> state.military.radarTracks.stream().filter(track -> track.kingdomId() == id))
			.forEach(track -> newest.merge(track.craftId(), track, (a, b) -> b.seenTick() > a.seenTick() ? b : a));
		return newest.values().stream();
	}
}
