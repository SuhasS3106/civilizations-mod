package io.github.suhass3106.civilizations.worldgen;

import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

final class FlightCheck {
	private static final String NAME = "flightSpeed";
	private static final List<Double> SPEEDS = List.of(1.0, 1.5, 2.0, 2.5, 3.0);
	private static final int FLIGHTS = Integer.getInteger("civilizations.flightCheck.flights", 5);
	private static final int LENGTH = 5000;
	private static final int VIEW_DISTANCE = 12;
	private static final int CHUNKS_AHEAD = 4;
	private static final int LANE_WIDTH = 1500;
	private static final int FIRST_LANE_X = 4000;
	private static final int START_Z = 4000;
	private static final double HEIGHT = 200;
	private static final int SETTLE_TICKS = 200;
	private static final long TICK_NANOSECONDS = 50_000_000;

	private final CheckContext context;
	private final Runnable done;
	private final ServerLevel level;
	private ServerPlayer player;
	private long tickEnds;
	private int flight;
	private int waited;
	private double flown;
	private int ticks;
	private int late;
	private int longestLate;
	private int lateNow;
	private int slowTicks;
	private double highestSafe;
	private boolean everyLowerSpeedIsSafe = true;
	private int lateAtThisSpeed;
	private boolean finished;

	private FlightCheck(CheckContext context, Runnable done) {
		this.context = context;
		this.done = done;
		this.level = context.level();
	}

	static void register() {
		WorldgenCheck.registerNamedBench(NAME, FlightCheck::start);
	}

	private static void start(CheckContext context, Runnable done) {
		FlightCheck check = new FlightCheck(context, done);
		check.setup();
		ServerTickEvents.END_SERVER_TICK.register(check::afterTick);
	}

	private void setup() {
		level.getServer().getPlayerList().setViewDistance(VIEW_DISTANCE);
		player = BenchSupport.player(level, laneX(), HEIGHT, START_Z);
		player.setNoGravity(true);
		tickEnds = System.nanoTime() + TICK_NANOSECONDS;
	}

	private double speed() {
		return SPEEDS.get(flight / FLIGHTS);
	}

	private double laneX() {
		return FIRST_LANE_X + flight * LANE_WIDTH + 0.5;
	}

	private void afterTick(MinecraftServer server) {
		if (finished) {
			return;
		}
		keepRealTime(server);
		if (waited < SETTLE_TICKS || flown == 0 && !landAheadIsReady()) {
			waited++;
			place(0);
			return;
		}
		flown += speed();
		place(flown);
		count();
		if (flown >= LENGTH) {
			endFlight();
		}
	}

	private void keepRealTime(MinecraftServer server) {
		long now = System.nanoTime();
		if (now > tickEnds) {
			slowTicks += flown > 0 ? 1 : 0;
			tickEnds = now + TICK_NANOSECONDS;
			return;
		}
		long end = tickEnds;
		server.managedBlock(() -> System.nanoTime() >= end);
		tickEnds = end + TICK_NANOSECONDS;
	}

	private void place(double along) {
		player.snapTo(laneX(), HEIGHT, START_Z + along, 0, 0);
		level.getChunkSource().move(player);
	}

	private boolean landAheadIsReady() {
		int chunkX = player.chunkPosition().x();
		int chunkZ = player.chunkPosition().z();
		for (int ahead = 1; ahead <= CHUNKS_AHEAD; ahead++) {
			if (!level.hasChunk(chunkX, chunkZ + ahead)) {
				return false;
			}
		}
		return true;
	}

	private void count() {
		ticks++;
		if (landAheadIsReady()) {
			lateNow = 0;
			return;
		}
		late++;
		lateNow++;
		longestLate = Math.max(longestLate, lateNow);
	}

	private void endFlight() {
		context.note(String.format(Locale.ROOT,
			"speed %.1f, flight %d: %d ticks, %d ticks without the next %d chunks, longest %d, %d slow ticks",
			speed(), flight % FLIGHTS + 1, ticks, late, CHUNKS_AHEAD, longestLate, slowTicks));
		lateAtThisSpeed += late;
		if (flight % FLIGHTS == FLIGHTS - 1) {
			judgeSpeed();
		}
		flight++;
		flown = 0;
		waited = 0;
		ticks = 0;
		late = 0;
		longestLate = 0;
		lateNow = 0;
		slowTicks = 0;
		if (flight == FLIGHTS * SPEEDS.size()) {
			report();
		}
	}

	private void judgeSpeed() {
		everyLowerSpeedIsSafe &= lateAtThisSpeed == 0;
		if (everyLowerSpeedIsSafe) {
			highestSafe = speed();
		}
		lateAtThisSpeed = 0;
	}

	private void report() {
		finished = true;
		level.getServer().getPlayerList().remove(player);
		String result = String.format(Locale.ROOT, "highest speed that is always safe: %.1f blocks each tick",
			highestSafe);
		if (highestSafe == 0) {
			context.fail(result);
		} else {
			context.report().add("PASS " + NAME + ": " + result);
		}
		done.run();
	}
}
