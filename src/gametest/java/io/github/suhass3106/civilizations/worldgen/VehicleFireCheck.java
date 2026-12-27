package io.github.suhass3106.civilizations.worldgen;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.military.bench.TickSections;
import io.github.suhass3106.civilizations.military.craft.BallProjectile;
import io.github.suhass3106.civilizations.military.craft.CraftBody;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.CraftShape;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.world.SettlementSite;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

final class VehicleFireCheck {
	static final String NAME = "vehicleFire";

	private static final int VEHICLES = 30;
	private static final int KINGDOMS = 20;
	private static final int SETTLE_TICKS = 600;
	private static final int PHASE_TICKS = 1200;
	private static final int PHASES = 3;
	private static final int FIRE_PHASE = 1;
	private static final double MOST_EXTRA_MS = 5;
	private static final int GENERATED_RADIUS = 112;
	private static final double RING = 60;
	private static final double HEIGHT = 30;
	private static final double BARREL = 6;
	private static final int TOWN = 35;

	private final CheckContext context;
	private final Runnable done;
	private final long[][] samples = new long[PHASES][PHASE_TICKS];
	private final List<CraftBody> vehicles = new ArrayList<>();
	private final Random random = new Random(1);
	private SettlementSite town;
	private WeaponType gun;
	private ServerPlayer player;
	private long tickStartNs;
	private int tickCount;
	private int shots;
	private boolean finished;

	private VehicleFireCheck(CheckContext context, Runnable done) {
		this.context = context;
		this.done = done;
	}

	static void start(CheckContext context, Runnable done) {
		VehicleFireCheck check = new VehicleFireCheck(context, done);
		check.setup();
		ServerTickEvents.START_SERVER_TICK.register(server -> check.tickStartNs = System.nanoTime());
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level == context.level()) {
				check.fire();
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> check.afterServerTick());
	}

	private void setup() {
		ServerLevel level = context.level();
		town = SettlementChecks.site(context, true, 0, 0);
		context.generate(town.x(), town.z(), GENERATED_RADIUS);
		BenchSupport.foundKingdoms(level, KINGDOMS);
		player = BenchSupport.player(level, town.x() + 2.5, town.surfaceY() + 1, town.z() + 0.5);
		gun = CivilizationsMod.MILITARY.catalog().weapon("civilizations:battle_tank_gun").orElseThrow();
		CraftShape shape = CraftShape.of(CivilizationsMod.MILITARY.catalog().unit("civilizations:battle_tank").orElseThrow());
		for (int i = 0; i < VEHICLES; i++) {
			double angle = 2 * Math.PI * i / VEHICLES;
			Vec3d place = new Vec3d(town.x() + RING * Math.cos(angle), town.surfaceY() + HEIGHT,
				town.z() + RING * Math.sin(angle));
			vehicles.add(CraftBody.spawn(level, shape, CraftMotion.at(place, 0)).orElseThrow());
		}
	}

	private int phase() {
		return (tickCount - SETTLE_TICKS) / PHASE_TICKS;
	}

	private void fire() {
		if (finished || tickCount < SETTLE_TICKS || phase() != FIRE_PHASE) {
			return;
		}
		for (int i = 0; i < VEHICLES; i++) {
			if ((tickCount + i * gun.meanInterval() / VEHICLES) % gun.meanInterval() == 0) {
				CraftBody vehicle = vehicles.get(i);
				int x = town.x() + random.nextInt(2 * TOWN + 1) - TOWN;
				int z = town.z() + random.nextInt(2 * TOWN + 1) - TOWN;
				Vec3 target = new Vec3(x + 0.5, context.level().getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 0.5, z + 0.5);
				Vec3 way = target.subtract(vehicle.position()).normalize();
				BallProjectile.launch(context.level(), vehicle.position().add(way.scale(BARREL)), target, gun, vehicle);
				shots++;
			}
		}
	}

	private void afterServerTick() {
		if (finished || tickStartNs == 0) {
			return;
		}
		if (tickCount >= SETTLE_TICKS) {
			samples[phase()][(tickCount - SETTLE_TICKS) % PHASE_TICKS] = System.nanoTime() - tickStartNs;
		}
		tickCount++;
		if (tickCount == SETTLE_TICKS + PHASES * PHASE_TICKS) {
			report();
		}
	}

	private void report() {
		finished = true;
		int damaged = CivServer.get(context.level().getServer()).state().military.records.siegeDamage.structures.size();
		vehicles.forEach(CraftBody::discard);
		context.level().getServer().getPlayerList().remove(player);
		double[] p95 = Arrays.stream(samples).mapToDouble(phase -> TickSections.percentile(phase, 95)).toArray();
		double extra = p95[FIRE_PHASE] - Math.min(p95[0], p95[2]);
		boolean isGood = extra <= MOST_EXTRA_MS && damaged > 0;
		context.report().add(String.format(Locale.ROOT,
			"%s %s: %d vehicles, %d shots, %d damaged structures: total p95 %.2f ms before, %.2f ms with the shots, "
				+ "%.2f ms after; %.2f ms more; longest tick with the shots %.2f ms",
			isGood ? "PASS" : "FAIL", NAME, VEHICLES, shots, damaged, p95[0], p95[FIRE_PHASE], p95[2], extra,
			TickSections.percentile(samples[FIRE_PHASE], 100)));
		done.run();
	}
}
