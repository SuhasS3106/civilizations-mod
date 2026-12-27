package io.github.suhass3106.civilizations.military.siege;

import io.github.suhass3106.civilizations.military.siege.Structures.Structure;
import io.github.suhass3106.civilizations.network.RealmPayloads.ActionResult;
import io.github.suhass3106.civilizations.network.RealmPayloads.RepairRequest;
import io.github.suhass3106.civilizations.realm.RepairRequests;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.construction.CoinsCost;
import io.github.suhass3106.civilizations.sim.construction.Cost;
import io.github.suhass3106.civilizations.sim.construction.GoodsCost;
import io.github.suhass3106.civilizations.sim.kingdom.Right;
import io.github.suhass3106.civilizations.sim.kingdom.Rights;
import io.github.suhass3106.civilizations.sim.military.Appointment;
import io.github.suhass3106.civilizations.sim.military.Role;
import io.github.suhass3106.civilizations.sim.military.Roles;
import io.github.suhass3106.civilizations.sim.military.siege.StructureHealth;
import io.github.suhass3106.civilizations.sim.military.siege.StructureId;
import io.github.suhass3106.civilizations.ui.view.ViewPart.DamagePart;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

public final class RepairRequestGameTest {
	private static final int NO_TOWN = 987_654;

	private static void giveThePrice(SiegeSite site, Structure house) {
		for (Cost cost : house.price()) {
			switch (cost) {
				case CoinsCost coins -> {
					site.town.treasury.withdraw(site.town.treasury.balance());
					site.town.treasury.deposit(coins.amount());
				}
				case GoodsCost goods -> site.town.stockpile.add(goods.good(), goods.amount());
			}
		}
	}

	private static Structure ruin(SiegeSite site) {
		Structure house = site.registerHouse();
		house.damage(site.civ.state(), Double.MAX_VALUE);
		return house;
	}

	private static void assertAnswer(GameTestHelper context, Optional<ActionResult> answer, boolean ok, String key) {
		context.assertTrue(answer.isPresent(), "no answer");
		context.assertValueEqual(answer.get().messageKey(), key, "message");
		context.assertValueEqual(answer.get().ok(), ok, "accepted");
	}

	@GameTest
	public void damagedBuildingsAreInTheList(GameTestHelper context) {
		SiegeSite site = new SiegeSite(context, 10000, 9973);
		Structure little = site.registerHouse();
		Structure much = site.registerHouse();
		site.registerHouse();
		site.place(little);
		little.damage(site.civ.state(), StructureHealth.BUILDING_HEALTH_FOR_A_COLUMN);
		much.damage(site.civ.state(), StructureHealth.BUILDING_HEALTH_FOR_A_COLUMN * 3);
		DamagePart damage = DamageViews.of(site.level, site.civ.state(), site.town);
		context.assertValueEqual(damage.rows().stream().map(row -> row.id()).toList(), List.of(much.id(), little.id()),
			"order of the list");
		context.assertValueEqual(damage.rows().getFirst().name(), "civilizations:house", "name");
		context.assertFalse(damage.siege(), "a siege");
		context.succeed();
	}

	@GameTest
	public void aRulerStartsARepair(GameTestHelper context) {
		SiegeSite site = new SiegeSite(context, 10100, 9975);
		Structure house = ruin(site);
		site.ruleTheTown();
		giveThePrice(site, house);
		assertAnswer(context, RepairRequests.repair(site.shooter, new RepairRequest(house.id())), true,
			"civilizations.repair.started");
		context.assertTrue(site.damage(house).orElseThrow().repairing(), "the repair does not start");
		context.assertValueEqual(site.town.treasury.balance(), 0L, "crowns after the payment");
		context.succeed();
	}

	@GameTest
	public void withoutTheRightNothingStarts(GameTestHelper context) {
		SiegeSite site = new SiegeSite(context, 10200, 9977);
		Structure house = ruin(site);
		giveThePrice(site, house);
		PlayerRef member = new PlayerRef(site.shooter.getUUID());
		PlayerRef ruler = new PlayerRef(UUID.randomUUID());
		site.attacker.rulers.clear();
		site.defender.rulers.add(ruler);
		Roles.appoint(site.civ.state(), new Appointment(site.defender.id, member, Role.MEMBER, Optional.empty()));
		Rights.set(site.civ.state(), site.defender.id, ruler, Role.MEMBER, Right.BUILD, false);
		assertAnswer(context, RepairRequests.repair(site.shooter, new RepairRequest(house.id())), false,
			"civilizations.message.no_right");
		context.assertFalse(site.damage(house).orElseThrow().repairing(), "the repair starts without the right");
		context.succeed();
	}

	@GameTest
	public void repairAllStopsWhenTheGoodsEnd(GameTestHelper context) {
		SiegeSite site = new SiegeSite(context, 10300, 9979);
		Structure first = ruin(site);
		Structure second = ruin(site);
		site.ruleTheTown();
		giveThePrice(site, first);
		Optional<ActionResult> answer = RepairRequests.repairAll(site.shooter);
		assertAnswer(context, answer, true, "civilizations.repair.started_all");
		context.assertValueEqual(answer.orElseThrow().args(), List.of("1", "2"), "started repairs");
		boolean isFirst = site.damage(first).orElseThrow().repairing();
		context.assertTrue(isFirst != site.damage(second).orElseThrow().repairing(), "one repair starts");
		context.succeed();
	}

	@GameTest
	public void aBuildingOfADifferentTownIsRefused(GameTestHelper context) {
		SiegeSite site = new SiegeSite(context, 10400, 9981);
		Structure house = ruin(site);
		site.ruleTheTown();
		giveThePrice(site, house);
		assertAnswer(context, RepairRequests.repair(site.shooter,
			new RepairRequest(StructureId.building(NO_TOWN, house.id().number()))), false,
			"civilizations.repair.not_damaged");
		context.succeed();
	}
}
