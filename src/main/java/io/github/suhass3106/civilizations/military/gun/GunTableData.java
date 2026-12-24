package io.github.suhass3106.civilizations.military.gun;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.persist.AttachmentCodecs;
import io.github.suhass3106.civilizations.persist.WeaponCodecs;
import io.github.suhass3106.civilizations.sim.military.Roles;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.military.gun.Attachment;
import io.github.suhass3106.civilizations.sim.military.gun.GunBuild;
import io.github.suhass3106.civilizations.sim.military.gun.GunPlan;
import io.github.suhass3106.civilizations.sim.military.gun.GunStats;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import io.github.suhass3106.civilizations.sim.research.Research;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;

public record GunTableData(List<WeaponType> guns, List<GunPlan> plans, List<Attachment> attachments, boolean kingdom,
		List<String> topics) {
	static final Codec<GunTableData> CODEC = RecordCodecBuilder.create(i -> i.group(
		WeaponCodecs.WEAPON.listOf().fieldOf("guns").forGetter(GunTableData::guns),
		AttachmentCodecs.PLAN.listOf().fieldOf("plans").forGetter(GunTableData::plans),
		AttachmentCodecs.ATTACHMENT.listOf().fieldOf("attachments").forGetter(GunTableData::attachments),
		Codec.BOOL.fieldOf("kingdom").forGetter(GunTableData::kingdom),
		Codec.STRING.listOf().fieldOf("topics").forGetter(GunTableData::topics)
	).apply(i, GunTableData::new));

	static GunTableData of(ServerPlayer player) {
		Optional<Set<String>> finished = finishedTopics(player);
		return new GunTableData(
			CivilizationsMod.GUNS.plans().stream()
				.flatMap(plan -> CivilizationsMod.MILITARY.catalog().weapon(plan.weaponId()).stream()).toList(),
			CivilizationsMod.GUNS.plans(), CivilizationsMod.GUNS.attachments(), finished.isPresent(),
			CivilizationsMod.GUNS.plans().stream().map(GunPlan::topic).distinct()
				.filter(finished.orElse(Set.of())::contains).toList());
	}

	private static Optional<Set<String>> finishedTopics(ServerPlayer player) {
		return CivServer.find(player.level().getServer()).map(CivServer::state)
			.flatMap(state -> Roles.kingdomOf(state, new PlayerRef(player.getUUID()))
				.map(kingdom -> Research.finished(state, kingdom.id)));
	}

	public Optional<GunPlan> plan(String weaponId) {
		return plans.stream().filter(plan -> plan.weaponId().equals(weaponId)).findFirst();
	}

	public Optional<GunStats> base(String weaponId) {
		return guns.stream().filter(gun -> gun.id().equals(weaponId)).findFirst().flatMap(WeaponType::gun);
	}

	public Optional<Attachment> attachment(String id) {
		return attachments.stream().filter(attachment -> attachment.id().equals(id)).findFirst();
	}

	public Optional<GunStats> stats(GunBuild build) {
		return base(build.weaponId()).map(base -> build.stats(base, this::attachment));
	}

	public Optional<GunRefusal> refusal(String weaponId) {
		if (!kingdom) {
			return Optional.of(GunRefusal.NO_KINGDOM);
		}
		return plan(weaponId).filter(plan -> topics.contains(plan.topic())).isPresent()
			? Optional.empty() : Optional.of(GunRefusal.NO_TOPIC);
	}
}
