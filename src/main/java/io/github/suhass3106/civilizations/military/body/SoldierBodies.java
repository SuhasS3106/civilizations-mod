package io.github.suhass3106.civilizations.military.body;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.citizen.CivEntities;
import io.github.suhass3106.civilizations.military.BodySides;
import io.github.suhass3106.civilizations.military.LevelGround;
import io.github.suhass3106.civilizations.military.SoldierDriver.Post;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.Members;
import io.github.suhass3106.civilizations.sim.kingdom.Relations;
import io.github.suhass3106.civilizations.sim.kingdom.war.Prisoners;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.BattleSide;
import io.github.suhass3106.civilizations.sim.military.Horses;
import io.github.suhass3106.civilizations.sim.military.Losses;
import io.github.suhass3106.civilizations.sim.military.Sides;
import io.github.suhass3106.civilizations.sim.military.Sides.Relation;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.march.Marches;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class SoldierBodies {
	public static final String FRIENDLY_FIRE = "friendly_fire";
	private static final int INTERVAL = 10;
	private static final double HIT_ON_A_FRIEND = 2;
	private static final int HIT_ON_AN_ALLY = -1;
	private static final int DEATH_OF_AN_ALLY = -5;
	private static final int SPREAD_RINGS = 12;

	private record Entry(Army army, Squad squad, Soldier soldier, SoldierBody body, SoldierSync sync) {
	}

	private record Candidate(Army army, Squad squad, Soldier soldier, ServerLevel level, Vec3d place) {
	}

	private final Map<SoldierId, Entry> entries = new LinkedHashMap<>();
	private final Bands bands = new Bands();

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			CivServer civ = CivServer.get(server);
			civ.nearBattles().tick(server, civ);
			civ.soldierBodies().tick(server, civ);
		});
		ServerLivingEntityEvents.AFTER_DAMAGE.register((victim, source, before, damage, blocked) -> {
			if (damage > 0) {
				changed(victim, source, false);
			}
		});
		ServerLivingEntityEvents.AFTER_DEATH.register((victim, source) -> changed(victim, source, true));
	}

	private static void changed(LivingEntity victim, DamageSource source, boolean died) {
		if (victim instanceof SoldierBody body && body.level() instanceof ServerLevel level) {
			CivServer civ = CivServer.get(level.getServer());
			civ.soldierBodies().entry(body).ifPresent(entry -> civ.soldierBodies().changed(civ, entry, source, died));
		}
	}

	private Optional<Entry> entry(SoldierBody body) {
		return body.soldierId().map(entries::get).filter(entry -> entry.body == body);
	}

	private void changed(CivServer civ, Entry entry, DamageSource source, boolean died) {
		entry.sync.write();
		if (died) {
			die(civ.state(), entry);
		}
		if (source.getEntity() instanceof LivingEntity attacker && attacker != entry.body) {
			BodySides.kingdom(civ.state(), attacker).ifPresent(kingdom -> friendlyFire(civ.state(), entry, kingdom, died));
		}
		civ.markDirty();
	}

	private void die(CivWorldState state, Entry entry) {
		Losses.die(state, entry.soldier);
		state.military.battles.stream()
			.filter(battle -> battle.sides.stream().anyMatch(side -> side.armyIds().contains(entry.army.id)))
			.forEach(battle -> battle.dead.add(entry.soldier.id));
		entries.remove(entry.soldier.id);
	}

	private static void friendlyFire(CivWorldState state, Entry entry, int attacker, boolean died) {
		Relation relation = Sides.relation(state, attacker, entry.army.kingdomId);
		if (relation == Relation.SELF) {
			entry.squad.morale = Math.max(0, entry.squad.morale - HIT_ON_A_FRIEND);
		} else if (relation == Relation.ALLY) {
			Kingdoms.byId(state, entry.army.kingdomId).ifPresent(kingdom ->
				Relations.event(kingdom, attacker, FRIENDLY_FIRE, died ? DEATH_OF_AN_ALLY : HIT_ON_AN_ALLY));
		}
	}

	public Optional<SoldierBody> body(SoldierId id) {
		return Optional.ofNullable(entries.get(id)).map(Entry::body);
	}

	public int count() {
		return entries.size();
	}

	public Optional<Post> post(SoldierBody body) {
		return entry(body).flatMap(entry -> bands.post(entry.soldier.id));
	}

	public Bands bands() {
		return bands;
	}

	public static Set<SoldierId> withoutCitizenBody(CivWorldState state) {
		Set<Integer> fighting = new HashSet<>();
		state.military.battles.stream().filter(battle -> battle.near).flatMap(battle -> battle.sides.stream())
			.forEach(side -> fighting.addAll(side.armyIds()));
		Set<SoldierId> soldiers = new HashSet<>(Prisoners.of(state));
		for (Army army : state.military.armies) {
			if (!army.garrison || fighting.contains(army.id)) {
				army.squads.forEach(squad -> squad.members.forEach(member -> soldiers.add(member.id)));
			}
		}
		return soldiers;
	}

	public void tick(MinecraftServer server, CivServer civ) {
		ServerLevel level = server.overworld();
		long now = level.getGameTime();
		if (now % INTERVAL == 0) {
			update(civ, level);
		}
		if (entries.isEmpty()) {
			bands.clear();
			return;
		}
		boolean changed = false;
		for (Entry entry : List.copyOf(entries.values())) {
			if (entry.body.isRemoved()) {
				entries.remove(entry.soldier.id);
			} else {
				changed |= entry.sync.write();
			}
		}
		if (changed) {
			civ.markDirty();
		}
		Spacing.keepApart(bodies(level));
		if (now % NetherColumn.INTERVAL == 0) {
			steerInTheNether(civ.state());
		}
		bands.tick(civ, level, now, this);
	}

	private void steerInTheNether(CivWorldState state) {
		for (Army army : state.military.armies) {
			if (!Marches.inTheNether(army)) {
				continue;
			}
			int index = 0;
			for (Squad squad : army.squads) {
				for (Soldier soldier : squad.members) {
					Vec3 place = LevelGround.vector(Marches.placeInTheColumn(army.march, index));
					index++;
					body(soldier.id).filter(body -> body.level().dimension() == Level.NETHER)
						.ifPresent(body -> NetherColumn.steer(body, place, soldier,
							attacker -> !isMember(state, army.kingdomId, attacker)));
				}
			}
		}
	}

	private static boolean isMember(CivWorldState state, int kingdomId, LivingEntity attacker) {
		return Members.isMember(state, kingdomId, new PlayerRef(attacker.getUUID()));
	}

	private List<SoldierBody> bodies(ServerLevel level) {
		return entries.values().stream().map(Entry::body).filter(body -> body.level() == level).toList();
	}

	public void update(CivServer civ, ServerLevel level) {
		Map<SoldierId, Candidate> wanted = wanted(civ, level);
		for (Entry entry : List.copyOf(entries.values())) {
			Candidate candidate = wanted.get(entry.soldier.id);
			if (candidate == null || candidate.soldier != entry.soldier || entry.body.isRemoved()
					|| candidate.level != entry.body.level() || !entry.body.unit().equals(entry.soldier.unitId)) {
				remove(entry);
			} else if (candidate.army != entry.army || candidate.squad != entry.squad) {
				entries.put(entry.soldier.id,
					new Entry(candidate.army, candidate.squad, entry.soldier, entry.body, entry.sync));
			}
		}
		Map<ServerLevel, Set<BlockPos>> taken = new HashMap<>();
		int limit = CivServer.battleRules().serverLimit();
		for (Candidate candidate : wanted.values()) {
			if (entries.size() < limit && !entries.containsKey(candidate.soldier.id)) {
				spawn(candidate, taken.computeIfAbsent(candidate.level, this::placesOfBodies));
			}
		}
		Set<Integer> bodied = new HashSet<>();
		entries.values().forEach(entry -> bodied.add(entry.army.id));
		civ.state().military.armies.forEach(army -> army.bodied = bodied.contains(army.id));
	}

	private Set<BlockPos> placesOfBodies(ServerLevel level) {
		Set<BlockPos> places = new HashSet<>();
		bodies(level).forEach(body -> places.add(body.blockPosition()));
		return places;
	}

	private static void addThoseInTheNether(ServerLevel nether, Army army, Map<SoldierId, Candidate> wanted) {
		int index = 0;
		for (Squad squad : army.squads) {
			for (Soldier soldier : squad.members) {
				Vec3d place = Marches.placeInTheColumn(army.march, index);
				index++;
				if (isAlive(soldier) && isActive(nether, place)) {
					wanted.put(soldier.id, new Candidate(army, squad, soldier, nether, place));
				}
			}
		}
	}

	private Map<SoldierId, Candidate> wanted(CivServer civ, ServerLevel level) {
		Optional<ServerLevel> nether = Optional.ofNullable(level.getServer().getLevel(Level.NETHER));
		CivWorldState state = civ.state();
		Map<Integer, Battle> battles = new HashMap<>();
		for (Battle battle : state.military.battles) {
			for (BattleSide side : battle.sides) {
				side.armyIds().forEach(id -> battles.put(id, battle));
			}
		}
		Map<SoldierId, Candidate> wanted = new LinkedHashMap<>();
		for (Army army : state.military.armies) {
			if (Marches.inTheNether(army)) {
				nether.ifPresent(there -> addThoseInTheNether(there, army, wanted));
				continue;
			}
			Battle battle = battles.get(army.id);
			if (battle == null ? army.garrison || army.isAboard() : !battle.near) {
				continue;
			}
			for (Squad squad : army.squads) {
				if (squad.aboard || squad.rides) {
					continue;
				}
				for (Soldier soldier : squad.members) {
					boolean hasPlace = battle == null || entries.containsKey(soldier.id)
						|| civ.nearBattles().isInFront(soldier.id);
					if (hasPlace && isAlive(soldier) && isActive(level, soldier.position)) {
						wanted.put(soldier.id, new Candidate(army, squad, soldier, level, soldier.position));
					}
				}
			}
		}
		return wanted;
	}

	private static boolean isAlive(Soldier soldier) {
		return soldier.state != SoldierState.DEAD && soldier.state != SoldierState.MISSING;
	}

	private static boolean isActive(ServerLevel level, Vec3d position) {
		return !position.equals(Vec3d.ZERO) && level.isPositionEntityTicking(LevelGround.block(position));
	}

	private void spawn(Candidate candidate, Set<BlockPos> taken) {
		ServerLevel level = candidate.level;
		CivilizationsMod.MILITARY.catalog().unit(candidate.soldier.unitId).ifPresent(unit -> {
			boolean falls = candidate.squad.falls();
			Vec3 place = falls ? LevelGround.vector(candidate.place)
				: freePlace(new LevelGround(level), candidate.place, taken);
			SoldierBody body = new SoldierBody(CivEntities.SOLDIER, level);
			body.bind(candidate.soldier.id, candidate.army.kingdomId);
			body.setPos(place);
			body.dress(CivilizationsMod.MILITARY.catalog().era(unit.era()).clothes(),
				Kingdoms.byId(CivServer.get(level.getServer()).state(), candidate.army.kingdomId)
					.map(kingdom -> kingdom.colour).orElse(SoldierBody.UNDYED));
			Equipment.wear(body, unit);
			labelInATest(CivServer.get(level.getServer()).state(), candidate.army, body);
			SoldierSync sync = new SoldierSync(body, candidate.soldier);
			sync.start();
			if (level.addFreshEntity(body)) {
				if (falls) {
					body.jump(level);
				}
				Horses.of(candidate.soldier, unit).filter(mount -> level.dimension() != Level.NETHER)
					.flatMap(mount -> SoldierHorse.under(level, body, candidate.soldier, unit, mount))
					.ifPresent(sync::ride);
				taken.add(body.blockPosition());
				entries.put(candidate.soldier.id,
					new Entry(candidate.army, candidate.squad, candidate.soldier, body, sync));
			}
		});
	}

	private static void labelInATest(CivWorldState state, Army army, SoldierBody body) {
		int side = state.military.armiesOfTheLastTest.indexOf(army.id);
		if (side < 0) {
			return;
		}
		Component brain = state.military.brainsForTests.getOrDefault(army.kingdomId, Optional.empty())
			.map(level -> Component.translatable("civilizations.soldier.test_brain", level.ordinal() + 1))
			.orElseGet(() -> Component.translatable("civilizations.soldier.test_rules"));
		body.setCustomName(side == 0
			? Component.translatable("civilizations.soldier.test_own", brain).withStyle(ChatFormatting.GREEN)
			: Component.translatable("civilizations.soldier.test_enemy", brain).withStyle(ChatFormatting.RED));
		body.setCustomNameVisible(true);
	}

	private static Vec3 freePlace(LevelGround ground, Vec3d wanted, Set<BlockPos> taken) {
		BlockPos own = LevelGround.block(wanted);
		if (!taken.contains(own) && ground.canStand(own) && !ground.isOnATree(own)) {
			return LevelGround.vector(wanted);
		}
		for (int ring = 0; ring <= SPREAD_RINGS; ring++) {
			for (int dx = -ring; dx <= ring; dx++) {
				for (int dz = -ring; dz <= ring; dz++) {
					if (Math.max(Math.abs(dx), Math.abs(dz)) != ring) {
						continue;
					}
					Vec3d column = new Vec3d(own.getX() + dx + 0.5, own.getY(), own.getZ() + dz + 0.5);
					BlockPos feet = BlockPos.containing(column.x(), ground.height(column), column.z());
					if (!taken.contains(feet) && ground.canStand(feet) && !ground.isOnATree(feet)) {
						return Vec3.atBottomCenterOf(feet);
					}
				}
			}
		}
		return LevelGround.vector(wanted);
	}

	public void remove(Collection<SoldierId> soldiers) {
		for (SoldierId id : new ArrayList<>(soldiers)) {
			Entry entry = entries.get(id);
			if (entry != null) {
				remove(entry);
			}
		}
	}

	private void remove(Entry entry) {
		if (entry.body.isAlive() && !entry.body.isRemoved()) {
			entry.sync.write();
		}
		entries.remove(entry.soldier.id);
		entry.body.discard();
		entry.sync.removeHorse();
	}
}
