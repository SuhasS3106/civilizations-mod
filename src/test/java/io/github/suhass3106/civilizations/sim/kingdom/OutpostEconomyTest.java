package io.github.suhass3106.civilizations.sim.kingdom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Time;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.ConstructionJob;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.sim.construction.WorkKind;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.economy.Link;
import io.github.suhass3106.civilizations.sim.economy.LinkKind;
import io.github.suhass3106.civilizations.sim.economy.LinkState;
import io.github.suhass3106.civilizations.sim.world.ResourceLands.Resource;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class OutpostEconomyTest {
	private static final int CAMP = 90;
	private static final int CAMP_WORKERS = 4;
	private static final int GUARDS_AT_HOME = 1;
	private final ClaimScene scene = new ClaimScene();
	private final Simulation simulation = new Simulation(SimConfig.defaults());

	private void days(int count) {
		simulation.advance(scene.state, scene.state.lastTick + count * Time.DAY);
	}

	private static Building building(int id, String definition, int beds, int slots) {
		return new Building(id, definition, 1, ClaimScene.SITE, 0, Set.of(), beds, slots);
	}

	private static void order(Village outpost) {
		WorkItem item = new WorkItem(WorkKind.PLACE, ClaimScene.SITE, "minecraft:stone", 1);
		outpost.constructionQueue.add(new ConstructionJob(outpost.newId(), ConstructionJob.Type.BUILD,
			building(outpost.newId(), "civilizations:outpost", 0, 0), Effects.NONE, List.of(item)));
	}

	private Village finishedOutpost() {
		Village outpost = scene.claim();
		order(outpost);
		days(2);
		return outpost;
	}

	private void addIdleAdults() {
		scene.parent.food = 10_000;
		scene.parent.approval.set(100);
		scene.addCitizens(CAMP_WORKERS + GUARDS_AT_HOME + KingWork.FIRST_BUILDERS, Job.IDLE);
	}

	private static void addCamp(Village outpost, String good) {
		outpost.buildings.add(building(80, "civilizations:bunkhouse", 8, 0));
		outpost.buildings.add(building(CAMP, "civilizations:camp", 0, 4));
		outpost.buildingEffects.put(CAMP, new Effects(0, 4, 0, 0, false, 0, 0, good, 40));
	}

	@Test
	void theSentCitizensFinishTheOutpostAndTheLandIsClaimed() {
		Village outpost = finishedOutpost();
		assertEquals(1, outpost.buildings.size());
		assertEquals(scene.own.id, scene.state.claimedLands.get(ClaimScene.LAND));
	}

	@Test
	void buildersStayBuildersAfterTheDayChanges() {
		Village outpost = scene.claim();
		days(2);
		assertEquals(Claims.OUTPOST_BUILDERS, outpost.citizens.stream().filter(Citizen::townBuilder).count());
	}

	@Test
	void aClaimOpensOneWorkingLinkToTheParent() {
		Village outpost = finishedOutpost();
		days(3);
		assertEquals(1, scene.state.links.size());
		Link link = scene.state.links.getFirst();
		assertEquals(outpost.id, link.fromVillageId);
		assertEquals(scene.parent.id, link.toVillageId);
		assertEquals(LinkKind.ROAD, link.kind);
		assertEquals(LinkState.WORKING, link.state);
		assertEquals(600, link.length);
	}

	@Test
	void anUnfinishedOutpostHasNoLink() {
		scene.claim();
		days(3);
		assertTrue(scene.state.links.isEmpty());
	}

	@Test
	void theLinkFollowsTheOutpostToANewParentWithItsShipments() {
		Village outpost = finishedOutpost();
		Link.Shipment shipment = new Link.Shipment(Goods.WOOD, 5, Long.MAX_VALUE);
		scene.state.links.getFirst().shipments.add(shipment);
		Village other = new Village(50, "Oakham", ClaimScene.SITE.offset(100, 0, 0), 5L);
		scene.state.villages.add(other);
		Kingdoms.addVillage(scene.state, scene.own, other);
		outpost.parentId = other.id;
		days(1);
		assertEquals(1, scene.state.links.size());
		Link link = scene.state.links.getFirst();
		assertEquals(other.id, link.toVillageId);
		assertEquals(100, link.length);
		assertTrue(link.shipments.contains(shipment));
	}

	@Test
	void woodOfAForestArrivesHome() {
		Village outpost = finishedOutpost();
		addIdleAdults();
		addCamp(outpost, Goods.WOOD);
		scene.parent.stockpile.remove(Goods.WOOD, scene.parent.stockpile.count(Goods.WOOD));
		scene.parent.citizens.removeIf(c -> c.job != Job.IDLE);
		days(2);
		assertEquals(4, outpost.citizens.stream().filter(c -> c.job == Job.CAMP_WORKER).count());
		long shipped = scene.state.links.getFirst().shipments.stream().mapToLong(Link.Shipment::amount).sum();
		assertEquals(40, shipped);
		long before = scene.parent.stockpile.count(Goods.WOOD);
		simulation.advance(scene.state, scene.state.lastTick + 6000);
		assertEquals(before + 40, scene.parent.stockpile.count(Goods.WOOD));
	}

	@Test
	void oreOfRockyLandArrivesHome() {
		scene.district = new Territory.District(ClaimScene.LAND, Resource.ORE);
		Village outpost = finishedOutpost();
		addIdleAdults();
		addCamp(outpost, Goods.ORE);
		days(3);
		assertEquals(40, scene.parent.stockpile.count(Goods.ORE));
	}
}
