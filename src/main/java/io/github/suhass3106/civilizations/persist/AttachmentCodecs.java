package io.github.suhass3106.civilizations.persist;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.suhass3106.civilizations.sim.military.gun.Attachment;
import io.github.suhass3106.civilizations.sim.military.gun.GunBuild;
import io.github.suhass3106.civilizations.sim.military.gun.GunNumber;
import io.github.suhass3106.civilizations.sim.military.gun.GunPlan;
import java.util.Map;

public final class AttachmentCodecs {
	public static final Codec<Attachment> ATTACHMENT = RecordCodecBuilder.create(i -> i.group(
		Codec.STRING.fieldOf("id").forGetter(Attachment::id),
		Codec.STRING.fieldOf("slot").forGetter(Attachment::slot),
		Codec.STRING.fieldOf("era").forGetter(Attachment::era),
		Codec.unboundedMap(Limits.oneOf(GunNumber.class), Limits.aboveZero("factor")).fieldOf("factors")
			.forGetter(Attachment::factors)
	).apply(i, Attachment::new));

	public static final Codec<GunBuild> BUILD = RecordCodecBuilder.create(i -> i.group(
		Codec.STRING.fieldOf("weapon").forGetter(GunBuild::weaponId),
		Codec.STRING.optionalFieldOf("metal", "").forGetter(GunBuild::barrelMetal),
		Codec.STRING.optionalFieldOf("wood", "").forGetter(GunBuild::stockWood),
		Codec.unboundedMap(Codec.STRING, Codec.STRING).optionalFieldOf("attachments", Map.of())
			.forGetter(GunBuild::attachments),
		Codec.INT.optionalFieldOf("colour", GunBuild.NO_COLOUR).forGetter(GunBuild::stockColour),
		Codec.STRING.optionalFieldOf("name", "").forGetter(GunBuild::name),
		Codec.STRING.optionalFieldOf("maker", "").forGetter(GunBuild::maker),
		Limits.wholeAtLeastZero("extra_slots").optionalFieldOf("extra_slots", 0).forGetter(GunBuild::extraSlots)
	).apply(i, GunBuild::new));

	public static final Codec<GunPlan> PLAN = RecordCodecBuilder.create(i -> i.group(
		Codec.STRING.fieldOf("gun").forGetter(GunPlan::weaponId),
		Codec.STRING.fieldOf("topic").forGetter(GunPlan::topic),
		Codec.STRING.listOf(1, GunPlan.MOST_PARTS).fieldOf("parts").forGetter(GunPlan::parts)
	).apply(i, GunPlan::new));

	private AttachmentCodecs() {
	}
}
