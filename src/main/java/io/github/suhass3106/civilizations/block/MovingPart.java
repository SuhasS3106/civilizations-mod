package io.github.suhass3106.civilizations.block;

import io.github.suhass3106.civilizations.show.StructureSound;
import io.github.suhass3106.civilizations.show.Voice;
import io.github.suhass3106.civilizations.sim.show.Activity;
import io.github.suhass3106.civilizations.sim.show.BuildingShow;
import io.github.suhass3106.civilizations.sim.show.PartMove;
import io.github.suhass3106.civilizations.sim.show.PartMove.Axis;
import io.github.suhass3106.civilizations.sim.show.TownShow;
import java.util.List;
import java.util.Locale;
import net.minecraft.util.StringRepresentable;

public enum MovingPart implements StringRepresentable {
	RADAR_DISH(PartMove.radar(12, 0), MovingPart.FAR, Voice.always(StructureSound.RADAR_MOTOR, 80, 0.25F, 0.6F)),
	WATER_WHEEL(PartMove.turns(Axis.X, 10), MovingPart.FAR, Voice.always(StructureSound.WATER_WHEEL, 50, 0.6F, 0.8F)),

	CLOCK_HOUR_HAND(PartMove.hourHand(Axis.Z), MovingPart.FAR),
	CLOCK_MINUTE_HAND(PartMove.minuteHand(Axis.Z), MovingPart.FAR),
	CLOCK(PartMove.still(), MovingPart.FAR, List.of(new Limb(CLOCK_HOUR_HAND), new Limb(CLOCK_MINUTE_HAND)),
		Voice.always(StructureSound.CLOCK_TICK, 20, 0.15F, 0.8F)),
	SIGNAL_POST(PartMove.still(), MovingPart.FAR),
	SIGNAL_ARM(PartMove.raised(Axis.X, 0, 45, show -> (show.pose() & TownShow.SIGNAL_ARM_UP) != 0), MovingPart.FAR,
		List.of(new Limb(SIGNAL_POST))),
	HAY_HOIST(PartMove.hoist(2), MovingPart.NEAR, Voice.onATrip(StructureSound.ROPE, 24, 0.5F, 0.7F)),
	CRATE_HOIST(PartMove.hoist(2), MovingPart.NEAR, Voice.onATrip(StructureSound.ROPE, 24, 0.5F, 0.7F)),
	LONG_HOIST(PartMove.hoist(3), MovingPart.NEAR, Voice.onATrip(StructureSound.ROPE, 24, 0.5F, 0.7F)),
	DEPOT_HOIST(PartMove.hoist(2), MovingPart.NEAR, Voice.onATrip(StructureSound.CHAIN, 24, 0.5F, 0.8F)),
	SIEGE_BEAM(PartMove.liftsAtWork(-2, 9), MovingPart.NEAR, Voice.atWork(StructureSound.CHAIN, 45, 0.4F, 0.7F),
		Voice.atWork(StructureSound.SAW, 70, 0.4F, 0.8F)),
	DOCK_JIB(PartMove.swingsAtWork(Axis.Y, 50, 24), MovingPart.FAR, Voice.atWork(StructureSound.ROPE, 60, 0.6F, 0.6F)),
	ARMY_FLAG(PartMove.flag(Axis.Y, 9), MovingPart.FAR),
	CAMP_FLAG(PartMove.flag(Axis.Y, 9), MovingPart.FAR),
	TARGET_DUMMY(PartMove.shakes(Axis.X, 7, 1.8, show -> show.pose() == 1), MovingPart.NEAR),
	STRAW_TARGET(PartMove.shakes(Axis.X, 7, 1.8, show -> show.pose() == 1), MovingPart.NEAR),
	MORSE_KEY(PartMove.knocksAfterAnEvent(Axis.X, 12), MovingPart.NEAR),
	SAW_BLADE(PartMove.turnsAtWork(Axis.Z, 1.5), MovingPart.NEAR, Voice.atWork(StructureSound.SAW, 60, 0.5F, 1.1F)),
	WINDLASS_STAND(PartMove.still(), MovingPart.NEAR),
	WINDLASS(PartMove.turnsAtWork(Axis.X, 5), MovingPart.NEAR, List.of(new Limb(WINDLASS_STAND)),
		Voice.atWork(StructureSound.PICKAXE, 28, 0.35F, 0.9F)),
	MILLSTONE_BASE(PartMove.still(), MovingPart.NEAR),
	MILLSTONE(PartMove.turnsAtWork(Axis.Y, 7), MovingPart.NEAR, List.of(new Limb(MILLSTONE_BASE)),
		Voice.atWork(StructureSound.MILLSTONE, 60, 0.6F, 0.5F)),

