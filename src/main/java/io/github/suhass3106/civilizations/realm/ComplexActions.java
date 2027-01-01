package io.github.suhass3106.civilizations.realm;

import io.github.suhass3106.civilizations.block.CivBlocks;
import io.github.suhass3106.civilizations.network.RealmPayloads.ActionResult;
import io.github.suhass3106.civilizations.network.RealmPayloads.ChangeComplex;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Complexes;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

public final class ComplexActions {
	private ComplexActions() {
	}

	static ActionResult change(ServerLevel overworld, CivServer civ, Kingdom kingdom, ChangeComplex request) {
		Optional<Village> complex = Villages.byId(civ.state(), request.villageId())
			.filter(village -> kingdom.villageIds.contains(village.id) && Complexes.isComplex(village));
		if (complex.isEmpty()) {
			return BuildActions.fail("civilizations.message.no_village");
		}
		return switch (request.change()) {
			case ENLARGE -> result(Complexes.enlarge(civ.state(), complex.get(), civ.config().complex()),
				"civilizations.complex.enlarged", complex.get());
			case REMOVE -> result(remove(overworld, civ, complex.get()), "civilizations.complex.removed", complex.get());
		};
	}

	public static Optional<String> remove(ServerLevel overworld, CivServer civ, Village complex) {
		Optional<String> refusal = Complexes.remove(civ.state(), complex);
		BlockPos flag = Positions.toBlockPos(complex.centre);
		if (refusal.isEmpty() && overworld.getBlockState(flag).is(CivBlocks.MILITARY_FLAG)) {
			overworld.removeBlock(flag, false);
		}
		return refusal;
	}

	private static ActionResult result(Optional<String> refusal, String done, Village complex) {
		return refusal.map(BuildActions::fail).orElseGet(() -> new ActionResult(true, done, List.of(complex.name)));
	}
}
