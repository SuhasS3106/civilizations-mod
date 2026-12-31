package io.github.suhass3106.civilizations.rail;

import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.train.CarKind;
import io.github.suhass3106.civilizations.sim.rail.train.Service;
import io.github.suhass3106.civilizations.sim.rail.train.TrainState;
import io.github.suhass3106.civilizations.train.TrainEntity;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.TestCleanup;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;

final class TrainLine {
	static final int FAR_X = 1 << 14;
	static final double PLATFORM = 60;
	static final double FRONT_CAR_CHUNK_OFFSET = 2;

	final GameTestHelper h;
	final RailEdge platform;
	final TrainState train;
	final int chunkX;
	final int chunkZ;
	final double y;
	final double z;

	private TrainLine(GameTestHelper h, RailEdge platform, TrainState train, int chunkX, int chunkZ, double y, double z) {
		this.h = h;
		this.platform = platform;
		this.train = train;
		this.chunkX = chunkX;
		this.chunkZ = chunkZ;
		this.y = y;
		this.z = z;
	}

	static CivServer civ(GameTestHelper h) {
		return CivServer.get(h.getLevel().getServer());
	}

	static TrainLine far(GameTestHelper h, int slot, List<CarKind> cars, boolean forceRearChunk) {
		BlockPos base = h.absolutePos(BlockPos.ZERO);
		int chunkX = (FAR_X >> 4) + slot * 8;
		int chunkZ = base.getZ() >> 4;
		double y = base.getY() + 2;
		double z = (chunkZ << 4) + 8.5;
		double frontCentre = cars.get(0).length() / 2;
		double x0 = (chunkX << 4) + FRONT_CAR_CHUNK_OFFSET - (sum(cars) - frontCentre);
		RailNetwork network = civ(h).state().rail;
		RailEdge platform = new RailEdge(network.newId(), EdgeKind.THROAT, -1, -1, List.of(CubicBezier3D.line(
			new Vec3d(x0 + PLATFORM, y, z), new Vec3d(x0, y, z))));
		platform.status = EdgeStatus.ACTIVE;
		platform.builtDistance = platform.length();
		network.edges.add(platform);
		TrainState train = new TrainState(network.newId(), -100 - slot, Service.NONE, -1, cars);
		train.platformEdgeId = platform.id;
		network.trains.add(train);
		ServerLevel level = h.getLevel();
		int rearChunks = (int) Math.ceil(sum(cars) / 16);
		level.setChunkForced(chunkX, chunkZ, true);
		if (forceRearChunk) {
			for (int back = 1; back <= rearChunks; back++) {
				level.setChunkForced(chunkX - back, chunkZ, true);
			}
		}
		TrainLine line = new TrainLine(h, platform, train, chunkX, chunkZ, y, z);
		TestCleanup.onFinish(h, () -> {
			network.trains.remove(train);
			network.edges.remove(platform);
			line.entities().forEach(TrainEntity::discard);
			for (int back = 0; back <= rearChunks; back++) {
				level.setChunkForced(chunkX - back, chunkZ, false);
			}
		});
		return line;
	}

	private static double sum(List<CarKind> cars) {
		return cars.stream().mapToDouble(CarKind::length).sum();
	}

	boolean frontTicking() {
		return h.getLevel().isPositionEntityTicking(new BlockPos((chunkX << 4) + 2, (int) y, (int) z));
	}

	boolean rearTicking() {
		return h.getLevel().isPositionEntityTicking(new BlockPos((chunkX << 4) - 8, (int) y, (int) z));
	}

	AABB area() {
		return new AABB((chunkX << 4) - 48, y - 4, z - 8, (chunkX << 4) + 48, y + 8, z + 8);
	}

	List<TrainEntity> entities() {
		return h.getLevel().getEntitiesOfClass(TrainEntity.class, area(), e -> e.trainId() == train.id && e.isAlive());
	}
}