	PUMP_BEAM(PartMove.rocks(Axis.X, 14, 4), MovingPart.FAR),
	PUMP_ROD(PartMove.bobs(0.79, 4), MovingPart.FAR),
	PUMP_CRANK(PartMove.turns(Axis.X, 4), MovingPart.FAR),
	PUMP_ARM(PartMove.connectingRod(0.73, 0.73, 2.6, 4), MovingPart.FAR),
	PUMP_JACK(PartMove.still(), MovingPart.FAR, List.of(new Limb(PUMP_BEAM), new Limb(PUMP_ROD, 0, -0.9, -3.25),
		new Limb(PUMP_CRANK, 0, -2.6, 3), new Limb(PUMP_ARM, 0, 0, 3)),
		Voice.always(StructureSound.PUMP_STROKE, 40, 0.5F, 0.6F), Voice.always(StructureSound.GAS_HISS, 80, 0.2F, 0.8F)),
	TOWER_LIGHT(PartMove.flashes(2, show -> show.pose() == 1), MovingPart.FAR),
	MAST_LIGHT(PartMove.flashesAtNight(3), MovingPart.FAR),
	WINDSOCK(PartMove.windsock(), MovingPart.FAR),
	BALLOON_STREAMER(PartMove.flag(Axis.Y, 20), MovingPart.FAR),
	PORTAL_CRYSTAL(PartMove.quickAfterAnEvent(Axis.Y, 60, 8), MovingPart.FAR,
		Voice.always(StructureSound.CRYSTAL, 120, 0.5F, 0.7F)),
	PORTAL_DOOR(Voice.atWork(StructureSound.CRYSTAL, 50, 0.7F, 0.6F)),

	PIT_WHEEL_STAND(PartMove.still(), MovingPart.FAR),
	PIT_WHEEL(PartMove.turnsAtWork(Axis.Z, 5), MovingPart.FAR, List.of(new Limb(PIT_WHEEL_STAND)),
		Voice.atWork(StructureSound.WINCH, 40, 0.6F, 0.7F)),
	PIT_CAGE(PartMove.liftsAtWork(-3, 15), MovingPart.NEAR, Voice.atWork(StructureSound.CHAIN, 40, 0.5F, 0.7F)),
	TROLLEY_FIRST(PartMove.slidesAtWork(0, 11, 40, 0.25), MovingPart.FAR,
		Voice.atWork(StructureSound.CHAIN, 45, 0.6F, 0.6F)),
	TROLLEY_SECOND(PartMove.slidesAtWork(0, -11, 47, 0.25), MovingPart.FAR,
		Voice.atWork(StructureSound.HAMMER, 55, 0.5F, 0.7F)),
	TROLLEY_THIRD(PartMove.slidesAtWork(0, 11, 53, 0.25), MovingPart.FAR,
		Voice.atWork(StructureSound.CHAIN, 50, 0.6F, 0.5F)),
	BALLOON_WINCH(PartMove.turnsAtWork(Axis.X, 3), MovingPart.NEAR, Voice.atWork(StructureSound.WINCH, 30, 0.5F, 0.9F)),
	ROOF_FAN(PartMove.turnsAtWork(Axis.Y, 1.2), MovingPart.NEAR),
	HALL_DOOR_LEFT(PartMove.opensAfterAnEvent(-4.5), MovingPart.FAR,
		Voice.onATrip(StructureSound.HALL_DOORS, 30, 0.8F, 0.6F)),
	HALL_DOOR_RIGHT(PartMove.opensAfterAnEvent(4.5), MovingPart.FAR),
	RADIO_DISHES(PartMove.flashes(0.5, BuildingShow::works), MovingPart.FAR),
	PAD_LIGHT(PartMove.flashes(1, BuildingShow::works), MovingPart.FAR),
	PAD_TONES(Voice.atWork(StructureSound.RADIO_TONES, 60, 0.5F, 0.8F)),
	SEARCH_LIGHT_STAND(PartMove.still(), MovingPart.FAR),
	SEARCH_LIGHT_LENS(PartMove.pointsAndShines(MovingPart.NORTH), MovingPart.FAR),
	SEARCH_LIGHT(PartMove.points(MovingPart.NORTH), MovingPart.FAR,
		List.of(new Limb(SEARCH_LIGHT_STAND), new Limb(SEARCH_LIGHT_LENS))),
	SIREN(Voice.atWork(StructureSound.AIR_SIREN, 90, 1F, 0.8F)),
	FIRE_BOWL_FLAME(PartMove.shownWhen(show -> show.activity() == Activity.ALARM), MovingPart.FAR),
	FIRE_BOWL(PartMove.still(), MovingPart.FAR, List.of(new Limb(FIRE_BOWL_FLAME))),
	MISSILE_FIRST(MovingPart.missile(1), MovingPart.FAR),
	MISSILE_SECOND(MovingPart.missile(2), MovingPart.FAR),
	MISSILE_THIRD(MovingPart.missile(3), MovingPart.FAR),
	MISSILE_FOURTH(MovingPart.missile(4), MovingPart.FAR),
	RAIL_FIRST(MovingPart.rail(1), MovingPart.FAR, List.of(new Limb(MISSILE_FIRST)), MovingPart.hydraulics()),
	RAIL_SECOND(MovingPart.rail(2), MovingPart.FAR, List.of(new Limb(MISSILE_SECOND)), MovingPart.hydraulics()),
	RAIL_THIRD(MovingPart.rail(3), MovingPart.FAR, List.of(new Limb(MISSILE_THIRD)), MovingPart.hydraulics()),
	RAIL_FOURTH(MovingPart.rail(4), MovingPart.FAR, List.of(new Limb(MISSILE_FOURTH)), MovingPart.hydraulics()),

