package io.github.suhass3106.civilizations.military;

import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.citizen.CitizenPathNavigation;
import io.github.suhass3106.civilizations.citizen.DoorClosing;
import io.github.suhass3106.civilizations.citizen.DoorwayTraffic;
import io.github.suhass3106.civilizations.military.body.Detail;
import io.github.suhass3106.civilizations.military.body.GrenadeProjectile;
import io.github.suhass3106.civilizations.military.body.SoldierArrow;
import io.github.suhass3106.civilizations.military.body.SoldierBody;
import io.github.suhass3106.civilizations.military.body.SoldierGun;
import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.military.CombatValues;
import io.github.suhass3106.civilizations.sim.military.siege.TrenchLine;
import io.github.suhass3106.civilizations.sim.military.Morale;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.battle.HitRules;
import io.github.suhass3106.civilizations.sim.military.brain.Brain;
import io.github.suhass3106.civilizations.sim.military.brain.BrainKind;
import io.github.suhass3106.civilizations.sim.military.brain.BrainSet;
import io.github.suhass3106.civilizations.sim.military.brain.Brains;
import io.github.suhass3106.civilizations.sim.military.mind.ActionKind;
import io.github.suhass3106.civilizations.sim.military.mind.FailedGoals;
import io.github.suhass3106.civilizations.sim.military.mind.KnownEnemies.Enemy;
import io.github.suhass3106.civilizations.sim.military.mind.NetworkMind;
import io.github.suhass3106.civilizations.sim.military.mind.RuleMind;
import io.github.suhass3106.civilizations.sim.military.mind.Senses;
import io.github.suhass3106.civilizations.sim.military.mind.SoldierAction;
import io.github.suhass3106.civilizations.sim.military.mind.SoldierMind;
import io.github.suhass3106.civilizations.sim.military.mind.SoldierSenses;
import io.github.suhass3106.civilizations.sim.military.mind.SoldierView;
import io.github.suhass3106.civilizations.sim.military.mind.SoldierView.Arms;
import io.github.suhass3106.civilizations.sim.military.mind.SoldierView.Foe;
import io.github.suhass3106.civilizations.sim.military.mind.SoldierView.PathState;
import io.github.suhass3106.civilizations.sim.military.mind.SoldierView.Way;
import io.github.suhass3106.civilizations.sim.military.mind.SquadMind;
import io.github.suhass3106.civilizations.sim.military.mind.SquadPlan;
import io.github.suhass3106.civilizations.sim.military.mind.Suppression;
import io.github.suhass3106.civilizations.sim.military.mind.Sweep;
import io.github.suhass3106.civilizations.sim.military.type.Blast;
import io.github.suhass3106.civilizations.sim.military.type.Loadout;
import io.github.suhass3106.civilizations.sim.military.type.WeaponClass;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class SoldierDriver {
	private static final RuleMind RULES = new RuleMind();
	private static final double PATROL_SPEED = 0.55;
	private static final double WALK_SPEED = 0.7;
	private static final double ATTACK_SPEED = 0.85;
	private static final int SEARCH_INTERVAL = 10;
	private static final int STUCK_TICKS = 20;
	private static final double STUCK_DISTANCE = 0.5;
	private static final double SAME_AIM = 1.5;
	private static final double LONGEST_SEARCH = 40;
	private static final double PROGRESS = 3;
	private static final double STRAIGHT_DISTANCE = 4;
	private static final double LEVEL_STEP = 0.6;
	private static final double REACH_HEIGHT = 2;
	private static final double HALF_WIDTH = 0.3;
	private static final double LINE_WIDTH = 0.8;
	private static final double SLOT_WATCH = 6;
	private static final double GATE_DISTANCE = 1.5;
	private static final int PROTECTED_TICKS = 10;
	private static final int AIM_TICKS = 10;
	private static final int TRIES_FOR_A_LINE = 3;
	private static final int DRY_RADIUS = 6;
	private static final float ARROW_SPEED = 1.6F;
	private static final float ARROW_SPREAD = 4.0F;
	private static final double HALF_A_POINT = 0.5;
	private static final double BOW_REACH = 2.5;
	private static final double ARROW_RISE = 0.2;
	private static final double CHEST_HEIGHT = 1.0 / 3.0;
	private static final double GUN_AIM_HEIGHT = 0.6;
	private static final double BLAST_REACH_FOR_ONE_POWER = 2;
	private static final double ROOM_AT_A_BLAST = 1;
	private static final double RIDE_FROM = 12;

	public record Post(FightGroup group, Squad squad, Soldier soldier, PathBudget budget, LevelGround ground,
			double sight, Loadout loadout) {
		private boolean hasAmmunition() {
			return soldier.ammunition >= loadout.ammunitionPerShot();
		}
	}

	public record FailedSearch(BlockPos from, BlockPos to) {
	}

	private enum Purpose {
		ENEMY,
		PATROL,
		PLACE
	}

	private record Trip(Purpose purpose, int enemy, Vec3d aim) {
		private boolean isFor(Trip other) {
			return purpose == other.purpose && enemy == other.enemy && aim.subtract(other.aim).length() < SAME_AIM;
		}
	}

	private record Attempt(BlockPos from, int enemy, BlockPos place) {
	}

	private final Mob body;
	private final FailedGoals<BlockPos> closedPlaces = new FailedGoals<>();
	private Post post;
	private SquadPlan plan;
	private long now;
	private SoldierAction action = new SoldierAction.Watch(0);
	private long nextDecision;
	private long nextChoice;
	private Optional<ActionKind> choice = Optional.empty();
	private boolean weaponBecameReady;
	private long nextSearch;
	private int cooldown;
	private int bayonetCooldown;
	private int throwCooldown;
	private Trip trip;
	private Trip stuckTrip;
	private final FailedGoals<Attempt> failures = new FailedGoals<>();
	private long changesSeen;
	private boolean searchAgain;
	private PathState path = PathState.GOOD;
	private boolean triedAgain;
	private boolean friendAhead;
	private boolean aimedAt;
	private boolean wantsToMove;
	private boolean wayBack = true;
	private long backChecked = Long.MIN_VALUE;
	private Vec3d mark = Vec3d.ZERO;
	private long markTick;
	private int linesTried;
	private int shotsFired;
	private long movedAt;
	private OptionalInt lastClaim = OptionalInt.empty();
	private Optional<FailedSearch> lastFailure = Optional.empty();

	public SoldierDriver(Mob body) {
		this.body = body;
	}

	public Optional<FailedSearch> lastFailure() {
		return lastFailure;
	}

	public SoldierAction action() {
		return action;
	}

	public Optional<ActionKind> brainChoice() {
		return choice;
	}

	public long nextBrainChoice() {
		return nextChoice;
	}

	public void startCooldown(int ticks) {
		cooldown = ticks;
	}

	public void stop() {
		if (post != null) {
			post.group.leave(post.soldier);
		}
		body.setTarget(null);
		body.setAggressive(false);
		body.getNavigation().stop();
		trip = null;
		wantsToMove = false;
		nextDecision = 0;
	}

	public void tick(Post newPost, SquadPlan newPlan) {
		post = newPost;
		plan = newPlan;
		now = level().getGameTime();
		weaponBecameReady = cooldown == 1 || bayonetCooldown == 1 || throwCooldown == 1;
		cooldown = Math.max(0, cooldown - 1);
		bayonetCooldown = Math.max(0, bayonetCooldown - 1);
		throwCooldown = Math.max(0, throwCooldown - 1);
		post.soldier.attackCooldown = cooldown;
		if (body instanceof CitizenEntity) {
			post.soldier.position = position();
			post.soldier.healthPart = body.getHealth() / body.getMaxHealth();
		}
		learnChanges();
		openDoors();
		watchMovement();
		OptionalInt claim = claim();
		if (now >= nextDecision || !claim.equals(lastClaim) || weaponBecameReady && claim.isPresent()) {
			decide();
			lastClaim = claim();
		}
		perform();
	}

	private ServerLevel level() {
		return (ServerLevel) body.level();
	}

	private Vec3d position() {
		return LevelGround.vector(body.position());
	}

	private boolean archer() {
		return post.soldier.combat.shoots() && post.hasAmmunition();
	}

	private double closeReach() {
		return post.loadout.bayonet().map(WeaponType::reach).orElseGet(() ->
			Math.min(post.soldier.combat.reach(), post.soldier.combat.shoots() ? BOW_REACH : Double.MAX_VALUE));
	}

	private boolean mayThrow() {
		Optional<WeaponType> grenade = post.loadout.thrown().filter(weapon -> weapon.blast().isPresent());
		LivingEntity target = body.getTarget();
		if (grenade.isEmpty() || target == null || throwCooldown > 0
				|| post.soldier.ammunition < grenade.get().ammunitionPerShot()) {
			return false;
		}
		double danger = danger(grenade.get().blast().get());
		double distance = target.distanceTo(body);
		return distance > danger && distance <= grenade.get().reach() && body.hasLineOfSight(target)
			&& level().getEntitiesOfClass(Mob.class, target.getBoundingBox().inflate(danger), this::isFriend).stream()
				.noneMatch(friend -> friend.distanceTo(target) <= danger);
	}

	private static double danger(Blast blast) {
		return blast.power() * BLAST_REACH_FOR_ONE_POWER + ROOM_AT_A_BLAST;
	}

	private int attackInterval() {
		return post.soldier.combat.shoots() && !archer() ? CombatValues.UNARMED.attackInterval()
			: post.soldier.combat.attackInterval();
	}

	private OptionalInt claim() {
		return post.group.claims().of(post.soldier.id);
	}

	private Optional<SquadMind> mind() {
		return post.group.mind(post.squad);
	}

	private Optional<LivingEntity> living(int id) {
		return level().getEntity(id) instanceof LivingEntity entity && entity.isAlive()
			? Optional.of(entity) : Optional.empty();
	}

	private void decide() {
		OptionalInt claimed = claim();
		if (claimed.isPresent() && living(claimed.getAsInt()).isEmpty()) {
			post.group.claims().dead(claimed.getAsInt());
			post.group.enemies().forget(claimed.getAsInt());
		}
		List<Foe> foes = foes();
		aim(claim().stream().boxed().findFirst().flatMap(this::living));
		friendAhead = claim().isPresent() && friendOnTheWay();
		checkWayBack();
		Optional<Brain> brain = foes.isEmpty() ? Optional.empty() : brain();
		SoldierView view = view(foes);
		int interval = interval(!foes.isEmpty());
		if (brain.isPresent()) {
			NetworkMind mind = networkMind(brain.get(), view, foes);
			action = mind.decide(view, plan);
			nextDecision = Math.min(now + interval, nextChoice);
		} else {
			choice = Optional.empty();
			action = RULES.decide(view, plan);
			nextDecision = now + interval;
		}
		if (path != PathState.GOOD && wayBack) {
			path = PathState.GOOD;
		}
	}

	private NetworkMind networkMind(Brain brain, SoldierView view, List<Foe> foes) {
		boolean choosesAgain = now >= nextChoice || weaponBecameReady || !claim().equals(lastClaim);
		NetworkMind mind = new NetworkMind(RULES, brain, around(foes, brain), choosesAgain ? Optional.empty() : choice);
		if (choosesAgain) {
			int period = brain.level().decisionTicks();
			nextChoice = now + period - Math.floorMod(now + body.getId(), period);
		}
		ActionKind chosen = mind.choose(view);
		choice = Optional.of(chosen);
		return mind.with(chosen);
	}

	private Optional<Brain> brain() {
		if (post.soldier.combat.reach() > BrainSet.LONGEST_TRAINED_REACH) {
			return Optional.empty();
		}
		return Brains.selected(CivServer.get(level().getServer()).state(), post.squad)
			.flatMap(level -> CivilizationsMod.BRAINS.brains().of(BrainKind.of(archer()), level));
	}

	private NetworkMind.Around around(List<Foe> foes, Brain brain) {
		Set<Integer> seen = new HashSet<>();
		foes.forEach(foe -> seen.add(foe.id()));
		List<Enemy> enemies = post.group.enemies().inSight(now).stream().filter(enemy -> seen.contains(enemy.id())).toList();
		boolean targetSeen = Optional.ofNullable(body.getTarget()).map(body::hasLineOfSight).orElse(true);
		double underFire = (double) body.invulnerableTime / HitRules.PROTECTION_TICKS;
		return SoldierSenses.of(post.squad, post.soldier, plan, enemies, claim(), post.ground,
			brain.level().knowsTheGround(), targetSeen, underFire,
			id -> level().getEntity(id) instanceof Mob mob && mob.getTarget() == body);
	}

	private int interval(boolean contact) {
		Player player = level().getNearestPlayer(body, Detail.GROUP.farthest());
		return Detail.at(player == null ? Double.POSITIVE_INFINITY : player.distanceTo(body)).decisionTicks(contact);
	}

	private void aim(Optional<LivingEntity> target) {
		if (body.getTarget() != target.orElse(null)) {
			body.setTarget(target.orElse(null));
			linesTried = 0;
		}
		body.setAggressive(target.isPresent());
	}

	private List<Foe> foes() {
		List<Foe> foes = new ArrayList<>();
		boolean mayChoose = plan.morale() == Morale.State.STEADY && !post.squad.strict;
		for (Enemy enemy : post.group.enemies().inSight(now)) {
			living(enemy.id()).filter(entity -> entity.distanceTo(body) <= post.sight).ifPresent(entity -> foes.add(
				new Foe(enemy.id(), LevelGround.vector(entity.position()), inReach(entity), enemy.kind().explodes(),
					mayChoose && post.group.claims().free(post.soldier, enemy)
						&& mind().filter(mind -> mind.mayTry(post.soldier, enemy, now)).isPresent())));
		}
		return foes;
	}

	private SoldierView view(List<Foe> foes) {
		Optional<LivingEntity> target = Optional.ofNullable(body.getTarget());
		boolean narrowFull = body instanceof CitizenEntity citizen && DoorwayTraffic.mustYield(citizen).isPresent();
		Way way = new Way(wayBack ? path : PathState.NONE, 0, 1, friendAhead, narrowFull, triedAgain,
			body.hurtTime > 0, wayBack);
		aimedAt = foes.stream().anyMatch(foe -> level().getEntity(foe.id()) instanceof Mob mob
			&& mob.getTarget() == body && aims(mob));
		return new SoldierView(post.soldier.id, Senses.NONE, position(), body.getYRot(), inDanger(),
			new Arms(cooldown == 0, archer(), post.soldier.combat.shield(), post.loadout.bayonet().isPresent(),
				bayonetCooldown == 0, post.loadout.range(), mayThrow()), way, claim(), foes,
			target.filter(body::hasLineOfSight).filter(this::mayStandHere).isPresent(), target.filter(this::friendInFront).isPresent(), aimedAt);
	}

	private static boolean aims(Mob mob) {
		return mob instanceof SoldierBody soldier && soldier.driver().shootsSoon()
			|| mob.isUsingItem() && mob.getUseItem().getItem() instanceof ProjectileWeaponItem;
	}

	private boolean shootsSoon() {
		return post != null && archer() && cooldown <= AIM_TICKS && body.getTarget() != null
			&& body.getTarget().distanceTo(body) <= post.loadout.range();
	}

	private boolean mayStandHere(LivingEntity target) {
		return inReach(target) || !post.ground.narrow(position());
	}

	private boolean inDanger() {
		return body.isInLava() || body.isUnderWater();
	}

	private boolean inReach(LivingEntity entity) {
		Vec3 way = entity.position().subtract(body.position());
		return way.horizontalDistance() - entity.getBbWidth() / 2 + HALF_WIDTH <= closeReach()
			&& Math.abs(way.y) <= REACH_HEIGHT && body.hasLineOfSight(entity);
	}

	private boolean isFriend(Mob other) {
		if (body instanceof SoldierBody own) {
			return other != body && other instanceof SoldierBody friend && friend.kingdomId().equals(own.kingdomId());
		}
		return other != body && post.squad.members.stream().anyMatch(member -> other instanceof CitizenEntity citizen
			&& member.id.villageId() == citizen.villageId() && member.id.citizenId() == citizen.citizenId());
	}

	private boolean friendInFront(LivingEntity target) {
		Vec3d from = position();
		Vec3d way = LevelGround.vector(target.position()).subtract(from);
		double length = way.length();
		AABB area = body.getBoundingBox().minmax(target.getBoundingBox());
		return level().getEntitiesOfClass(Mob.class, area, this::isFriend).stream()
			.map(friend -> LevelGround.vector(friend.position()).subtract(from))
			.anyMatch(friend -> {
				double part = friend.dot(way) / Math.max(1, length * length);
				return part > 0 && part < 1 && friend.subtract(way.scale(part)).length() < LINE_WIDTH;
			});
	}

	private boolean friendOnTheWay() {
		Path current = body.getNavigation().getPath();
		if (current == null || current.isDone() || body.getTarget() == null
				|| body.getTarget().distanceTo(body) > SLOT_WATCH) {
			return false;
		}
		AABB next = new AABB(current.getNextNodePos()).deflate(0.2);
		return !level().getEntitiesOfClass(Mob.class, next,
			other -> isFriend(other) && other.getNavigation().isDone()).isEmpty();
	}

	private void perform() {
		boolean moved = wantsToMove;
		wantsToMove = false;
		switch (action) {
			case SoldierAction.GetOut ignored -> dryPlace().ifPresent(place -> goTo(Purpose.PLACE, place, WALK_SPEED));
			case SoldierAction.FallBack back -> goTo(Purpose.PLACE, back.to(), ATTACK_SPEED);
			case SoldierAction.Hit hit -> strike(hit.target(), false);
			case SoldierAction.Shoot shot -> strike(shot.target(), true);
			case SoldierAction.Throw thrown -> living(thrown.target()).ifPresentOrElse(this::throwAGrenade,
				this::decideAgain);
			case SoldierAction.GoToSlot go -> living(go.target()).ifPresentOrElse(this::goToSlot, this::decideAgain);
			case SoldierAction.TakeClaim take -> takeClaim(take.target());
			case SoldierAction.GoToPlace go -> goTo(Purpose.PLACE, go.place(), WALK_SPEED);
			case SoldierAction.Patrol patrol -> goTo(Purpose.PATROL, patrol.to(), PATROL_SPEED);
			case SoldierAction.Watch watch -> watch(watch.yaw());
			case SoldierAction.RaiseShield ignored -> raiseShield();
			case SoldierAction.ReportTrapped ignored -> stand();
		}
		if (walksBehindTheShield()) {
			holdShield();
		} else if (body.isUsingItem() && !(action instanceof SoldierAction.RaiseShield)) {
			body.stopUsingItem();
		}
		if (wantsToMove && !moved) {
			setMark();
		}
		if (wantsToMove) {
			movedAt = now;
		}
		if (body instanceof SoldierBody soldier) {
			soldier.kneel(!wantsToMove && Suppression.of(post.squad, now) >= Suppression.LOOKS_FOR_COVER);
		}
	}

	private boolean walksBehindTheShield() {
		return post.soldier.combat.shield() && action instanceof SoldierAction.GoToSlot
			&& (aimedAt || body.getTarget() != null && HeroCounters.against(body.getTarget()));
	}

	private void holdShield() {
		if (!body.isUsingItem()) {
			body.startUsingItem(InteractionHand.OFF_HAND);
		}
	}

	private void decideAgain() {
		nextDecision = now + 1;
	}

	private void stand() {
		body.getNavigation().stop();
		trip = null;
	}

	private void watch(double yaw) {
		stand();
		LivingEntity target = body.getTarget();
		if (target != null) {
			body.getLookControl().setLookAt(target, 30.0F, 30.0F);
			return;
		}
		Vec3 to = body.getEyePosition().add(Vec3.directionFromRotation(0, (float) yaw).scale(4));
		body.getLookControl().setLookAt(to.x, to.y, to.z);
	}

	private void raiseShield() {
		stand();
		if (body.getTarget() != null) {
			body.getLookControl().setLookAt(body.getTarget(), 30.0F, 30.0F);
		}
		holdShield();
	}

	private void takeClaim(int enemy) {
		post.group.enemies().get(enemy).ifPresent(known -> post.group.claims().claim(post.soldier, known));
		decideAgain();
	}

	private void strike(int id, boolean shoots) {
		Optional<LivingEntity> found = living(id);
		if (found.isEmpty()) {
			decideAgain();
			return;
		}
		LivingEntity target = found.get();
		stand();
		body.getLookControl().setLookAt(target, 30.0F, 30.0F);
		boolean possible = shoots ? body.hasLineOfSight(target) : inReach(target);
		if (!possible) {
			decideAgain();
			return;
		}
		if (shoots && post.loadout.gun().isPresent()) {
			fireAGun(target, post.loadout.gun().get());
			return;
		}
		Optional<WeaponType> bayonet = shoots ? Optional.empty() : post.loadout.bayonet();
		int wait = bayonet.isPresent() ? bayonetCooldown : cooldown;
		if (wait > 0 || target.invulnerableTime > PROTECTED_TICKS) {
			return;
		}
		linesTried = 0;
		body.swing(InteractionHand.MAIN_HAND);
		if (bayonet.isPresent()) {
			bayonetCooldown = bayonet.get().interval();
		} else {
			cooldown = attackInterval();
		}
		if (shoots) {
			shoot(target);
		} else {
			CivServer.get(level().getServer()).hitRecorder().attack(WeaponClass.CLOSE_COMBAT, body.distanceTo(target),
				target, () -> hit(target));
		}
		post.soldier.attackCooldown = cooldown;
		nextChoice = now;
		decideAgain();
	}

	public Optional<Squad> squad() {
		return Optional.ofNullable(post).map(Post::squad);
	}

	private boolean stoodLongEnough(WeaponType gun) {
		return now - movedAt >= gun.gun().map(stats -> stats.handling().standTicks()).orElse(0);
	}

	private LivingEntity sweep(LivingEntity target, WeaponType gun) {
		if (!Sweep.sweeps(gun)) {
			return target;
		}
		return post.group.enemies().get(target.getId()).stream()
			.flatMap(claimed -> Sweep.targets(claimed, post.group.enemies().inSight(now), shotsFired).stream())
			.flatMap(id -> living(id).stream()).filter(body::hasLineOfSight).findFirst().orElse(target);
	}

	private void fireAGun(LivingEntity claimed, WeaponType gun) {
		LivingEntity target = sweep(claimed, gun);
		if (cooldown > 0 || !stoodLongEnough(gun) || body instanceof SoldierBody rider && rider.leaveTheHorse()
				|| !mind().map(mind -> mind.volley().mayFire(post.squad, now)).orElse(true)) {
			return;
		}
		linesTried = 0;
		Vec3 aim = new Vec3(target.getX(), target.getY(GUN_AIM_HEIGHT), target.getZ());
		if (SoldierGun.fire(level(), body, post.soldier, gun, post.loadout.ammunitionPerShot(), aim,
				Suppression.spread(post.squad, now))) {
			shotsFired++;
			cooldown = post.soldier.combat.attackInterval();
			post.soldier.attackCooldown = cooldown;
		}
		decideAgain();
	}

	private void throwAGrenade(LivingEntity target) {
		stand();
		body.getLookControl().setLookAt(target, 30.0F, 30.0F);
		if (mayThrow()) {
			WeaponType grenade = post.loadout.thrown().orElseThrow();
			post.soldier.ammunition -= grenade.ammunitionPerShot();
			throwCooldown = grenade.interval();
			body.swing(InteractionHand.MAIN_HAND);
			GrenadeProjectile.launch(level(), body, target.position(), grenade.blast().orElseThrow());
		}
		decideAgain();
	}

	private boolean hit(LivingEntity target) {
		return HeroCounters.against(target) ? HeroCounters.hit(level(), body, target)
			: body.doHurtTarget(level(), target);
	}

	private void shoot(LivingEntity target) {
		post.soldier.ammunition -= post.loadout.ammunitionPerShot();
		SoldierArrow arrow = new SoldierArrow(level(), body, new ItemStack(Items.ARROW), body.getMainHandItem());
		arrow.setBaseDamage((post.soldier.combat.attackDamage() - HALF_A_POINT) / ARROW_SPEED);
		double x = target.getX() - body.getX();
		double y = target.getY(CHEST_HEIGHT) - arrow.getY();
		double z = target.getZ() - body.getZ();
		arrow.shoot(x, y + Math.sqrt(x * x + z * z) * ARROW_RISE, z, ARROW_SPEED, ARROW_SPREAD);
		arrow.recordShot(body.distanceTo(target));
		body.playSound(SoundEvents.SKELETON_SHOOT, 1.0F, 1.0F);
		level().addFreshEntity(arrow);
	}

	private Optional<Vec3d> dryPlace() {
		BlockPos feet = body.blockPosition();
		return BlockPos.findClosestMatch(feet, DRY_RADIUS, DRY_RADIUS, post.ground::canStand)
			.map(pos -> LevelGround.vector(Vec3.atBottomCenterOf(pos)));
	}

	private void goToSlot(LivingEntity enemy) {
		body.getLookControl().setLookAt(enemy, 30.0F, 30.0F);
		if (inReach(enemy) && !archer()) {
			stand();
			decideAgain();
			return;
		}
		if (canWalkStraight(enemy)) {
			wantsToMove = true;
			body.getNavigation().stop();
			trip = null;
			body.getMoveControl().setWantedPosition(enemy.getX(), enemy.getY(), enemy.getZ(), ATTACK_SPEED);
			return;
		}
		Trip wanted = new Trip(Purpose.ENEMY, enemy.getId(), LevelGround.vector(enemy.position()));
		walk(wanted, freeSlots(enemy), 0, ATTACK_SPEED);
	}

	private boolean canWalkStraight(LivingEntity enemy) {
		Vec3 way = enemy.position().subtract(body.position());
		double length = way.horizontalDistance();
		if (length > STRAIGHT_DISTANCE || Math.abs(way.y) > LEVEL_STEP || !body.hasLineOfSight(enemy)
				|| friendInFront(enemy)) {
			return false;
		}
		for (double part = 1; part < length; part++) {
			if (!post.ground.canStand(BlockPos.containing(body.position().add(way.scale(part / length))))) {
				return false;
			}
		}
		return true;
	}

	private Set<BlockPos> freeSlots(LivingEntity enemy) {
		Set<BlockPos> taken = new HashSet<>();
		post.group.slots().forEach((soldier, slot) -> {
			if (!soldier.equals(post.soldier.id)) {
				taken.add(slot);
			}
		});
		Set<BlockPos> free = new HashSet<>();
		int ring = 1 + (int) (enemy.getBbWidth() / 2);
		BlockPos centre = enemy.blockPosition();
		for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-ring, -1, -ring), centre.offset(ring, 1, ring))) {
			boolean onRing = Math.max(Math.abs(pos.getX() - centre.getX()), Math.abs(pos.getZ() - centre.getZ())) == ring;
			if (onRing && !taken.contains(pos) && post.ground.canStand(pos)
					&& post.ground.free(Vec3.atCenterOf(pos), enemy.getBoundingBox().getCenter())) {
				free.add(pos.immutable());
			}
		}
		return free;
	}

	private void goTo(Purpose purpose, Vec3d place, double speed) {
		BlockState feet = body.level().getBlockState(body.blockPosition());
		boolean inWire = feet.is(net.minecraft.world.level.block.Blocks.COBWEB)
			|| feet.is(net.minecraft.world.level.block.Blocks.SWEET_BERRY_BUSH);
		speed *= TrenchLine.wireSpeedFactor(CivilizationsMod.MILITARY.catalog(), post.squad(), inWire);
		Vec3d aim = new Vec3d(place.x(), post.ground.height(place), place.z());
		BlockPos end = LevelGround.block(aim);
		if (!closedPlaces.mayTry(end, aim, false, now)) {
			stand();
			return;
		}
		walk(new Trip(purpose, 0, purpose == Purpose.PATROL ? place : aim), Set.of(end), purpose == Purpose.PATROL ? 2 : 1,
			speed);
	}

	private void walk(Trip wanted, Set<BlockPos> ends, int accuracy, double fullSpeed) {
		double speed = fullSpeed * Suppression.speed(post.squad, now);
		wantsToMove = true;
		if (body instanceof SoldierBody rider && wanted.aim.subtract(position()).horizontalLength() > RIDE_FROM) {
			rider.takeTheHorse();
		}
		boolean goes = trip != null && trip.isFor(wanted) && !body.getNavigation().isDone();
		if (goes && !friendAhead && !searchAgain) {
			body.getNavigation().setSpeedModifier(speed);
			return;
		}
		if (ends.isEmpty() || failedBefore(wanted)) {
			fail(wanted);
			return;
		}
		if (now < nextSearch || !canSearch(body) || !post.budget.take(now)) {
			return;
		}
		nextSearch = now + SEARCH_INTERVAL;
		friendAhead = false;
		searchAgain = false;
		Path found = body.getNavigation().createPath(ends, accuracy);
		if (found == null || !helps(found, wanted.aim)) {
			failures.fail(attempt(wanted), position(), wanted.aim, now);
			lastFailure = Optional.of(new FailedSearch(body.blockPosition(),
				found == null ? LevelGround.block(wanted.aim) : found.getTarget()));
			fail(wanted);
			return;
		}
		trip = wanted;
		body.getNavigation().moveTo(found, speed);
		if (wanted.purpose == Purpose.ENEMY) {
			post.group.slots().put(post.soldier.id, found.getTarget());
		}
	}

	public static boolean canSearch(Mob body) {
		return !(body.getNavigation() instanceof CitizenPathNavigation navigation) || navigation.canSearchNow();
	}

	private boolean helps(Path found, Vec3d aim) {
		if (found.canReach()) {
			return true;
		}
		double distance = aim.subtract(position()).length();
		return distance > LONGEST_SEARCH && found.getEndNode() != null
			&& LevelGround.vector(found.getEndNode().asVec3()).subtract(aim).length() < distance - PROGRESS;
	}

	private Attempt attempt(Trip wanted) {
		return new Attempt(body.blockPosition(), wanted.enemy,
			wanted.purpose == Purpose.ENEMY ? BlockPos.ZERO : LevelGround.block(wanted.aim));
	}

	private boolean failedBefore(Trip wanted) {
		return !failures.mayTry(attempt(wanted), wanted.aim, false, now);
	}

	private void learnChanges() {
		if (post.group.lastBlockChange() < changesSeen) {
			return;
		}
		for (Vec3d block : post.group.changesSince(changesSeen)) {
			failures.blockChanged(block);
			closedPlaces.blockChanged(block);
		}
		changesSeen = now + 1;
	}

	private void fail(Trip wanted) {
		path = PathState.NONE;
		trip = null;
		searchAgain = false;
		body.getNavigation().stop();
		giveUp(wanted);
		searchBack();
		decideAgain();
	}

	private void giveUp(Trip wanted) {
		switch (wanted.purpose) {
			case ENEMY -> {
				if (!archer() || ++linesTried >= TRIES_FOR_A_LINE) {
					linesTried = 0;
					post.group.enemies().get(wanted.enemy).ifPresent(enemy ->
						mind().ifPresent(mind -> mind.cannotReach(post.soldier, enemy, now)));
				}
			}
			case PATROL -> mind().ifPresent(mind -> mind.patrol().cannotReach(post.soldier, wanted.aim, now));
			case PLACE -> closedPlaces.fail(LevelGround.block(wanted.aim), position(), wanted.aim, now);
		}
	}

	private void checkWayBack() {
		if (!wayBack && (post.group.lastBlockChange() > backChecked || now - backChecked >= FailedGoals.RETRY_TICKS)) {
			backChecked = Long.MIN_VALUE;
			searchBack();
		}
	}

	private void searchBack() {
		boolean isNew = post.group.lastBlockChange() > backChecked || backChecked == Long.MIN_VALUE
			|| now - backChecked >= FailedGoals.RETRY_TICKS;
		if (!isNew || !canSearch(body) || !post.budget.take(now)) {
			return;
		}
		backChecked = now;
		Vec3d retreat = plan.retreat();
		if (retreat.subtract(position()).horizontalLength() <= PROGRESS) {
			setWayBack(true);
			return;
		}
		Path back = body.getNavigation().createPath(LevelGround.block(retreat), 2);
		boolean open = back != null && helps(back, retreat);
		if (!open) {
			open = canReachSteadyFriend();
		}
		setWayBack(open);
	}

	private boolean canReachSteadyFriend() {
		return post.squad.members.stream()
			.filter(friend -> !friend.id.equals(post.soldier.id))
			.filter(friend -> friend.state == SoldierState.READY || friend.state == SoldierState.WOUNDED)
			.min(Comparator.comparingDouble(friend -> friend.position.subtract(position()).length()))
			.map(friend -> {
				if (friend.position.subtract(position()).horizontalLength() <= PROGRESS) {
					return true;
				}
				Path toFriend = body.getNavigation().createPath(LevelGround.block(friend.position), 2);
				return toFriend != null && helps(toFriend, friend.position);
			})
			.orElse(false);
	}

	private void setWayBack(boolean open) {
		wayBack = open;
		if (!open) {
			post.soldier.state = SoldierState.TRAPPED;
		} else if (post.soldier.state == SoldierState.TRAPPED) {
			post.soldier.state = SoldierState.READY;
			path = PathState.GOOD;
		}
	}

	private void setMark() {
		mark = position();
		markTick = now;
	}

	private void watchMovement() {
		if (!wantsToMove || body.hurtTime > 0) {
			setMark();
			return;
		}
		if (position().subtract(mark).length() >= STUCK_DISTANCE) {
			setMark();
			stuckTrip = null;
			triedAgain = false;
			return;
		}
		if (now - markTick < STUCK_TICKS || trip == null) {
			return;
		}
		setMark();
		path = PathState.STUCK;
		searchAgain = true;
		triedAgain = stuckTrip != null && stuckTrip.isFor(trip);
		stuckTrip = trip;
		if (triedAgain) {
			giveUp(trip);
			trip = null;
			stuckTrip = null;
		}
		decideAgain();
	}

	private void openDoors() {
		Path current = body.getNavigation().getPath();
		if (current == null || current.isDone()) {
			return;
		}
		BlockPos next = current.getNextNodePos();
		BlockState state = level().getBlockState(next);
		if (body instanceof SoldierBody && state.getBlock() instanceof DoorBlock door && DoorBlock.isWoodenDoor(state)
				&& !door.isOpen(state) && Vec3.atBottomCenterOf(next).distanceTo(body.position()) <= GATE_DISTANCE) {
			door.setOpen(body, level(), state, next, true);
			DoorClosing.remember(level(), next);
			return;
		}
		if (state.getBlock() instanceof FenceGateBlock && !state.getValue(FenceGateBlock.OPEN)
				&& Vec3.atBottomCenterOf(next).distanceTo(body.position()) <= GATE_DISTANCE) {
			level().setBlock(next, state.setValue(FenceGateBlock.OPEN, true), Block.UPDATE_ALL);
			level().playSound(null, next, SoundEvents.FENCE_GATE_OPEN, SoundSource.BLOCKS, 1.0F, 1.0F);
			DoorClosing.remember(level(), next);
		}
	}
}
