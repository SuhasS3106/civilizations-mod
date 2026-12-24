package io.github.suhass3106.civilizations.sim.military;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import java.util.ArrayList;
import java.util.List;

public final class UnknownTypes {
	public static final String UNKNOWN_ORDER = "unknown_order";
	public static final String UNKNOWN_UNIT = "unknown_unit";

	public record Change(int kingdomId, int squadId, String reason, String unknownId) {
	}

	private UnknownTypes() {
	}

	public static List<Change> replace(CivWorldState state, MilitaryCatalog catalog) {
		List<Change> changes = new ArrayList<>();
		for (Army army : state.military.armies) {
			for (Squad squad : army.squads) {
				if (!squad.inactive && catalog.unit(squad.unitId).isEmpty()) {
					squad.inactive = true;
					squad.members.clear();
					squad.report = SquadReport.cannot(UNKNOWN_UNIT);
					changes.add(new Change(army.kingdomId, squad.id, UNKNOWN_UNIT, squad.unitId));
				}
				if (catalog.order(squad.order.type()).isEmpty() && !squad.order.type().equals(Order.HOLD)) {
					changes.add(new Change(army.kingdomId, squad.id, UNKNOWN_ORDER, squad.order.type()));
					squad.order = squad.order.asHold();
					squad.report = SquadReport.cannot(UNKNOWN_ORDER);
				}
			}
		}
		Armies.removeDeadLinks(state);
		return changes;
	}
}
