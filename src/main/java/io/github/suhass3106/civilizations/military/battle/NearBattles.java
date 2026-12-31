package io.github.suhass3106.civilizations.military.battle;

import io.github.suhass3106.civilizations.military.LevelGround;
import io.github.suhass3106.civilizations.military.body.SoldierArrow;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.battle.BattleReport;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.military.news.BattleNews;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Vectors;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class NearBattles {
	public static final double FAIR_DISTANCE = 64;
	public static final int ARROW_TICKS = 40;
	private static final int RADIUS = 32;
	private static final int MARGIN = 32;
	private static final int CHUNK = 16;
	private static final double CLOSE_PLAYER = 96;
	private static final int INTERVAL = 10;
	private static final int STEP_TICKS = 20;
	private static final double TELEPORT = 32;
	public static final int ARRIVAL_TICKS = 100;
	private static final double EYES = 1.6;

	private static final class Near {
		private final Set<SoldierId> front = new HashSet<>();
		private boolean fought;
		private long waitsSince = Long.MIN_VALUE;
		private int lastDead = -1;
		private double lastHealth = -1;
	}

	private record Seen(Vec3 position, long arrivedAt) {
	}

	private final Map<Integer, Near> battles = new HashMap<>();
	private final Map<UUID, Seen> players = new HashMap<>();

	public static boolean active(MinecraftServer server, Battle battle) {
		ServerLevel level = server.overworld();
		if (!isActive(level, battle.place)) {
			return false;
		}
		if (level.players().stream().anyMatch(player -> !player.isSpectator()
				&& Vectors.of(player.position()).horizontalDistance(battle.place) <= CLOSE_PLAYER)) {
			return true;
		}
		int reach = RADIUS + MARGIN;
		for (int dx = -reach; dx <= reach; dx += CHUNK) {
			for (int dz = -reach; dz <= reach; dz += CHUNK) {
				if (!isActive(level, battle.place.add(new Vec3d(dx, 0, dz)))) {
					return false;
				}
			}
		}
		return true;
	}

	private static boolean isActive(ServerLevel level, Vec3d place) {
		return level.isPositionEntityTicking(BlockPos.containing(place.x(), place.y(), place.z()));
	}

	public boolean isInFront(SoldierId soldier) {
		for (Near near : battles.values()) {
			if (near.front.contains(soldier)) {
				return true;
			}
		}
		return false;
	}

	boolean hasFought(Battle battle) {
		Near near = battles.get(battle.id);
		return near != null && near.fought;
	}

	void begin(CivServer civ, Battle battle) {
		battles.computeIfAbsent(battle.id, id -> new Near());
		chooseTheFront(civ, battle);
	}

	void end(Battle battle) {
		battles.remove(battle.id);
	}

	private void chooseTheFront(CivServer civ, Battle battle) {
		Set<SoldierId> front = battles.get(battle.id).front;
		front.clear();
		for (int side = 0; side < 2; side++) {
			Battles.front(civ.state(), CivServer.battleRules(), battle, side,
				id -> civ.soldierBodies().body(id).isPresent()).forEach(soldier -> front.add(soldier.id));
		}
	}

	public void tick(MinecraftServer server, CivServer civ) {
		CivWorldState state = civ.state();
		ServerLevel level = server.overworld();
		long now = level.getGameTime();
		watchThePlayers(level, now);
		battles.keySet().removeIf(id -> state.military.battles.stream().noneMatch(battle -> battle.id == id));
		for (Battle battle : List.copyOf(state.military.battles)) {
			if (battle.near) {
				fight(server, civ, battle, now);
			} else if (Math.floorMod(now + battle.id, INTERVAL) == 0 && active(server, battle)) {
				Handover.toNear(server, battle);
			}
		}
	}

	private void fight(MinecraftServer server, CivServer civ, Battle battle, long now) {
		ServerLevel level = server.overworld();
		if (!battles.containsKey(battle.id)) {
			if (isActive(level, battle.place)) {
				Handover.toNear(server, battle);
			} else {
				Handover.toFar(server, battle);
			}
			return;
		}
		Near near = battles.get(battle.id);
		if (!isActive(level, battle.place)) {
			leave(server, battle, near, now);
			return;
		}
		near.fought = true;
		near.waitsSince = Long.MIN_VALUE;
		if (Math.floorMod(now + battle.id, STEP_TICKS) == 0) {
			civ.markDirty();
			boolean quiet = isQuiet(civ, battle, near);
			Optional<BattleReport> report = Battles.settleNear(civ.state(), battle, quiet, civ.state().lastTick);
			if (report.isPresent()) {
				BattleNews.ended(civ.state(), CivServer.battleRules().catalog(), battle, report.get(), civ.state().lastTick);
				battles.remove(battle.id);
				return;
			}
		}
		if (Math.floorMod(now + battle.id, INTERVAL) == 0) {
			chooseTheFront(civ, battle);
			bringTheReserve(civ, level, battle);
		}
	}

	private static boolean isQuiet(CivServer civ, Battle battle, Near near) {
		int dead = battle.dead.size();
		double health = 0;
		for (int side = 0; side < 2; side++) {
			for (Soldier soldier : Battles.soldiers(civ.state(), battle, side)) {
				health += soldier.healthPart;
			}
		}
		boolean quiet = near.lastDead == dead && Math.abs(near.lastHealth - health) < 1e-6;
		near.lastDead = dead;
		near.lastHealth = health;
		return quiet;
	}

	private static void leave(MinecraftServer server, Battle battle, Near near, long now) {
		if (near.waitsSince == Long.MIN_VALUE) {
			near.waitsSince = now;
		}
		List<SoldierArrow> flying = flying(server.overworld(), battle);
		if (flying.isEmpty() || now - near.waitsSince >= ARROW_TICKS) {
			flying.forEach(SoldierArrow::discard);
			Handover.toFar(server, battle);
		}
	}

	private static List<SoldierArrow> flying(ServerLevel level, Battle battle) {
		AABB area = AABB.ofSize(Vectors.of(battle.place), 2 * CLOSE_PLAYER, 2 * CLOSE_PLAYER, 2 * CLOSE_PLAYER);
		return level.getEntitiesOfClass(SoldierArrow.class, area, SoldierArrow::isFlying);
	}

	private void watchThePlayers(ServerLevel level, long now) {
		Set<UUID> here = new HashSet<>();
		for (ServerPlayer player : level.players()) {
			here.add(player.getUUID());
			Seen before = players.get(player.getUUID());
			boolean arrived = before == null || before.position.distanceTo(player.position()) > TELEPORT;
			players.put(player.getUUID(), new Seen(player.position(), arrived ? now : before.arrivedAt));
		}
		players.keySet().retainAll(here);
	}

	private List<Vec3d> playersWhoCameOnFoot(ServerLevel level) {
		long now = level.getGameTime();
		return level.players().stream()
			.filter(player -> !player.isSpectator())
			.filter(player -> players.containsKey(player.getUUID())
				&& now - players.get(player.getUUID()).arrivedAt > ARRIVAL_TICKS)
			.map(player -> Vectors.of(player.position()))
			.toList();
	}

	void keepAwayFromPlayers(CivServer civ, ServerLevel level, Battle battle) {
		List<Vec3d> onFoot = playersWhoCameOnFoot(level);
		if (onFoot.isEmpty()) {
			return;
		}
		for (int side = 0; side < 2; side++) {
			Vec3d outwards = Handover.outwards(civ.state(), battle, side);
			for (Soldier soldier : Battles.soldiers(civ.state(), battle, side)) {
				if (civ.soldierBodies().body(soldier.id).isEmpty()) {
					Vec3d place = BodyPlaces.awayFrom(soldier.position, outwards, onFoot, FAIR_DISTANCE,
						candidate -> isActive(level, candidate));
					if (!place.equals(soldier.position)) {
						soldier.position = Handover.onGround(level, place);
					}
				}
			}
		}
	}

	private void bringTheReserve(CivServer civ, ServerLevel level, Battle battle) {
		Set<SoldierId> front = battles.get(battle.id).front;
		for (int side = 0; side < 2; side++) {
			List<Soldier> own = Battles.able(civ.state(), battle, side);
			List<Soldier> coming = own.stream()
				.filter(soldier -> front.contains(soldier.id) && civ.soldierBodies().body(soldier.id).isEmpty())
				.toList();
			List<Soldier> there = own.stream()
				.filter(soldier -> civ.soldierBodies().body(soldier.id).isPresent()).toList();
			if (coming.isEmpty() || there.isEmpty()) {
				continue;
			}
			Vec3d outwards = Handover.outwards(civ.state(), battle, side);
			Vec3d behind = Armies.middle(there).orElseThrow().add(outwards.scale(Handover.SUPPORT_DEPTH));
			Vec3d entrance = BodyPlaces.entrance(behind, outwards, place -> isHidden(level, place),
				place -> isActive(level, place));
			List<Vec3d> places = BodyPlaces.rows(entrance, outwards, 0, coming.size());
			for (int i = 0; i < coming.size(); i++) {
				coming.get(i).position = Handover.onGround(level, places.get(i));
			}
		}
	}

	public static boolean isHidden(ServerLevel level, Vec3d place) {
		LevelGround ground = new LevelGround(level);
		Vec3 eyes = Vectors.of(Handover.onGround(level, place)).add(0, EYES, 0);
		double sight = SectionPos.sectionToBlockCoord(level.getServer().getPlayerList().getViewDistance());
		return level.players().stream().filter(player -> !player.isSpectator())
			.filter(player -> player.getEyePosition().closerThan(eyes, sight))
			.noneMatch(player -> ground.free(player.getEyePosition(), eyes));
	}
}