	MARKET_NOISE(Voice.atWork(StructureSound.MARKET_VOICES, 70, 0.4F, 1F)),
	FOUNTAIN_NOISE(Voice.inPose(0, StructureSound.WATER, 60, 0.6F, 1.1F)),
	FORGE_NOISE(Voice.atWork(StructureSound.FORGE, 30, 1F, 0.8F)),
	STEEL_NOISE(Voice.atWork(StructureSound.STEEL_ROAR, 40, 1F, 0.5F),
		Voice.atWork(StructureSound.STEEL_POUR, 300, 0.7F, 0.5F)),
	GRINDSTONE_NOISE(Voice.atWork(StructureSound.GRINDSTONE, 90, 0.4F, 1.1F)),
	HAMMER_NOISE(Voice.atWork(StructureSound.HAMMER, 50, 0.3F, 1.2F)),
	RIVET_NOISE(Voice.atWork(StructureSound.RIVETS, 34, 0.3F, 1.5F)),
	FLARE_NOISE(Voice.atWork(StructureSound.FLARE, 40, 0.8F, 0.6F)),
	TURBINE_NOISE(Voice.atWork(StructureSound.TURBINE, 80, 1F, 0.7F)),
	RELAY_NOISE(Voice.atWork(StructureSound.RELAYS, 24, 0.3F, 1.6F)),
	PAGE_NOISE(Voice.atWork(StructureSound.PAGES, 110, 0.5F, 0.9F)),
	BUBBLE_NOISE(Voice.atWork(StructureSound.BUBBLES, 60, 0.7F, 1.2F)),
	WARD_NOISE(Voice.atWork(StructureSound.WATER, 100, 0.2F, 1.4F)),
	HORSE_NOISE(Voice.inPose(1, StructureSound.HORSES, 240, 0.4F, 1F)),
	TRAINING_NOISE(Voice.inPose(1, StructureSound.TRAINING, 36, 0.5F, 1.1F)),
	PLATFORM_NOISE(Voice.withPose(TownShow.TRAIN_DOCKED, StructureSound.PLATFORM_VOICES, 60, 0.4F, 1.1F));

	public static final int FAR = 128;
	public static final int NEAR = 64;
	private static final double NORTH = 180;
	private static final double RAIL_AT_REST = 60;
	private static final int RAIL_TICKS = 120;

	public record Limb(MovingPart part, double x, double y, double z) {
		private Limb(MovingPart part) {
			this(part, 0, 0, 0);
		}
	}

	private final PartMove move;
	private final int reach;
	private final List<Limb> limbs;
	private final List<Voice> voices;
	private final String name = name().toLowerCase(Locale.ROOT);

	MovingPart(PartMove move, int reach, List<Limb> limbs, Voice... voices) {
		this.move = move;
		this.reach = reach;
		this.limbs = limbs;
		this.voices = List.of(voices);
	}

	MovingPart(PartMove move, int reach, Voice... voices) {
		this(move, reach, List.of(), voices);
	}

	MovingPart(Voice... voices) {
		this(PartMove.still(), 0, voices);
	}

	private static PartMove rail(int number) {
		return PartMove.raised(Axis.X, RAIL_AT_REST, 0, show -> show.works() && show.pose() >= number).in(RAIL_TICKS);
	}

	private static PartMove missile(int number) {
		return rail(number).shownInPose(pose -> pose >= number);
	}

	private static Voice hydraulics() {
		return Voice.whileItRises(StructureSound.HYDRAULICS, 30, 0.8F, 0.5F);
	}

	public PartMove move() {
		return move;
	}

	public int reach() {
		return reach;
	}

	public List<Limb> limbs() {
		return limbs;
	}

	public List<Voice> voices() {
		return voices;
	}

	public boolean hasAShape() {
		return reach > 0;
	}

	public boolean glows() {
		return switch (this) {
			case TOWER_LIGHT, MAST_LIGHT, RADIO_DISHES, PAD_LIGHT, SEARCH_LIGHT_LENS, FIRE_BOWL_FLAME -> true;
			default -> false;
		};
	}

	@Override
	public String getSerializedName() {
		return name;
	}
}
