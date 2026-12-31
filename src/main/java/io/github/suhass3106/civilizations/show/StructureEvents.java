package io.github.suhass3106.civilizations.show;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.construction.TownBell;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Time;
import io.github.suhass3106.civilizations.sim.show.Activity;
import io.github.suhass3106.civilizations.sim.show.BuildingShow;
import io.github.suhass3106.civilizations.sim.show.TownShow;
import io.github.suhass3106.civilizations.sim.show.WorkHours;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.state.BlockState;

final class StructureEvents {
	private static final int ALARM_STROKES = 12;
	private static final int SOLEMN_STROKES = 5;
	private static final int SOLEMN_PAUSE = 3;
	private static final int FIRST_LEVEL_WITH_A_CLOCK = 3;
	private static final long NOON = 6000;
	private static final int SOUND_HEIGHT = 3;

	private static final class Strokes {
		private final BlockPos bell;
		private final int pause;
		private int left;
		private int wait;

		private Strokes(BlockPos bell, int left, int pause) {
			this.bell = bell;
			this.left = left;
			this.pause = pause;
		}
	}

	private static final List<Strokes> STROKES = new ArrayList<>();

	private StructureEvents() {
	}

	static void forget() {
		STROKES.clear();
	}

	static void step(ServerLevel level) {
		for (Strokes strokes : STROKES) {
			if (strokes.wait-- <= 0) {
				ring(level, strokes.bell, StructureSound.TOWN_BELL);
				strokes.left--;
				strokes.wait = strokes.pause - 1;
			}
		}
		STROKES.removeIf(strokes -> strokes.left <= 0);
	}

	static void timePassed(Building building, ShowLayout layout, BuildingShow show, long before, long now) {
		if (!layout.building().equals("town_hall") || show.isStopped()) {
			return;
		}
		boolean hasAClock = building.level() >= FIRST_LEVEL_WITH_A_CLOCK;
		if (passed(before, now, WorkHours.START) || hasAClock
				&& (passed(before, now, 0) || passed(before, now, NOON) || passed(before, now, WorkHours.NIGHT))) {
			strike(building, layout, 1, 1);
		}
	}

	static boolean passed(long before, long now, long moment) {
		long since = Math.floorMod(now - moment, Time.DAY);
		return now > before && since < now - before;
	}

	static void changed(ServerLevel level, Building building, ShowLayout layout, BuildingShow before, BuildingShow now) {
		if (now.isStopped()) {
			return;
		}
		boolean alarmStarts = now.activity() == Activity.ALARM && before.activity() != Activity.ALARM;
		int more = before.isStopped() ? 0 : now.pose() - before.pose();
		switch (layout.building()) {
			case "town_hall" -> {
				if (alarmStarts) {
					strike(building, layout, ALARM_STROKES, 1);
				} else if (more > 0) {
					strike(building, layout, SOLEMN_STROKES, SOLEMN_PAUSE);
				}
			}
			case "town_square" -> when(alarmStarts, () -> TownBell.at(level, building)
				.ifPresentOrElse(bell -> strike(Positions.toBlockPos(bell), ALARM_STROKES, 1),
					() -> strike(building, layout, ALARM_STROKES, 1)));
			case "army_camp", "field_camp", "outpost" ->
				when(alarmStarts, () -> play(level, building, StructureSound.ALARM_HORN, 1));
			case "hospital" -> when(more > 0, () -> bells(building, layout)
				.forEach(bell -> ring(level, bell, StructureSound.SMALL_BELL)));
			case "library", "laboratory" -> when(more > 0, () -> play(level, building, StructureSound.TOPIC_CHIME, 1));
			case "university" -> when(more > 0, () -> {
				play(level, building, StructureSound.TOPIC_CHIME, 1);
				bells(building, layout).forEach(bell -> ring(level, bell, StructureSound.SMALL_BELL));
			});
			case "train_station" -> station(level, building, layout, before.pose(), now.pose());
			case "shipyard" -> when(more > 0, () -> play(level, building, StructureSound.SHIP_HORN, 0.6F));
			case "telegraph_office" -> when(more > 0, () -> play(level, building, StructureSound.MORSE, 1.6F));
			case "portal_guard" -> when(more > 0, () -> play(level, building, StructureSound.PORTAL_GUARD, 0.5F));
			case "portal_building" -> when(more > 0, () -> play(level, building, StructureSound.PORTAL_WAVE, 0.8F));
			case "radar_station" -> when(more > 0 && now.works() && now.pose() / 360 > before.pose() / 360,
				() -> play(level, building, StructureSound.RADAR_PING, 1.4F));
			case "radio_mast" -> when(now.works() && !before.works(),
				() -> play(level, building, StructureSound.RADIO_TONES, 1.2F));
			case "missile_site" -> when(more > 0, () -> play(level, building, StructureSound.MISSILE_LOCK, 0.6F));
			default -> {
			}
		}
		if (layout.building().equals("missile_site") && more < 0) {
			play(level, building, StructureSound.MISSILE_LAUNCH, 0.6F);
		}
	}

	private static void when(boolean happens, Runnable event) {
		if (happens) {
			event.run();
		}
	}

	private static void station(ServerLevel level, Building building, ShowLayout layout, int before, int now) {
		int starts = now & ~before;
		if ((starts & TownShow.PLATFORM_BELL) != 0) {
			bells(building, layout).stream().limit(1).forEach(bell -> ring(level, bell, StructureSound.PLATFORM_BELL));
			play(level, building, StructureSound.PLATFORM_BELL, 1);
		}
		if (((now ^ before) & TownShow.SIGNAL_ARM_UP) != 0) {
			play(level, building, StructureSound.SIGNAL_LEVER, 0.7F);
		}
	}

	private static Collection<BlockPos> bells(Building building, ShowLayout layout) {
		return layout.bells().stream().map(bell -> place(building, bell)).toList();
	}

	private static BlockPos place(Building building, Pos relative) {
		Pos origin = building.origin();
		return new BlockPos(origin.x() + relative.x(), origin.y() + relative.y(), origin.z() + relative.z());
	}

	private static void strike(Building building, ShowLayout layout, int strokes, int pause) {
		bells(building, layout).stream().limit(1).forEach(bell -> strike(bell, strokes, pause));
	}

	private static void strike(BlockPos bell, int strokes, int pause) {
		if (STROKES.stream().noneMatch(s -> s.bell.equals(bell))) {
			STROKES.add(new Strokes(bell, strokes, pause));
		}
	}

	private static void ring(ServerLevel level, BlockPos bell, StructureSound sound) {
		if (!level.isLoaded(bell)) {
			return;
		}
		BlockState state = level.getBlockState(bell);
		if (state.getBlock() instanceof BellBlock) {
			Direction side = state.getValue(BellBlock.FACING);
			level.blockEvent(bell, state.getBlock(), BellBlock.EVENT_BELL_RING, side.get3DDataValue());
			play(level, bell, sound, 1);
		}
	}

	private static void play(ServerLevel level, Building building, StructureSound sound, float pitch) {
		int x = (int) Math.round(building.footprint().stream().mapToInt(Pos::x).average().orElse(building.origin().x()));
		int z = (int) Math.round(building.footprint().stream().mapToInt(Pos::z).average().orElse(building.origin().z()));
		play(level, new BlockPos(x, building.origin().y() + SOUND_HEIGHT, z), sound, pitch);
	}

	private static void play(ServerLevel level, BlockPos place, StructureSound sound, float pitch) {
		if (CivilizationsMod.CONFIG.structureSound()) {
			level.playSound(null, place, sound.event(), SoundSource.BLOCKS, 1, pitch);
		}
	}
}
