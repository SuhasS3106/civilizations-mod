package io.github.suhass3106.civilizations.military.siege;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.military.Attackers;
import io.github.suhass3106.civilizations.military.craft.CraftSounds;
import io.github.suhass3106.civilizations.military.siege.Structures.Structure;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.siege.Bombardment;
import io.github.suhass3106.civilizations.sim.military.siege.Gates;
import io.github.suhass3106.civilizations.sim.military.siege.Stage;
import io.github.suhass3106.civilizations.sim.military.siege.StructureDamage;
import io.github.suhass3106.civilizations.sim.military.siege.StructureHealth;
import io.github.suhass3106.civilizations.sim.military.siege.StructureId;
import io.github.suhass3106.civilizations.sim.military.type.Blast;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Queue;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ExplosionParticleInfo;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class Blasts {
	public static final double LARGEST_RADIUS = 2;
	public static final int MOST_BLOCKS = 12;
	public static final int BLASTS_IN_A_TICK = 2;
	private static final double RESISTANCE_FOR_ONE_POWER = 3.5;
	private static final double GATE_MARGIN = 0.5;
	private static final Blast CRUSH = new Blast(0.1, 0, 0);
	private static final WeightedList<ExplosionParticleInfo> DUST = WeightedList.<ExplosionParticleInfo>builder()
		.add(new ExplosionParticleInfo(ParticleTypes.POOF, 0.5F, 1))
		.add(new ExplosionParticleInfo(ParticleTypes.SMOKE, 1, 1)).build();
	private static final Queue<Request> WAITING = new ArrayDeque<>();

	private record Request(ServerLevel level, Vec3 place, Blast blast, Entity shooter, OptionalInt kingdomId) {
	}

	private record Target(BlockPos pos, Optional<Structure> structure) {
	}

	private Blasts() {
	}

	public static void register() {
		ServerTickEvents.START_SERVER_TICK.register(server -> tick());
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> WAITING.clear());
	}

	public static void explode(ServerLevel level, Vec3 place, Blast blast, Entity shooter) {
		WAITING.add(new Request(level, place, blast, shooter, OptionalInt.empty()));
	}

	public static void explode(ServerLevel level, Vec3 place, Blast blast, int kingdomId) {
		WAITING.add(new Request(level, place, blast, null, OptionalInt.of(kingdomId)));
	}

	static void tick() {
		for (int i = 0; i < BLASTS_IN_A_TICK && !WAITING.isEmpty(); i++) {
			run(WAITING.poll());
		}
	}

	private static void run(Request request) {
		Vec3 place = request.place();
		request.level().explode(request.shooter(), Explosion.getDefaultDamageSource(request.level(), request.shooter()),
			null, place.x, place.y, place.z, (float) request.blast().power(), false, Level.ExplosionInteraction.NONE,
			ParticleTypes.EXPLOSION, ParticleTypes.EXPLOSION_EMITTER, DUST,
			BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.EMPTY));
		CraftSounds.explosion(request.level(), place, request.blast().power());
		CivServer civ = CivServer.get(request.level().getServer());
		OptionalInt attacker = request.kingdomId().isPresent() ? request.kingdomId()
			: Attackers.kingdom(civ.state(), request.shooter());
		attacker.ifPresent(kingdomId -> {
			hitTheGate(request, civ, kingdomId);
			breakBlocks(request, civ, kingdomId);
		});
	}

	private static void hitTheGate(Request request, CivServer civ, int kingdomId) {
		Vec3d place = new Vec3d(request.place().x, request.place().y, request.place().z);
		Gates.enemyNear(civ.state(), kingdomId, place, request.blast().blockRadius() + GATE_MARGIN).ifPresent(gate -> {
			Gates.damage(civ.state(), gate.id(), Bombardment.damage(request.blast()));
			civ.markDirty();
		});
	}

	private static void breakBlocks(Request request, CivServer civ, int kingdomId) {
		BlockPos centre = BlockPos.containing(request.place());
		Optional<Village> village = Villages.containing(civ.state(), Positions.toPos(centre));
		if (!isAllowed(civ.state(), village, kingdomId)) {
			return;
		}
		int reach = (int) Math.ceil(Math.min(request.blast().blockRadius(), LARGEST_RADIUS));
		List<Structure> structures = village
			.map(v -> Structures.near(request.level(), v, Positions.toPos(centre), reach))
			.orElse(List.of());
		Map<StructureId, Structure> hit = new HashMap<>();
		for (Target target : targets(request, centre, structures)) {
			request.level().destroyBlock(target.pos(), false, request.shooter());
			target.structure().ifPresent(structure -> hit.put(structure.id(), structure));
		}
		hit.values().forEach(structure -> damage(civ, structure, request.blast()));
	}

	public static void crush(ServerLevel level, List<BlockPos> blocks, Entity vehicle, OptionalInt kingdomId,
			boolean isDrivenByAPlayer) {
		CivServer civ = CivServer.get(level.getServer());
		Map<StructureId, Structure> hit = new HashMap<>();
		for (BlockPos block : blocks) {
			Pos pos = Positions.toPos(block);
			Optional<Village> village = Villages.containing(civ.state(), pos);
			boolean isFree = isDrivenByAPlayer && village.isEmpty();
			if (!isFree && (kingdomId.isEmpty() || !isAllowed(civ.state(), village, kingdomId.getAsInt()))) {
				continue;
			}
			Optional<Structure> structure = village.flatMap(v -> structureAt(Structures.near(level, v, pos, 0), pos));
			if (structure.isPresent() || CivilizationsMod.CONFIG.siegeBreaksOtherBlocks()) {
				level.destroyBlock(block, false, vehicle);
				structure.ifPresent(s -> hit.put(s.id(), s));
			}
		}
		hit.values().forEach(structure -> damage(civ, structure, CRUSH));
	}

	private static boolean isAllowed(CivWorldState state, Optional<Village> village, int kingdomId) {
		return village.isPresent()
			? Kingdoms.of(state, village.get().id).filter(owner -> Wars.atWar(state, owner.id, kingdomId)).isPresent()
			: state.kingdoms.stream().anyMatch(other -> Wars.atWar(state, other.id, kingdomId));
	}

	private static List<Target> targets(Request request, BlockPos centre, List<Structure> structures) {
		double radius = Math.min(request.blast().blockRadius(), LARGEST_RADIUS);
		int reach = (int) Math.ceil(radius);
		return BlockPos.betweenClosedStream(centre.offset(-reach, -reach, -reach), centre.offset(reach, reach, reach))
			.map(BlockPos::immutable)
			.filter(pos -> Vec3.atCenterOf(pos).distanceTo(request.place()) <= radius)
			.filter(pos -> isWeak(request.level().getBlockState(pos), request.blast()))
			.sorted(Comparator.comparingDouble((BlockPos pos) -> Vec3.atCenterOf(pos).distanceToSqr(request.place()))
				.thenComparing(Comparator.naturalOrder()))
			.map(pos -> new Target(pos, structureAt(structures, Positions.toPos(pos))))
			.filter(target -> target.structure().isPresent() || CivilizationsMod.CONFIG.siegeBreaksOtherBlocks())
			.limit(Math.min(request.blast().maxBlocks(), MOST_BLOCKS))
			.toList();
	}

	private static boolean isWeak(BlockState state, Blast blast) {
		return Structures.mayBreak(state)
			&& state.getBlock().getExplosionResistance() <= blast.power() * RESISTANCE_FOR_ONE_POWER;
	}

	private static Optional<Structure> structureAt(List<Structure> structures, Pos pos) {
		return structures.stream().filter(structure -> structure.contains(pos)).findFirst();
	}

	private static void damage(CivServer civ, Structure structure, Blast blast) {
		structure.damage(civ.state(), Bombardment.damage(blast));
		StructureDamage damage = civ.state().military.records.siegeDamage.structures.get(structure.id());
		if (damage != null && damage.shown() == Stage.WHOLE) {
			StructureHealth.show(civ.state(), damage, Stage.DAMAGED);
		}
		civ.markDirty();
	}
}
