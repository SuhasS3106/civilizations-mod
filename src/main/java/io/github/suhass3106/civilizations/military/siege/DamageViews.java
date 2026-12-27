package io.github.suhass3106.civilizations.military.siege;

import io.github.suhass3106.civilizations.military.siege.DamageSurvey.Row;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Claims;
import io.github.suhass3106.civilizations.sim.kingdom.war.Sieges;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import java.util.List;
import java.util.Optional;
import net.minecraft.server.level.ServerLevel;

public final class DamageViews {
	private static final int PERCENT = 100;

	private DamageViews() {
	}

	public static ViewPart.DamagePart of(ServerLevel level, CivWorldState state, Village village) {
		Optional<Village> payer = Claims.payer(state, village);
		List<ViewPart.DamageRow> rows = DamageSurvey.of(level, state, village).stream().map(row -> row(row, payer)).toList();
		return new ViewPart.DamagePart(rows, Sieges.isClosed(state, village.id));
	}

	private static ViewPart.DamageRow row(Row row, Optional<Village> payer) {
		return new ViewPart.DamageRow(row.structure().id(), row.structure().name(),
			(int) Math.ceil(row.share() * PERCENT), row.price().stream().map(cost -> new ViewPart.CostRow(cost.good(),
				cost.amount(), payer.map(cost::available).orElse(0L))).toList(), row.damage().repairing());
	}
}
