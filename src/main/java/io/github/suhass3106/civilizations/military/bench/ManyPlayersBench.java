package io.github.suhass3106.civilizations.military.bench;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.command.ArmyCommands;
import io.github.suhass3106.civilizations.persist.StateCodecs;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.Appointment;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Role;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class ManyPlayersBench {
	public static final int PLAYERS = 8;
	public static final int PLAYER_KINGDOMS = 4;
	public static final int NPC_KINGDOMS = 20;
	public static final int NEAR_BATTLES = 2;
	public static final int NEAR_SOLDIERS_EACH_SIDE = 100;
	public static final int NEAR_APART_BLOCKS = 2_000;
	public static final int FAR_BATTLES = 10;
	public static final int FAR_SOLDIERS_EACH_SIDE = 40;
	public static final int WARMUP_TICKS = 100;
	public static final int PEACE_TICKS = 600;
	public static final int RUN_TICKS = 6_000;
	public static final int RUNS = 5;
	public static final int TICKS_PER_SECOND = 20;
	public static final double LIMIT_P95_MS = 16.7;
	public static final double LIMIT_MAX_MS = 100.0;
	public static final double LIMIT_BATTLE_KB_PER_SEC = 60.0;
	public static final double LIMIT_PEACE_KB_PER_SEC = 5.0;
	private static final String UNIT = "civilizations:swordsman";
	private static final double BYTES_PER_KB = 1000.0;

	public record RunResult(int run, double p50Ms, double p95Ms, double maxMs, double battleKbPerPlayerSec) {
	}

	public record Summary(List<RunResult> runs, double peaceKbPerPlayerSec, long compressedSaveBytes) {
		public double overallP50Ms() {
			return runs.stream().mapToDouble(RunResult::p50Ms).average().orElse(0);
		}

		public double overallP95Ms() {
			return runs.stream().mapToDouble(RunResult::p95Ms).max().orElse(0);
		}

		public double overallMaxMs() {
			return runs.stream().mapToDouble(RunResult::maxMs).max().orElse(0);
		}

		public double overallBattleKbPerPlayerSec() {
			return runs.stream().mapToDouble(RunResult::battleKbPerPlayerSec).average().orElse(0);
		}

		public List<String> overLimit() {
			List<String> items = new ArrayList<>();
			if (overallP95Ms() >= LIMIT_P95_MS) {
				items.add(String.format(Locale.ROOT,
					"mod tick p95 %.3f ms exceeds limit %.1f ms", overallP95Ms(), LIMIT_P95_MS));
			}
			if (overallMaxMs() >= LIMIT_MAX_MS) {
				items.add(String.format(Locale.ROOT,
					"max mod tick %.3f ms exceeds limit %.1f ms", overallMaxMs(), LIMIT_MAX_MS));
			}
			if (overallBattleKbPerPlayerSec() >= LIMIT_BATTLE_KB_PER_SEC) {
				items.add(String.format(Locale.ROOT,
					"battle network %.2f kB/player/s exceeds limit %.1f kB/s",
					overallBattleKbPerPlayerSec(), LIMIT_BATTLE_KB_PER_SEC));
			}
			if (peaceKbPerPlayerSec >= LIMIT_PEACE_KB_PER_SEC) {
				items.add(String.format(Locale.ROOT,
					"peace network %.2f kB/player/s exceeds limit %.1f kB/s",
					peaceKbPerPlayerSec, LIMIT_PEACE_KB_PER_SEC));
			}
			return items;
		}
	}

	private final List<Kingdom> playerKingdoms = new ArrayList<>();
	private final List<Kingdom> npcKingdoms = new ArrayList<>();
	private final List<Integer> nearBattleIds = new ArrayList<>();
	private final List<Integer> farBattleIds = new ArrayList<>();
	private Vec3d siteA;
	private Vec3d siteB;

	public void setupKingdoms(CivWorldState state, Vec3d firstSite, Vec3d secondSite) {
		this.siteA = firstSite;
		this.siteB = secondSite;
		for (int i = 0; i < PLAYER_KINGDOMS; i++) {
			Vec3d site = i < 2 ? firstSite : secondSite;
			int offsetZ = i % 2 == 0 ? 400 : -400;
			Kingdom k = createKingdom(state, "PlayerKingdom-" + (i + 1),
				(int) site.x(), (int) site.y(), (int) site.z() + offsetZ);
			playerKingdoms.add(k);
		}
		for (int i = 0; i < NPC_KINGDOMS; i++) {
			Kingdom k = createKingdom(state, "NpcKingdom-" + (i + 1),
				5000 + i * 600, 64, 5000);
			npcKingdoms.add(k);
		}
		Wars.declare(state, playerKingdoms.get(0), playerKingdoms.get(1), "bench", state.lastTick);
		Wars.declare(state, playerKingdoms.get(2), playerKingdoms.get(3), "bench", state.lastTick);
		for (int i = 0; i + 1 < NPC_KINGDOMS; i += 2) {
			Wars.declare(state, npcKingdoms.get(i), npcKingdoms.get(i + 1), "bench", state.lastTick);
		}
	}

	public void assignPlayers(CivWorldState state, List<ServerPlayer> players) {
		for (int i = 0; i < players.size(); i++) {
			Kingdom kingdom = playerKingdoms.get(i / 2);
			PlayerRef ref = new PlayerRef(players.get(i).getUUID());
			if (i % 2 == 0) {
				kingdom.rulers.add(ref);
			} else {
				state.military.appointments.add(new Appointment(kingdom.id, ref, Role.GENERAL, Optional.empty()));
			}
		}
	}

	public void keepBattlesRunning(ServerLevel level) {
		CivWorldState state = CivServer.get(level.getServer()).state();
		keepNearBattle(state, 0, playerKingdoms.get(0), playerKingdoms.get(1), siteA);
		keepNearBattle(state, 1, playerKingdoms.get(2), playerKingdoms.get(3), siteB);
		for (int i = 0; i < FAR_BATTLES; i++) {
			keepFarBattle(state, i, npcKingdoms.get(i * 2), npcKingdoms.get(i * 2 + 1));
		}
	}

	private void keepNearBattle(CivWorldState state, int slot, Kingdom a, Kingdom b, Vec3d place) {
		while (nearBattleIds.size() <= slot) {
			nearBattleIds.add(-1);
		}
		int existing = nearBattleIds.get(slot);
		if (state.military.battles.stream().anyMatch(battle -> battle.id == existing)) {
			return;
		}
		if (!Wars.atWar(state, a.id, b.id)) {
			Wars.declare(state, a, b, "bench", state.lastTick);
		}
		disbandKingdomArmies(state, a);
		disbandKingdomArmies(state, b);
		UnitType unit = CivilizationsMod.MILITARY.catalog().unit(UNIT).orElseThrow();
		Army first = ArmyCommands.spawn(state, a, unit, NEAR_SOLDIERS_EACH_SIDE, place.add(new Vec3d(-6, 0, 0)));
		Army second = ArmyCommands.spawn(state, b, unit, NEAR_SOLDIERS_EACH_SIDE, place.add(new Vec3d(6, 0, 0)));
		int battleId = ArmyCommands.startBattle(state, first, second, place).id;
		nearBattleIds.set(slot, battleId);
	}

	private void keepFarBattle(CivWorldState state, int slot, Kingdom a, Kingdom b) {
		while (farBattleIds.size() <= slot) {
			farBattleIds.add(-1);
		}
		int existing = farBattleIds.get(slot);
		if (state.military.battles.stream().anyMatch(battle -> battle.id == existing)) {
			return;
		}
		if (!Wars.atWar(state, a.id, b.id)) {
			Wars.declare(state, a, b, "bench", state.lastTick);
		}
		disbandKingdomArmies(state, a);
		disbandKingdomArmies(state, b);
		Village capA = capitalVillage(state, a);
		Village capB = capitalVillage(state, b);
		Vec3d place = new Vec3d((capA.centre.x() + capB.centre.x()) / 2.0, 64.0,
			Math.max(capA.centre.z(), capB.centre.z()) + 300.0);
		UnitType unit = CivilizationsMod.MILITARY.catalog().unit(UNIT).orElseThrow();
		Army first = ArmyCommands.spawn(state, a, unit, FAR_SOLDIERS_EACH_SIDE, place.add(new Vec3d(-6, 0, 0)));
		Army second = ArmyCommands.spawn(state, b, unit, FAR_SOLDIERS_EACH_SIDE, place.add(new Vec3d(6, 0, 0)));
		int battleId = ArmyCommands.startBattle(state, first, second, place).id;
		farBattleIds.set(slot, battleId);
	}

	private static Village capitalVillage(CivWorldState state, Kingdom kingdom) {
		return Villages.byId(state, kingdom.capitalId).orElseThrow(() -> {
			String stolen = state.villages.stream()
				.filter(v -> v.name.equals(kingdom.name + "-town"))
				.map(v -> "id=" + v.id + " owner=" + Kingdoms.of(state, v.id).map(k -> k.name).orElse("none"))
				.findFirst().orElse("deleted");
			return new IllegalStateException("Missing capital " + kingdom.capitalId + " for " + kingdom.name
				+ " (" + stolen + ") tick=" + state.lastTick + " villages=" + state.villages.size());
		});
	}

	private static void disbandKingdomArmies(CivWorldState state, Kingdom kingdom) {
		List.copyOf(state.military.armies).stream()
			.filter(army -> army.kingdomId == kingdom.id)
			.forEach(army -> Armies.disband(state, army.id));
		Villages.byId(state, kingdom.capitalId).ifPresent(v -> {
			if (v.citizens.size() > 240) {
				v.citizens.subList(0, v.citizens.size() - 40).clear();
			}
		});
	}

	private static Kingdom createKingdom(CivWorldState state, String name, int x, int y, int z) {
		int villageId = Kingdoms.nextVillageId(state);
		Village village = new Village(villageId, name + "-town", new Pos(x, y, z),
			UUID.nameUUIDFromBytes(name.getBytes()).getMostSignificantBits());
		for (int i = 0; i < 12; i++) {
			int cid = village.newId();
			village.citizens.add(new Citizen(cid, "Citizen-" + cid, false, false));
		}
		village.food = 60_000;
		village.treasury.deposit(20_000);
		state.villages.add(village);
		Kingdom kingdom = Kingdoms.create(state, name, 0x336699);
		Kingdoms.addVillage(state, kingdom, village);
		return kingdom;
	}

	public static long measureCompressedSaveBytes(CivWorldState state) {
		CompoundTag tag = (CompoundTag) StateCodecs.STATE.encodeStart(NbtOps.INSTANCE, state).getOrThrow();
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		try {
			NbtIo.writeCompressed(tag, out);
		} catch (IOException e) {
			throw new IllegalStateException("Failed to measure compressed save size", e);
		}
		return out.size();
	}

	public static double kbPerPlayerSec(long bytes, int players, int ticks) {
		if (players <= 0 || ticks <= 0) {
			return 0;
		}
		double seconds = (double) ticks / TICKS_PER_SECOND;
		return bytes / BYTES_PER_KB / players / seconds;
	}
}
