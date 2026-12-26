package io.github.suhass3106.civilizations.ui.view;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.news.DataLink;
import io.github.suhass3106.civilizations.sim.military.news.Radar;
import java.util.List;
import java.util.stream.Stream;

public final class RadarViews {
	private RadarViews() {
	}

	public static ViewPart.RadarPart radar(CivWorldState state, int kingdomId) {
		List<ViewPart.RadarArea> areas = Stream.concat(Stream.of(kingdomId),
				DataLink.shared(state, kingdomId).stream().sorted())
			.flatMap(id -> Radar.areas(state, id).stream())
			.map(area -> new ViewPart.RadarArea((int) area.centre().x(), (int) area.centre().z(), (int) area.radius()))
			.toList();
		List<ViewPart.ContactRow> contacts = Radar.contacts(state, kingdomId).stream()
			.map(contact -> new ViewPart.ContactRow((int) contact.place().x(), (int) contact.place().z(),
				contact.domain())).toList();
		return new ViewPart.RadarPart(areas, contacts);
	}
}
