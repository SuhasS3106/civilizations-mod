package io.github.suhass3106.civilizations.ui.view;

import java.util.List;

public record RealmView(
	ViewPart.Header header,
	ViewPart.CitizensPart citizens,
	ViewPart.BuildPart build,
	ViewPart.TreasuryPart treasury,
	ViewPart.ApprovalPart approval,
	ViewPart.MarkersPart markers,
	ViewPart.MapPart map,
	ViewPart.LinesPart lines,
	ViewPart.TerritoryPart territory,
	ViewPart.KingdomsPart kingdoms,
	ViewPart.ResourcesPart resources,
	ViewPart.SettlementsPart settlements,
	ViewPart.SightPart sight,
	ViewPart.ResearchPart research,
	ViewPart.RadarPart radar,
	ViewPart.PlansPart plans
) {
	public List<ViewPart> parts() {
		return List.of(header, citizens, build, treasury, approval, markers, map, lines, territory, kingdoms,
			resources, settlements, sight, research, radar, plans);
	}
}
