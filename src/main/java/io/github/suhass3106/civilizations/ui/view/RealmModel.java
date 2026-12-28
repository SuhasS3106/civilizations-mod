package io.github.suhass3106.civilizations.ui.view;

import java.util.List;
import java.util.Optional;

public final class RealmModel {
	private boolean open;
	private long version;
	private ViewPart.Header header;
	private ViewPart.CitizensPart citizens;
	private ViewPart.BuildPart build;
	private ViewPart.TreasuryPart treasury;
	private ViewPart.ApprovalPart approval;
	private ViewPart.MarkersPart markers;
	private ViewPart.MapPart map;
	private ViewPart.LinesPart lines;
	private ViewPart.TerritoryPart territory;
	private ViewPart.KingdomsPart kingdoms;
	private ViewPart.ResourcesPart resources;
	private ViewPart.SettlementsPart settlements;
	private ViewPart.SightPart sight;
	private ViewPart.ResearchPart research;
	private ViewPart.RadarPart radar;
	private ViewPart.PlansPart plans;
	private ViewPart.DamagePart damage;
	private ViewPart.AirPart air;

	public void apply(boolean full, List<ViewPart> parts) {
		if (!full && !open) {
			return;
		}
		if (full) {
			open = true;
		}
		for (ViewPart part : parts) {
			store(part);
		}
		version++;
	}

	public void close() {
		open = false;
		header = null;
		citizens = null;
		build = null;
		treasury = null;
		approval = null;
		markers = null;
		map = null;
		lines = null;
		territory = null;
		kingdoms = null;
		resources = null;
		settlements = null;
		sight = null;
		research = null;
		radar = null;
		plans = null;
		damage = null;
		air = null;
	}

	public long version() {
		return version;
	}

	public Optional<RealmView> view() {
		if (!open || header == null || citizens == null || build == null || treasury == null
			|| approval == null || markers == null || map == null || lines == null
			|| territory == null || kingdoms == null || resources == null || settlements == null
			|| sight == null || research == null || radar == null || plans == null || damage == null
			|| air == null) {
			return Optional.empty();
		}
		return Optional.of(new RealmView(header, citizens, build, treasury, approval, markers, map, lines,
			territory, kingdoms, resources, settlements, sight, research, radar, plans, damage, air));
	}

	private void store(ViewPart part) {
		switch (part) {
			case ViewPart.Header p -> header = p;
			case ViewPart.CitizensPart p -> citizens = p;
			case ViewPart.BuildPart p -> build = p;
			case ViewPart.TreasuryPart p -> treasury = p;
			case ViewPart.ApprovalPart p -> approval = p;
			case ViewPart.MarkersPart p -> markers = p;
			case ViewPart.MapPart p -> map = p;
			case ViewPart.LinesPart p -> lines = p;
			case ViewPart.TerritoryPart p -> territory = p;
			case ViewPart.KingdomsPart p -> kingdoms = p;
			case ViewPart.ResourcesPart p -> resources = p;
			case ViewPart.SettlementsPart p -> settlements = p;
			case ViewPart.SightPart p -> sight = p;
			case ViewPart.ResearchPart p -> research = p;
			case ViewPart.RadarPart p -> radar = p;
			case ViewPart.PlansPart p -> plans = p;
			case ViewPart.DamagePart p -> damage = p;
			case ViewPart.AirPart p -> air = p;
		}
	}
}
