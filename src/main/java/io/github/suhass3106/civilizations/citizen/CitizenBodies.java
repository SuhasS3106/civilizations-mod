package io.github.suhass3106.civilizations.citizen;

import io.github.suhass3106.civilizations.military.body.SoldierBodies;
import io.github.suhass3106.civilizations.rail.RailCamps;
import io.github.suhass3106.civilizations.sim.BodyLimit;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Homes;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.JobAssigner;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.construction.BuilderDispatch;
import io.github.suhass3106.civilizations.sim.construction.NearWork;
import io.github.suhass3106.civilizations.sim.construction.SiteClaims;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import io.github.suhass3106.civilizations.world.TickSlot;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.ChunkPos;

public final class CitizenBodies {
	private static final int TICK_INTERVAL = 20;

	private final Map<Long, CitizenEntity> bodies = new HashMap<>();
	private final Map<Long, Integer> missingTicks = new HashMap<>();

	public static void register() {
		ServerEntityEvents.ENTITY_LOAD.register(CitizenBodies::load);
		ServerEntityEvents.ENTITY_UNLOAD.register(CitizenBodies::unload);
		ServerTickEvents.END_SERVER_TICK.register(CitizenBodies::tick);
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof CitizenEntity body && entity.level() instanceof ServerLevel level) {
				CivServer civ = CivServer.get(level.getServer());
				MessengerBodies.dropMessage(civ, level, body);
				die(civ, body);
			}
		});
	}

	private static long key(int villageId, int citizenId) {
		return ((long) villageId << 32) | (citizenId & 0xFFFFFFFFL);
	}

	public Optional<CitizenEntity> body(int villageId, int citizenId) {
		return Optional.ofNullable(bodies.get(key(villageId, citizenId)));
	}

	public void registerBody(CitizenEntity body) {
		bodies.put(key(body.villageId(), body.citizenId()), body);
	}

	private static Optional<Citizen> record(CivServer civ, int villageId, int citizenId) {
		return Villages.byId(civ.state(), villageId)
			.flatMap(v -> v.citizens.stream().filter(c -> c.id == citizenId).findFirst());
	}

	private static void load(Entity entity, ServerLevel level) {
		if (!(entity instanceof CitizenEntity body)) {
			return;
		}
		CivServer civ = CivServer.get(level.getServer());
		Optional<Citizen> record = record(civ, body.villageId(), body.citizenId());
		if (record.isEmpty() || record.get().dead) {
			body.discard();
			return;
		}
		CitizenBodies registry = civ.bodies();
		CitizenEntity known = registry.bodies.get(key(body.villageId(), body.citizenId()));
		if (known != null && known != body && !known.isRemoved()) {
			body.discard();
			return;
		}
		registry.registerBody(body);
		body.show(record.get());
	}

	private static void unload(Entity entity, ServerLevel level) {
		if (!(entity instanceof CitizenEntity body)) {
			return;
		}
		CivServer civ = CivServer.get(level.getServer());
		CitizenBodies registry = civ.bodies();
		long key = key(body.villageId(), body.citizenId());
		if (registry.bodies.get(key) != body) {
			return;
		}
		record(civ, body.villageId(), body.citizenId()).ifPresent(r -> storeTrade(civ, level, body, r));
		registry.bodies.remove(key);
	}

	private static void storeTrade(CivServer civ, ServerLevel level, CitizenEntity body, Citizen record) {
		if (body.job() != Job.TRADER) {
			return;
		}
		String encoded = TradeData.of(body).encode(level.registryAccess());
		if (!encoded.equals(record.tradeData)) {
			record.tradeData = encoded;
			civ.markDirty();
		}
	}

	private static void die(CivServer civ, CitizenEntity body) {
		civ.bodies().bodies.remove(key(body.villageId(), body.citizenId()));
		releaseNearWork(civ, body.villageId(), body.citizenId());
		record(civ, body.villageId(), body.citizenId()).ifPresent(record -> {
			record.dead = true;
			Villages.byId(civ.state(), body.villageId()).ifPresent(village -> {
				village.log(record.name + " died");
				Homes.assign(village);
				JobAssigner.assign(village);
			});
			civ.markDirty();
		});
	}

	public static void tick(MinecraftServer server) {
		if (!TickSlot.CITIZEN_BODIES.isDue(server.getTickCount(), TICK_INTERVAL)) {
			return;
		}
		CivServer civ = CivServer.get(server);
		ServerLevel level = server.overworld();
		Set<Long> selected = civ.bodies().select(civ, level);
		civ.bodies().syncBodies(civ, level, selected);
		civ.bodies().respawn(civ, level, selected);
	}

	private Set<Long> select(CivServer civ, ServerLevel level) {
		List<BodyLimit.Candidate> candidates = new ArrayList<>();
		Set<Long> inTheNether = new HashSet<>();
		Set<SoldierId> withTheArmy = SoldierBodies.withoutCitizenBody(civ.state());
		for (Village village : civ.state().villages) {
			boolean watched = BuilderDispatch.watched(level, civ, village);
			for (Citizen citizen : village.citizens) {
				if (!citizen.dead && !withTheArmy.contains(new SoldierId(village.id, citizen.id))) {
					long key = key(village.id, citizen.id);
					ServerLevel ownLevel = MessengerBodies.level(level, village.id, citizen.id);
					if (ownLevel != level) {
						if (MessengerBodies.place(ownLevel, village.id, citizen.id)
								.filter(ownLevel::isPositionEntityTicking).isPresent()) {
							inTheNether.add(key);
						}
						continue;
					}
					candidates.add(new BodyLimit.Candidate(key, position(level, village, citizen, bodies.get(key)),
						watched && citizen.townBuilder()));
				}
			}
		}
		List<Pos> players = level.players().stream().map(p -> Positions.toPos(p.blockPosition())).toList();
		Set<Long> selected = new HashSet<>(
			BodyLimit.select(candidates, players, bodies.keySet(), civ.kingdomSettings().bodyLimit()));
		selected.addAll(inTheNether);
		return selected;
	}

	private static Pos position(ServerLevel level, Village village, Citizen citizen, CitizenEntity body) {
		if (body != null) {
			return Positions.toPos(body.blockPosition());
		}
		return MessengerBodies.place(level, village.id, citizen.id).map(Positions::toPos)
			.or(() -> railEdge(level, citizen).map(edge -> Positions.toPos(RailCamps.spot(level, edge))))
			.or(() -> CitizenBeds.home(village, citizen).map(Building::origin))
			.orElse(village.centre);
	}

	private void syncBodies(CivServer civ, ServerLevel overworld, Set<Long> selected) {
		for (CitizenEntity body : new ArrayList<>(bodies.values())) {
			ServerLevel level = body.level() instanceof ServerLevel own ? own : overworld;
			Optional<Citizen> record = record(civ, body.villageId(), body.citizenId());
			if (record.isEmpty() || record.get().dead) {
				releaseNearWork(civ, body.villageId(), body.citizenId());
				poof(level, body);
				body.discard();
				continue;
			}
			if (!selected.contains(key(body.villageId(), body.citizenId()))
					|| outOfPlace(civ, level, body, record.get())) {
				releaseNearWork(civ, body.villageId(), body.citizenId());
				body.discard();
				continue;
			}
			storeTrade(civ, level, body, record.get());
			body.show(record.get());
			if (body.job() == Job.TRADER) {
				restockDaily(level, body);
			}
		}
	}

	private static void releaseNearWork(CivServer civ, int villageId, int citizenId) {
		SiteClaims claims = civ.siteClaims().get(villageId);
		if (claims != null) {
			claims.release(citizenId);
		}
		for (Map.Entry<Integer, NearWork> entry : civ.railNearWork().entrySet()) {
			if (civ.state().rail.edge(entry.getKey()).filter(e -> e.ownerVillageId == villageId).isPresent()) {
				entry.getValue().release(citizenId);
			}
		}
	}

	private static Optional<RailEdge> railEdge(ServerLevel level, Citizen citizen) {
		if (!citizen.railBuilder()) {
			return Optional.empty();
		}
		return CivServer.get(level.getServer()).state().rail.edge(citizen.railEdgeId);
	}

	private static boolean outOfPlace(CivServer civ, ServerLevel level, CitizenEntity body, Citizen record) {
		boolean strayed = MessengerBodies.isOutOfPlace(level, body);
		if (strayed || body.carriesMessage()) {
			return strayed;
		}
		Optional<RailEdge> railEdge = railEdge(level, record);
		if (railEdge.isPresent()) {
			BlockPos camp = RailCamps.spot(level, railEdge.get());
			return body.distanceToSqr(camp.getX() + 0.5, camp.getY(), camp.getZ() + 0.5)
				> (double) RailCamps.MAX_DISTANCE * RailCamps.MAX_DISTANCE;
		}
		if (record.job != Job.BUILDER) {
			return false;
		}
		return Villages.byId(civ.state(), body.villageId()).filter(v -> {
			double reach = v.buildRadius + RailCamps.MAX_DISTANCE;
			double dx = body.getX() - v.centre.x();
			double dz = body.getZ() - v.centre.z();
			return dx * dx + dz * dz > reach * reach;
		}).isPresent();
	}

	private static void poof(ServerLevel level, CitizenEntity body) {
		level.sendParticles(ParticleTypes.POOF, body.getX(), body.getY() + 1, body.getZ(), 8, 0.3, 0.5, 0.3, 0.02);
	}

	private static void restockDaily(ServerLevel level, CitizenEntity body) {
		long day = level.getGameTime() / Simulation.DAY_TICKS;
		if (body.lastRestockDay() < 0) {
			body.markRestocked(day);
		} else if (day > body.lastRestockDay()) {
			body.restock();
			body.markRestocked(day);
		}
	}

	private void respawn(CivServer civ, ServerLevel overworld, Set<Long> selected) {
		List<Village> villages = civ.state().villages.stream()
			.sorted(Comparator.comparingInt(v -> v.id))
			.toList();
		for (Village village : villages) {
			for (Citizen citizen : village.citizens) {
				long key = key(village.id, citizen.id);
				if (citizen.dead || bodies.containsKey(key) || !selected.contains(key)) {
					missingTicks.remove(key);
					continue;
				}
				ServerLevel level = MessengerBodies.level(overworld, village.id, citizen.id);
				BlockPos spot = spot(level, village, citizen);
				if (!level.areEntitiesLoaded(ChunkPos.pack(spot))) {
					continue;
				}
				int missing = missingTicks.merge(key, TICK_INTERVAL, Integer::sum);
				if (missing >= civ.bodyRespawnDelayTicks()) {
					missingTicks.remove(key);
					spawn(level, village, citizen, spot);
				}
			}
		}
	}

	public static BlockPos spot(ServerLevel level, Village village, Citizen citizen) {
		Optional<BlockPos> message = MessengerBodies.place(level, village.id, citizen.id);
		if (message.isPresent()) {
			return message.get();
		}
		Optional<RailEdge> railEdge = railEdge(level, citizen);
		if (railEdge.isPresent()) {
			return RailCamps.spot(level, railEdge.get());
		}
		return CitizenBeds.bed(level, village, citizen)
			.orElseGet(() -> SpawnSpots.onGround(level, Positions.toBlockPos(village.centre), CivEntities.CITIZEN));
	}

	public static boolean spotLoaded(ServerLevel level, Village village, Citizen citizen) {
		return loaded(level, Positions.toBlockPos(village.centre), SpawnSpots.MAX_RING + 2)
			&& CitizenBeds.home(village, citizen)
				.map(b -> loaded(level, Positions.toBlockPos(b.origin()), CitizenBeds.searchRadius(b) + 1))
				.orElse(true);
	}

	private static boolean loaded(ServerLevel level, BlockPos centre, int radius) {
		for (int cx = (centre.getX() - radius) >> 4; cx <= (centre.getX() + radius) >> 4; cx++) {
			for (int cz = (centre.getZ() - radius) >> 4; cz <= (centre.getZ() + radius) >> 4; cz++) {
				if (level.getChunkSource().getChunkNow(cx, cz) == null) {
					return false;
				}
			}
		}
		return true;
	}

	private static void spawn(ServerLevel level, Village village, Citizen citizen, BlockPos spot) {
		CitizenEntity body = CivEntities.CITIZEN.create(level, EntitySpawnReason.EVENT);
		body.bind(village.id, citizen.id);
		body.setPos(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
		body.setPersistenceRequired();
		level.addFreshEntity(body);
	}

}
