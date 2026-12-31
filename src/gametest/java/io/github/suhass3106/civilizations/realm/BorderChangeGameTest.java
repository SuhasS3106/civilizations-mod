package io.github.suhass3106.civilizations.realm;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.kingdom.Flags;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.LandTaken;
import io.github.suhass3106.civilizations.sim.kingdom.Realm;
import io.github.suhass3106.civilizations.sim.kingdom.Seats.Seat;
import io.github.suhass3106.civilizations.sim.kingdom.Territory;
import io.github.suhass3106.civilizations.sim.reputation.Reputation;
import io.github.suhass3106.civilizations.sim.world.DistrictKey;
import io.github.suhass3106.civilizations.sim.world.Land;
import io.github.suhass3106.civilizations.world.TestCleanup;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

public final class BorderChangeGameTest {
	private static final int PLACE = 40;
	private static final int NEAR = 100;

	private static Realm realmHere(ClaimSite site) {
		Territory land = site.civ.territory().territory(site.civ, site.level).orElseThrow();
		Pos here = site.position();
		return land.seats().realmOf(land.at(here.x() >> 4, here.z() >> 4).orElseThrow().key());
	}

	@GameTest(environment = "civilizations:border_flag", setupTicks = 0, maxTicks = 100000)
	public void previewIsEqualToTheResult(GameTestHelper context) {
		ClaimSite site = new ClaimSite(context, PLACE + 1, Land.OTHER, NEAR);
		Pos place = site.position().offset(-Flags.MIN_DISTANCE, 0, 0);
		PlayerRef planter = new PlayerRef(new UUID(0, 5150));
		AtomicReference<Optional<LandTaken>> planned = new AtomicReference<>();
		AtomicReference<LandTaken> result = new AtomicReference<>();
		site.civ.territory().onChange(change -> site.civ.state().flags.stream()
			.filter(flag -> flag.planter().equals(Optional.of(planter)))
			.forEach(flag -> result.compareAndSet(null, LandTaken.of(DistrictKey.planted(flag.villageId()), change))));
		site.civ.territory().planFlag(site.civ, site.level,
			Seat.planned(site.civ.state(), place, Optional.empty()), planned::set);
		TestCleanup.onFinish(context, () -> remove(site.civ.state(), planter));
		context.startSequence()
			.thenWaitUntil(() -> context.assertTrue(planned.get() != null, "the preview is ready"))
			.thenExecute(() -> Flags.plant(site.civ.state(), new Flags.PlantOrder(planter, null, place, null, 16, 7)))
			.thenWaitUntil(() -> context.assertTrue(result.get() != null, "the land of the flag is ready"))
			.thenExecute(() -> {
				context.assertValueEqual(result.get(), planned.get().orElseThrow(), "the land of the flag");
				context.assertTrue(result.get().lostByKingdom().containsKey(site.kingdom.id), "a kingdom loses land");
				context.assertValueEqual(site.kingdom.reputation.get(planter), Reputation.LAND_TAKEN_POINTS, "reputation");
			})
			.thenSucceed();
	}

	private static void remove(CivWorldState state, PlayerRef planter) {
		Kingdoms.ruledBy(state, planter).ifPresent(kingdom -> {
			state.villages.removeIf(village -> kingdom.villageIds.contains(village.id));
			state.flags.removeIf(flag -> kingdom.villageIds.contains(flag.villageId()));
			state.kingdoms.remove(kingdom);
		});
	}

	@GameTest(environment = "civilizations:borders", setupTicks = 0, maxTicks = 100000)
	public void capturedTownChangesTheMap(GameTestHelper context) {
		ClaimSite site = new ClaimSite(context, PLACE, Land.OTHER, NEAR);
		context.assertValueEqual(realmHere(site), Realm.of(site.kingdom.id), "the owner before the capture");
		Kingdom winner = Kingdoms.create(site.civ.state(), "Winner", 0x445566);
		TestCleanup.onFinish(context, () -> {
			site.civ.state().villages.remove(site.parent);
			site.civ.state().kingdoms.remove(winner);
		});
		Kingdoms.addVillage(site.civ.state(), winner, site.parent);
		context.assertValueEqual(realmHere(site), Realm.of(site.kingdom.id), "the map waits for the calculation");
		context.succeedWhen(() ->
			context.assertValueEqual(realmHere(site), Realm.of(winner.id), "the owner after the capture"));
	}
}
