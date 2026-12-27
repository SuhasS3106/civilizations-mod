package io.github.suhass3106.civilizations.military.siege;

import io.github.suhass3106.civilizations.military.siege.HitsInPeace.Broken;
import io.github.suhass3106.civilizations.sim.kingdom.Relations;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarReason;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

public final class HitsInPeaceGameTest {
	private static void hit(SiegeSite site, int blocks) {
		HitsInPeace.report(site.level, site.civ, new Broken(site.town, site.shooter, blocks, true));
	}

	@GameTest
	public void aHitInPeaceCostsReputation(GameTestHelper context) {
		SiegeSite site = new SiegeSite(context, 8600, 9951);
		hit(site, 12);
		context.assertValueEqual(site.reputation(), -10, "reputation after 12 blocks");
		hit(site, 3);
		context.assertValueEqual(site.reputation(), -13, "reputation after 3 more blocks");
		context.succeed();
	}

	@GameTest
	public void tenHitsGiveAReasonForWar(GameTestHelper context) {
		SiegeSite site = new SiegeSite(context, 8700, 9953);
		for (int i = 0; i < 10; i++) {
			hit(site, 1);
		}
		context.assertValueEqual(WarReason.of(site.civ.state(), site.defender, site.attacker, 0),
			Optional.of(WarReason.REVENGE), "reason for war");
		context.succeed();
	}

	@GameTest
	public void aCrushedFenceGivesNoReasonForWar(GameTestHelper context) {
		SiegeSite site = new SiegeSite(context, 8800, 9955);
		HitsInPeace.report(site.level, site.civ, new Broken(site.town, site.shooter, 2, false));
		context.assertValueEqual(site.reputation(), -2, "reputation");
		context.assertValueEqual(Relations.eventsTotal(site.defender, site.attacker.id), 0, "relation");
		context.succeed();
	}

	@GameTest
	public void aHitInWarCostsNothing(GameTestHelper context) {
		SiegeSite site = new SiegeSite(context, 8900, 9957);
		site.declareWar();
		int before = Relations.eventsTotal(site.defender, site.attacker.id);
		hit(site, 12);
		context.assertValueEqual(site.reputation(), 0, "reputation");
		context.assertValueEqual(Relations.eventsTotal(site.defender, site.attacker.id), before, "relation");
		context.succeed();
	}

	@GameTest
	public void aHitOnTheOwnTownCostsNothing(GameTestHelper context) {
		SiegeSite site = new SiegeSite(context, 9000, 9959);
		site.ruleTheTown();
		hit(site, 12);
		context.assertValueEqual(site.reputation(), 0, "reputation");
		context.succeed();
	}

	@GameTest
	public void aPlayerWithoutAKingdomLosesOnlyReputation(GameTestHelper context) {
		SiegeSite site = new SiegeSite(context, 9100, 9961);
		site.attacker.rulers.clear();
		hit(site, 4);
		context.assertValueEqual(site.reputation(), -4, "reputation");
		context.assertTrue(site.defender.relationEvents.isEmpty(), "a relation changed");
		context.succeed();
	}
}
