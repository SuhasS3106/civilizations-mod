package io.github.suhass3106.civilizations.persist;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.military.MilitaryState;
import io.github.suhass3106.civilizations.sim.military.portal.PortalLink;
import io.github.suhass3106.civilizations.sim.military.portal.RoadSize;
import java.util.List;
import java.util.Map;

final class PortalCodecs {
	record Saved(List<PortalLink> links, List<PortalLink> retired, Map<Integer, Pos> ruined) {
		static final Saved NONE = new Saved(List.of(), List.of(), Map.of());

		static Saved of(MilitaryState military) {
			return new Saved(military.portalLinks, military.retiredPortalLinks, military.ruinedPortals);
		}

		void restore(MilitaryState military) {
			military.portalLinks.addAll(links);
			military.retiredPortalLinks.addAll(retired);
			military.ruinedPortals.putAll(ruined);
		}
	}

	private static final Codec<RoadSize> SIZE = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("width").forGetter(RoadSize::width),
		Codec.INT.fieldOf("length").forGetter(RoadSize::length),
		Codec.INT.fieldOf("height").forGetter(RoadSize::height)
	).apply(i, RoadSize::new));

	private static final Codec<PortalLink> LINK = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("id").forGetter(l -> l.id),
		Codec.INT.fieldOf("kingdom").forGetter(l -> l.kingdomId),
		Codec.INT.fieldOf("first_village").forGetter(l -> l.firstVillageId),
		Codec.INT.fieldOf("second_village").forGetter(l -> l.secondVillageId),
		StateCodecs.POS.fieldOf("first_portal").forGetter(l -> l.firstPortal),
		StateCodecs.POS.fieldOf("second_portal").forGetter(l -> l.secondPortal),
		SIZE.fieldOf("size").forGetter(l -> l.size),
		Limits.atLeastZero("finished_parts").optionalFieldOf("finished_parts", 0.0).forGetter(l -> l.finishedParts),
		Codec.INT.listOf().optionalFieldOf("laid", List.of()).forGetter(l -> List.copyOf(l.laid)),
		Codec.INT.listOf().optionalFieldOf("broken", List.of()).forGetter(l -> List.copyOf(l.broken))
	).apply(i, (id, kingdom, first, second, firstPortal, secondPortal, size, finishedParts, laid, broken) -> {
		PortalLink link = new PortalLink(id, kingdom, first, second, firstPortal, secondPortal, size);
		link.finishedParts = finishedParts;
		link.laid.addAll(laid);
		link.broken.addAll(broken);
		return link;
	}));

	static final Codec<Saved> SAVED = RecordCodecBuilder.create(i -> i.group(
		LINK.listOf().optionalFieldOf("links", List.of()).forGetter(Saved::links),
		LINK.listOf().optionalFieldOf("retired_links", List.of()).forGetter(Saved::retired),
		Codec.unboundedMap(ArmyLifeCodecs.NUMBER, StateCodecs.POS).optionalFieldOf("ruined", Map.of())
			.forGetter(Saved::ruined)
	).apply(i, Saved::new));

	private PortalCodecs() {
	}
}
