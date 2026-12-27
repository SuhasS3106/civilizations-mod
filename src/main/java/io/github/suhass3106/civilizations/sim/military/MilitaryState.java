package io.github.suhass3106.civilizations.sim.military;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords;
import io.github.suhass3106.civilizations.sim.military.brain.BrainLevel;
import io.github.suhass3106.civilizations.sim.military.gun.GunsmithWork;
import io.github.suhass3106.civilizations.sim.military.news.Message;
import io.github.suhass3106.civilizations.sim.military.news.Radar;
import io.github.suhass3106.civilizations.sim.military.news.Report;
import io.github.suhass3106.civilizations.sim.military.portal.PortalLink;
import io.github.suhass3106.civilizations.sim.research.ResearchState;
import io.github.suhass3106.civilizations.sim.show.TownEvents;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

public final class MilitaryState {
	public int lastId;
	public final List<Army> armies = new ArrayList<>();
	public final List<Craft> crafts = new ArrayList<>();
	public final List<Battle> battles = new ArrayList<>();
	public final List<War> wars = new ArrayList<>();
	public final List<Appointment> appointments = new ArrayList<>();
	public final Map<String, String> switches = new TreeMap<>();
	public final Map<Integer, ResearchState> research = new TreeMap<>();
	public final Set<Integer> captured = new TreeSet<>();
	public final Set<Integer> alarms = new TreeSet<>();
	public final Map<SoldierId, GunsmithWork> gunsmiths = new TreeMap<>(
		Comparator.comparingInt(SoldierId::villageId).thenComparingInt(SoldierId::citizenId));
	public final Map<Integer, WarChest> chests = new TreeMap<>();
	public final List<Training> training = new ArrayList<>();
	public final List<Message> messages = new ArrayList<>();
	public final Map<Integer, Report> reports = new TreeMap<>();
	public final List<PortalLink> portalLinks = new ArrayList<>();
	public final List<PortalLink> retiredPortalLinks = new ArrayList<>();
	public final Map<Integer, Pos> ruinedPortals = new TreeMap<>();
	public final List<Radar.Track> radarTracks = new ArrayList<>();
	public WarRecords records = new WarRecords();
	public boolean storm;
	public final TownEvents townEvents = new TownEvents();
	public final Map<Integer, Optional<BrainLevel>> brainsForTests = new TreeMap<>();
	public final List<Integer> armiesOfTheLastTest = new ArrayList<>();

	public int newId() {
		return ++lastId;
	}

	public MilitaryState copy() {
		MilitaryState m = new MilitaryState();
		m.lastId = lastId;
		armies.forEach(a -> m.armies.add(a.copy()));
		crafts.forEach(c -> m.crafts.add(c.copy()));
		battles.forEach(b -> m.battles.add(b.copy()));
		wars.forEach(w -> m.wars.add(w.copy()));
		m.appointments.addAll(appointments);
		m.switches.putAll(switches);
		research.forEach((id, r) -> m.research.put(id, r.copy()));
		m.captured.addAll(captured);
		m.alarms.addAll(alarms);
		m.gunsmiths.putAll(gunsmiths);
		m.chests.putAll(chests);
		m.training.addAll(training);
		m.messages.addAll(messages);
		m.reports.putAll(reports);
		portalLinks.forEach(link -> m.portalLinks.add(link.copy()));
		retiredPortalLinks.forEach(link -> m.retiredPortalLinks.add(link.copy()));
		m.ruinedPortals.putAll(ruinedPortals);
		m.radarTracks.addAll(radarTracks);
		m.records = records.copy();
		m.storm = storm;
		m.brainsForTests.putAll(brainsForTests);
		m.armiesOfTheLastTest.addAll(armiesOfTheLastTest);
		return m;
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof MilitaryState m
			&& lastId == m.lastId
			&& armies.equals(m.armies)
			&& crafts.equals(m.crafts)
			&& battles.equals(m.battles)
			&& wars.equals(m.wars)
			&& appointments.equals(m.appointments)
			&& switches.equals(m.switches)
			&& research.equals(m.research)
			&& captured.equals(m.captured)
			&& alarms.equals(m.alarms)
			&& gunsmiths.equals(m.gunsmiths)
			&& chests.equals(m.chests)
			&& training.equals(m.training)
			&& messages.equals(m.messages)
			&& reports.equals(m.reports)
			&& portalLinks.equals(m.portalLinks)
			&& retiredPortalLinks.equals(m.retiredPortalLinks)
			&& ruinedPortals.equals(m.ruinedPortals)
			&& radarTracks.equals(m.radarTracks)
			&& records.equals(m.records);
	}

	@Override
	public int hashCode() {
		return Objects.hash(lastId, armies, crafts, battles, wars, appointments, switches, research, captured,
			alarms, gunsmiths, chests, training, messages, reports, portalLinks, retiredPortalLinks, ruinedPortals,
			radarTracks, records);
	}
}
