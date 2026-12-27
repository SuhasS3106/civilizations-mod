package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.citizen.CivEntities;
import io.github.suhass3106.civilizations.military.Attackers;
import io.github.suhass3106.civilizations.military.siege.Blasts;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.air.AirFire;
import io.github.suhass3106.civilizations.sim.military.battle.MissileFlight;
import io.github.suhass3106.civilizations.sim.military.craft.Crew;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.Optional;
import java.util.SplittableRandom;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class MissileProjectile extends StoneProjectile {
	private static final int SMOKE = 20;
	private static final double BURST_POWER = 1;

	private MissileFlight flight;
	private WeaponType weapon;
	private Integer targetId;
	private Vec3d aim;
	private int kingdomId;
	private boolean isFiredByAPlayer;

	public MissileProjectile(EntityType<? extends MissileProjectile> type, Level level) {
		super(type, level);
	}

	static MissileProjectile launch(ServerLevel level, Vec3 from, Vec3 to, WeaponType weapon, CraftBody shooter,
			Optional<Craft> target) {
		return launch(level, new GunCrew.Shell(from, vec(to.subtract(from)).normalize(), to), weapon, shooter, target);
	}

	static MissileProjectile launch(ServerLevel level, GunCrew.Shell shell, WeaponType weapon, CraftBody shooter,
			Optional<Craft> target) {
		Vec3 from = shell.from();
		Vec3 to = shell.target();
		CivWorldState state = CivServer.get(level.getServer()).state();
		MissileProjectile missile = new MissileProjectile(CivEntities.MISSILE, level);
		boolean decoyed = target.filter(craft -> AirFire.isDecoyed(state, CivilizationsMod.MILITARY.catalog(), craft,
			level.getRandom().nextDouble())).isPresent();
		missile.load(weapon.id());
		missile.weapon = weapon;
		missile.aim = vec(to);
		missile.targetId = target.map(craft -> craft.id).orElse(null);
		missile.kingdomId = Attackers.kingdom(state, shooter).orElse(0);
		missile.isFiredByAPlayer = shooter.driver().isPresent();
		missile.flight = missile.isFiredByAPlayer
			? MissileFlight.launchByAPlayer(vec(from), missile.aim, weapon.reach(), decoyed, shooter.motion().velocity())
				.pointed(shell.velocity())
			: MissileFlight.launch(vec(from), missile.aim, weapon.reach(), decoyed);
		missile.fly(level, from, missile.flight.speed(), weapon.blast().orElseThrow(), shooter);
		return missile;
	}

	@Override
	protected Item getDefaultItem() {
		return Items.FIREWORK_ROCKET;
	}

	@Override
	protected double getDefaultGravity() {
		return 0;
	}

	@Override
	public void tick() {
		if (!(level() instanceof ServerLevel level) || flight == null) {
			super.tick();
			return;
		}
		CivServer civ = CivServer.get(level.getServer());
		Optional<Craft> target = target(civ);
		if (target.filter(craft -> !craft.bodied).isPresent() || leavesTheArea(level)) {
			calculate(civ);
			discard();
			return;
		}
		Optional<Vec3d> place = targetId == null ? Optional.of(aim) : target.map(craft -> middle(civ, craft));
		flight = flight.from(vec(position())).next(place);
		setDeltaMovement(flight.speed().x(), flight.speed().y(), flight.speed().z());
		super.tick();
		if (isRemoved()) {
			return;
		}
		if (place.filter(flight::hits).isPresent()) {
			target.ifPresentOrElse(craft -> strike(level, civ, craft),
				() -> explodeOrBurst(level, new EntityHitResult(this, new Vec3(aim.x(), aim.y(), aim.z()))));
		} else if (flight.isOver()) {
			burst(level);
		}
	}

	private boolean leavesTheArea(ServerLevel level) {
		Vec3 next = position().add(getDeltaMovement());
		return !level.isPositionEntityTicking(BlockPos.containing(next));
	}

	private Optional<Craft> target(CivServer civ) {
		return Optional.ofNullable(targetId).flatMap(id -> Crew.craft(civ.state(), id));
	}

	private static Vec3d middle(CivServer civ, Craft craft) {
		return civ.craftBodies().body(craft.id)
			.map(body -> new Vec3d(body.getX(), body.getY() + body.shape().height() / 2, body.getZ()))
			.orElse(craft.motion.position());
	}

	boolean calculate(CivServer civ) {
		Optional<Craft> target = target(civ)
			.filter(craft -> flight.from(vec(position())).reaches(MissileFlight.straightOn(craft)));
		target.ifPresent(craft -> hurt(civ, craft));
		return target.isPresent();
	}

	private void hurt(CivServer civ, Craft craft) {
		AirFire.strike(civ.state(), CivilizationsMod.MILITARY.catalog(), craft, weapon,
			new SplittableRandom(level().getGameTime() * 31 + craft.id));
		civ.markDirty();
	}

	private void strike(ServerLevel level, CivServer civ, Craft craft) {
		boolean isInTheAir = craft.mission != null && craft.mission.manoeuvre().flies();
		if (isInTheAir) {
			hurt(civ, craft);
			burst(level);
			return;
		}
		civ.craftBodies().body(craft.id).ifPresent(body -> body.hurtServer(level,
			level.damageSources().thrown(this, shooter()), (float) weapon.damage()));
		explodeOrBurst(level, new EntityHitResult(this, position()));
	}

	private void explodeOrBurst(ServerLevel level, HitResult result) {
		if (flight.lost() || !mayHit(CivServer.get(level.getServer()).state(), result.getLocation())) {
			burst(level);
		} else {
			super.onHit(result);
		}
	}

	private boolean mayHit(CivWorldState state, Vec3 place) {
		return isFiredByAPlayer && Blasts.mayBreakInPeace(shooter()) || isAtWarHere(state, place);
	}

	private boolean isAtWarHere(CivWorldState state, Vec3 place) {
		return Villages.containing(state, Positions.toPos(BlockPos.containing(place)))
			.flatMap(village -> Kingdoms.of(state, village.id))
			.filter(owner -> !Wars.atWar(state, owner.id, kingdomId)).isEmpty();
	}

	private void burst(ServerLevel level) {
		level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY(), getZ(), SMOKE, 0.6, 0.6, 0.6, 0.05);
		CraftSounds.explosion(level, position(), BURST_POWER);
		discard();
	}

	private boolean isOfTheTarget(Entity entity) {
		CraftBody body = entity instanceof CraftBody craft ? craft : null;
		if (body == null && level() instanceof ServerLevel level) {
			return target(CivServer.get(level.getServer())).flatMap(craft ->
				CivServer.get(level.getServer()).craftBodies().body(craft.id))
				.filter(craft -> entity instanceof CraftPart part && part.isPartOf(craft)).isPresent();
		}
		return body != null && body.craftId().filter(id -> id.equals(targetId)).isPresent();
	}

	@Override
	protected boolean canHitEntity(Entity entity) {
		return (targetId == null || isOfTheTarget(entity)) && super.canHitEntity(entity);
	}

	@Override
	protected void onHit(HitResult result) {
		if (!(level() instanceof ServerLevel level) || flight == null) {
			return;
		}
		CivServer civ = CivServer.get(level.getServer());
		Optional<Craft> target = target(civ);
		if (result instanceof EntityHitResult && target.isPresent()) {
			if (flight.lost()) {
				return;
			}
			setPos(result.getLocation());
			strike(level, civ, target.get());
			return;
		}
		explodeOrBurst(level, result);
	}

	private static Vec3d vec(Vec3 place) {
		return new Vec3d(place.x, place.y, place.z);
	}
}
