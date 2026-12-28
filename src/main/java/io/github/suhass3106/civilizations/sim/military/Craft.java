package io.github.suhass3106.civilizations.sim.military;

import io.github.suhass3106.civilizations.sim.military.air.Mission;
import io.github.suhass3106.civilizations.sim.military.craft.CraftCapture;
import io.github.suhass3106.civilizations.sim.military.craft.CraftCare;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.DeckSpot;
import io.github.suhass3106.civilizations.sim.military.craft.DroneLink;
import io.github.suhass3106.civilizations.sim.military.craft.PartShield;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

public final class Craft {
	public static final int NO_KINGDOM = 0;

	public final int id;
	public String name;
	public String typeId;
	public int kingdomId;
	public CraftMotion motion;
	public final Map<String, Double> partHealth = new TreeMap<>();
	public double fuel;
	public int lightAmmunition;
	public int heavyAmmunition;
	public final Map<String, SoldierId> crew = new TreeMap<>();
	public Integer homeVillageId;
	public Integer homeShipId;
	public DeckSpot deckPlace;
	public Set<String> playerSeats = Set.of();
	public Integer postId;
	public CraftCare care = CraftCare.NEW;
	public CraftCapture capture;
	public Mission mission;
	public long seenUntil;
	public final Map<String, PartShield> partShields = new TreeMap<>();
	public boolean steered;
	public boolean bodied;
	public boolean stowed;
	public Vec3d burnedAt;
	public double boostedWay;
	public int charge = DroneLink.FULL;
	public Vec3d startPlace;

	public Craft(int id, String name, String typeId, int kingdomId, CraftMotion motion) {
		this.id = id;
		this.name = name;
		this.typeId = typeId;
		this.kingdomId = kingdomId;
		this.motion = motion;
	}

	public boolean isForEverybody() {
		return kingdomId == NO_KINGDOM;
	}

	public Craft copy() {
		Craft c = new Craft(id, name, typeId, kingdomId, motion);
		c.partHealth.putAll(partHealth);
		c.fuel = fuel;
		c.lightAmmunition = lightAmmunition;
		c.heavyAmmunition = heavyAmmunition;
		c.crew.putAll(crew);
		c.homeVillageId = homeVillageId;
		c.homeShipId = homeShipId;
		c.deckPlace = deckPlace;
		c.playerSeats = playerSeats;
		c.postId = postId;
		c.care = care;
		c.capture = capture;
		c.mission = mission;
		c.seenUntil = seenUntil;
		c.partShields.putAll(partShields);
		c.steered = steered;
		c.bodied = bodied;
		c.stowed = stowed;
		c.burnedAt = burnedAt;
		c.boostedWay = boostedWay;
		c.charge = charge;
		c.startPlace = startPlace;
		return c;
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof Craft c
			&& id == c.id
			&& name.equals(c.name)
			&& typeId.equals(c.typeId)
			&& kingdomId == c.kingdomId
			&& motion.equals(c.motion)
			&& partHealth.equals(c.partHealth)
			&& fuel == c.fuel
			&& lightAmmunition == c.lightAmmunition
			&& heavyAmmunition == c.heavyAmmunition
			&& crew.equals(c.crew)
			&& Objects.equals(homeVillageId, c.homeVillageId)
			&& Objects.equals(homeShipId, c.homeShipId)
			&& Objects.equals(deckPlace, c.deckPlace)
			&& Objects.equals(postId, c.postId)
			&& care.equals(c.care)
			&& Objects.equals(capture, c.capture)
			&& Objects.equals(mission, c.mission)
			&& seenUntil == c.seenUntil
			&& stowed == c.stowed;
	}

	@Override
	public int hashCode() {
		return Objects.hash(id, name, typeId, kingdomId, motion, partHealth, fuel, lightAmmunition, heavyAmmunition, crew,
			homeVillageId, homeShipId, deckPlace, postId, care, capture, mission, seenUntil, stowed);
	}

	public boolean isAPost() {
		return postId != null;
	}
}
