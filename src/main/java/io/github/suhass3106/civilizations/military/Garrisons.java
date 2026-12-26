package io.github.suhass3106.civilizations.military;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.citizen.CitizenTargets;
import io.github.suhass3106.civilizations.military.SoldierDriver.Post;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.Alarm;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Garrison;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.OrderTarget;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.mind.SquadMind;
import io.github.suhass3106.civilizations.sim.military.mind.KnownEnemies.Enemy;
import io.github.suhass3106.civilizations.sim.military.type.EraType;
import io.github.suhass3106.civilizations.sim.military.type.Loadout;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;

public final class Garrisons {
	private static final int INTERVAL = 10;
	private static final int ROUTE_INTERVAL = 1200;
	private static final int BLOCK_MARGIN = 48;
	private static final String MAIN_HAND = "mainhand";

	private static final class Watch {
		private final FightGroup group = new FightGroup();
		private final Map<SoldierId, Post> posts = new HashMap<>();
		private long routeTick = Long.MIN_VALUE;
		private List<Vec3d> route = List.of();
	}

	private final Map<Integer, Watch> watches = new HashMap<>();
	private final PathBudget budget = new PathBudget();

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(Garrisons::tick);
	}

	private static Garrison.Units units() {
		return catalog().era(EraType.START).garrison();
	}

	private static MilitaryCatalog catalog() {
		return CivilizationsMod.MILITARY.catalog();
	}

	public static Optional<Army> of(CivWorldState state, Village village) {
		return Garrison.of(state, village, units());
	}

	public static void tick(MinecraftServer server) {
		CivServer civ = CivServer.get(server);
		ServerLevel level = server.overworld();
		Garrisons garrisons = civ.garrisons();
		long now = level.getGameTime();
		garrisons.watches.keySet().removeIf(id -> civ.state().villages.stream().noneMatch(v -> v.id == id));
		for (Village village : civ.state().villages) {
			if (Math.floorMod(now + village.id, INTERVAL) == 0) {
				garrisons.think(civ, level, village, now);
			}
		}
	}

	private void think(CivServer civ, ServerLevel level, Village village, long now) {
		List<CitizenEntity> guards = village.citizens.stream()
			.filter(citizen -> citizen.job == Job.GUARD && !citizen.dead)
			.flatMap(citizen -> civ.bodies().body(village.id, citizen.id).stream())
			.filter(body -> body.level() == level && body.isAlive())
			.toList();
		if (guards.isEmpty()) {
			watches.remove(village.id);
			return;
		}
		Optional<Army> before = Garrison.find(civ.state(), village.id).map(Army::copy);
		Optional<Army> found = of(civ.state(), village);
		if (found.isEmpty()) {
			watches.remove(village.id);
			return;
		}
		Army army = found.get();
		Watch watch = watches.computeIfAbsent(village.id, id -> new Watch());
		LevelGround ground = new LevelGround(level);
		if (now - watch.routeTick >= ROUTE_INTERVAL || watch.routeTick == Long.MIN_VALUE) {
			watch.routeTick = now;
			watch.route = PatrolPoints.of(level, village);
		}
		watch.posts.clear();
		for (Squad squad : army.squads) {
			if (squad.order.type().equals(Order.PATROL) && !squad.order.target().equals(new OrderTarget.Route(watch.route))) {
				squad.order = Order.of(Order.PATROL, new OrderTarget.Route(watch.route), Order.Giver.NOBODY,
					civ.state().lastTick);
			}
			for (Soldier soldier : squad.members) {
				soldier.combat = catalog().combat(soldier.unitId);
				watch.posts.put(soldier.id, new Post(watch.group, squad, soldier, budget, ground,
					CitizenTargets.GUARD_VISION, Loadout.of(catalog(), soldier.unitId).free()));
			}
		}
		List<CitizenEntity> onDuty = guards.stream().filter(CitizenEntity::guardsNow).toList();
		watch.group.look(level, onDuty, CitizenTargets.GUARD_VISION, entity -> isHostile(civ, level, village, entity), now);
		changeAlarm(civ, level, village, watch.group, now);
		Set<SoldierId> offDuty = new HashSet<>(watch.posts.keySet());
		onDuty.forEach(body -> offDuty.remove(id(body)));
		watch.group.useNetworks(SquadMind.useNetworks(civ.state()));
		watch.group.plan(army.squads, offDuty, ground, watch.route.getFirst(), now);
		if (before.isEmpty() || !before.get().equals(army)) {
			civ.markDirty();
		}
	}

	private static SoldierId id(CitizenEntity body) {
		return new SoldierId(body.villageId(), body.citizenId());
	}

	private static void changeAlarm(CivServer civ, ServerLevel level, Village village, FightGroup group, long now) {
		boolean realEnemy = group.enemies().inSight(now).stream().map(Enemy::id).map(level::getEntity)
			.anyMatch(entity -> entity instanceof ServerPlayer
				|| entity instanceof LivingEntity living && BodySides.fights(living));
		if (realEnemy ? Alarm.raise(civ.state(), village.id)
				: group.enemies().isEmpty() && Alarm.end(civ.state(), village.id)) {
			civ.markDirty();
		}
	}

	private static boolean isHostile(CivServer civ, ServerLevel level, Village village, LivingEntity entity) {
		if (!entity.isAlive()) {
			return false;
		}
		if (entity instanceof Mob && entity instanceof net.minecraft.world.entity.monster.Enemy) {
			return true;
		}
		if (entity instanceof CitizenEntity citizen && citizen.villageId() == village.id
				|| !(entity instanceof ServerPlayer) && !BodySides.fights(entity)) {
			return false;
		}
		Optional<Kingdom> kingdom = Kingdoms.of(civ.state(), village.id);
		if (kingdom.isEmpty()) {
			return false;
		}
		return entity instanceof ServerPlayer player
			? CitizenTargets.guardsAttack(civ, level, kingdom.get(), player)
			: BodySides.isEnemySoldierOf(civ.state(), kingdom.get().id, entity);
	}

	public void attacked(CivServer civ, ServerLevel level, CitizenEntity victim, LivingEntity attacker) {
		victim.village().filter(village -> isHostile(civ, level, village, attacker)).ifPresent(village -> {
			watches.computeIfAbsent(village.id, id -> new Watch()).group.see(attacker, level.getGameTime());
			if (Alarm.raise(civ.state(), village.id)) {
				civ.markDirty();
			}
		});
	}

	public Optional<Post> post(CitizenEntity body) {
		return Optional.ofNullable(watches.get(body.villageId())).map(watch -> watch.posts.get(id(body)));
	}

	public Optional<FightGroup> group(int villageId) {
		return Optional.ofNullable(watches.get(villageId)).map(watch -> watch.group);
	}

	public ItemStack weapon(CivServer civ, Village village, int citizenId) {
		SoldierId id = new SoldierId(village.id, citizenId);
		Optional<Soldier> known = soldier(Garrison.find(civ.state(), village.id), id);
		return known.or(() -> soldier(of(civ.state(), village), id))
			.flatMap(soldier -> catalog().unit(soldier.unitId))
			.map(unit -> unit.equipment().get(MAIN_HAND))
			.flatMap(WornItems::item)
			.orElse(ItemStack.EMPTY);
	}

	private static Optional<Soldier> soldier(Optional<Army> army, SoldierId id) {
		return army.stream().flatMap(a -> a.squads.stream()).flatMap(squad -> squad.member(id).stream()).findFirst();
	}

	public static void blockChanged(ServerLevel level, BlockPos pos) {
		if (level != level.getServer().overworld()) {
			return;
		}
		CivServer.find(level.getServer()).ifPresent(civ -> civ.soldierBodies().bands().blockChanged(pos, level.getGameTime()));
		CivServer.find(level.getServer()).filter(civ -> !civ.garrisons().watches.isEmpty()).ifPresent(civ -> {
			for (Village village : civ.state().villages) {
				Watch watch = civ.garrisons().watches.get(village.id);
				int reach = village.buildRadius + BLOCK_MARGIN;
				if (watch != null && Math.abs(pos.getX() - village.centre.x()) <= reach
						&& Math.abs(pos.getZ() - village.centre.z()) <= reach) {
					watch.group.blockChanged(pos, level.getGameTime());
				}
			}
		});
	}
}
