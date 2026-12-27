package io.github.suhass3106.civilizations.persist;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.suhass3106.civilizations.sim.military.battle.Zone;
import io.github.suhass3106.civilizations.sim.military.gun.GunStats;
import io.github.suhass3106.civilizations.sim.military.gun.GunStats.Handling;
import io.github.suhass3106.civilizations.sim.military.type.Aim;
import io.github.suhass3106.civilizations.sim.military.type.Blast;
import io.github.suhass3106.civilizations.sim.military.type.WeaponClass;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import io.github.suhass3106.civilizations.sim.military.type.Zones;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class WeaponCodecs {
	private record GunPart(int pellets, int shots, int reloadTicks, double goodRange, double speed, double gravity,
			double spreadAimed, double spreadHip, double recoil, double push, List<String> slots, Handling handling) {
		private static GunPart of(GunStats gun) {
			return new GunPart(gun.pellets(), gun.shots(), gun.reloadTicks(), gun.goodRange(), gun.speed(), gun.gravity(),
				gun.spreadAimed(), gun.spreadHip(), gun.recoil(), gun.push(), gun.slots(), gun.handling());
		}

		private GunStats complete(String id, double damage, int interval, String ammunition) {
			return new GunStats(id, damage, pellets, shots, reloadTicks, interval, goodRange, speed, gravity, spreadAimed,
				spreadHip, recoil, push, ammunition, slots, handling);
		}
	}

	private static final Codec<Handling> HANDLING = RecordCodecBuilder.create(i -> i.group(
		Limits.atLeastOne("aim_ticks").optionalFieldOf("aim_ticks", Handling.USUAL.aimTicks())
			.forGetter(Handling::aimTicks),
		Limits.aboveZero("aimed_walk").optionalFieldOf("aimed_walk", Handling.USUAL.aimedWalk())
			.forGetter(Handling::aimedWalk),
		Limits.aboveZero("aimed_view").optionalFieldOf("aimed_view", Handling.USUAL.aimedView())
			.forGetter(Handling::aimedView),
		Limits.atLeastZero("close_damage").optionalFieldOf("close_damage", Handling.USUAL.closeDamage())
			.forGetter(Handling::closeDamage),
		Limits.wholeAtLeastZero("stand_ticks").optionalFieldOf("stand_ticks", Handling.USUAL.standTicks())
			.forGetter(Handling::standTicks),
		Codec.BOOL.optionalFieldOf("scope", Handling.USUAL.scope()).forGetter(Handling::scope)
	).apply(i, Handling::new));

	private static final Codec<GunPart> GUN = RecordCodecBuilder.create(i -> i.group(
		Limits.atLeastOne("pellets").optionalFieldOf("pellets", 1).forGetter(GunPart::pellets),
		Limits.atLeastOne("shots").fieldOf("shots").forGetter(GunPart::shots),
		Limits.atLeastOne("reload_ticks").fieldOf("reload_ticks").forGetter(GunPart::reloadTicks),
		Limits.aboveZero("good_range").fieldOf("good_range").forGetter(GunPart::goodRange),
		Limits.aboveZero("speed").fieldOf("speed").forGetter(GunPart::speed),
		Limits.atLeastZero("gravity").fieldOf("gravity").forGetter(GunPart::gravity),
		Limits.atLeastZero("spread_aimed").fieldOf("spread_aimed").forGetter(GunPart::spreadAimed),
		Limits.atLeastZero("spread_hip").fieldOf("spread_hip").forGetter(GunPart::spreadHip),
		Limits.atLeastZero("recoil").optionalFieldOf("recoil", 0.0).forGetter(GunPart::recoil),
		Limits.atLeastZero("push").optionalFieldOf("push", 0.0).forGetter(GunPart::push),
		Codec.STRING.listOf().optionalFieldOf("slots", List.of()).forGetter(GunPart::slots),
		HANDLING.optionalFieldOf("handling", Handling.USUAL).forGetter(GunPart::handling)
	).apply(i, GunPart::new));

	private static final Codec<Blast> BLAST = RecordCodecBuilder.create(i -> i.group(
		Limits.aboveZero("power").fieldOf("power").forGetter(Blast::power),
		Limits.atLeastZero("block_radius").fieldOf("block_radius").forGetter(Blast::blockRadius),
		Limits.wholeAtLeastZero("max_blocks").fieldOf("max_blocks").forGetter(Blast::maxBlocks),
		Limits.atLeastZero("siege_damage").optionalFieldOf("siege_damage").forGetter(b -> Optional.of(b.siegeDamage()))
	).apply(i, (power, radius, blocks, siege) -> new Blast(power, radius, blocks,
		siege.orElse(power * Blast.SIEGE_DAMAGE_OF_ONE_POWER))));

	private static final Codec<Aim> AIM = RecordCodecBuilder.create(i -> i.group(
		Limits.oneOf(Aim.Arc.class).optionalFieldOf("arc", Aim.Arc.HIGH).forGetter(Aim::arc),
		Codec.BOOL.optionalFieldOf("from_the_sides", false).forGetter(Aim::fromTheSides),
		Limits.wholeAtLeastZero("bodies").optionalFieldOf("bodies", 0).forGetter(Aim::bodies),
		Codec.BOOL.optionalFieldOf("observed", false).forGetter(Aim::observed),
		Codec.BOOL.optionalFieldOf("at_aircraft", false).forGetter(Aim::atAircraft),
		Limits.atLeastOne("salvo").optionalFieldOf("salvo", 1).forGetter(Aim::salvo),
		Limits.aboveZero("sea_hits").optionalFieldOf("sea_hits", 1.0).forGetter(Aim::seaHits)
	).apply(i, Aim::new));

	private static final Codec<Set<Zone>> ZONE_SET = Limits.oneOf(Zone.class).listOf().xmap(Set::copyOf, List::copyOf);

	private static final Codec<Zones> ZONES = RecordCodecBuilder.create(i -> i.group(
		ZONE_SET.optionalFieldOf("from", Set.of()).forGetter(Zones::from),
		ZONE_SET.fieldOf("hits").forGetter(Zones::hits)
	).apply(i, Zones::new));

	public static final Codec<WeaponType> WEAPON = RecordCodecBuilder.create(i -> i.group(
		Codec.STRING.fieldOf("id").forGetter(WeaponType::id),
		Limits.oneOf(WeaponClass.class).fieldOf("class").forGetter(WeaponType::weaponClass),
		Limits.atLeastZero("damage").fieldOf("damage").forGetter(WeaponType::damage),
		Limits.atLeastOne("interval").fieldOf("interval").forGetter(WeaponType::interval),
		Limits.aboveZero("reach").fieldOf("reach").forGetter(WeaponType::reach),
		Limits.aboveZero("hit_distances").listOf().optionalFieldOf("hit_distances", List.of())
			.forGetter(WeaponType::hitDistances),
		GUN.optionalFieldOf("gun").forGetter(w -> w.gun().map(GunPart::of)),
		BLAST.optionalFieldOf("blast").forGetter(WeaponType::blast),
		Codec.STRING.optionalFieldOf("ammunition", WeaponType.NO_AMMUNITION).forGetter(WeaponType::ammunition),
		Limits.wholeAtLeastZero("ammunition_per_shot").optionalFieldOf("ammunition_per_shot", 0)
			.forGetter(WeaponType::ammunitionPerShot),
		AIM.optionalFieldOf("aim", Aim.USUAL).forGetter(WeaponType::aim),
		ZONES.optionalFieldOf("zones").forGetter(WeaponType::zones)
	).apply(i, WeaponCodecs::weapon));

	private WeaponCodecs() {
	}

	private static WeaponType weapon(String id, WeaponClass weaponClass, double damage, int interval, double reach,
			List<Double> hitDistances, Optional<GunPart> gun, Optional<Blast> blast, String ammunition,
			int ammunitionPerShot, Aim aim, Optional<Zones> zones) {
		return new WeaponType(id, weaponClass, damage, interval, reach, hitDistances,
			gun.map(part -> part.complete(id, damage, interval, ammunition)), blast, ammunition, ammunitionPerShot, aim,
			zones);
	}
}
