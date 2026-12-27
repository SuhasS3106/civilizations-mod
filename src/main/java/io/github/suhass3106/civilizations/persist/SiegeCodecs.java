package io.github.suhass3106.civilizations.persist;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.suhass3106.civilizations.sim.military.siege.Gate;
import io.github.suhass3106.civilizations.sim.military.siege.SiegeDamage;
import io.github.suhass3106.civilizations.sim.military.siege.Stage;
import io.github.suhass3106.civilizations.sim.military.siege.StructureDamage;
import io.github.suhass3106.civilizations.sim.military.siege.StructureId;
import java.util.List;

final class SiegeCodecs {
	private static final Codec<StructureId> STRUCTURE_ID = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("village").forGetter(StructureId::villageId),
		Limits.oneOf(StructureId.Part.class).fieldOf("part").forGetter(StructureId::part),
		Codec.INT.fieldOf("number").forGetter(StructureId::number)
	).apply(i, StructureId::new));

	private static final Codec<StructureDamage> STRUCTURE = RecordCodecBuilder.create(i -> i.group(
		STRUCTURE_ID.fieldOf("id").forGetter(StructureDamage::id),
		Limits.aboveZero("full").fieldOf("full").forGetter(StructureDamage::full),
		Limits.atLeastZero("lost").fieldOf("lost").forGetter(StructureDamage::lost),
		Limits.oneOf(Stage.class).optionalFieldOf("shown", Stage.WHOLE).forGetter(StructureDamage::shown),
		DefinitionCodecs.EFFECTS.optionalFieldOf("stopped").forGetter(StructureDamage::stopped),
		Codec.BOOL.optionalFieldOf("repairing", false).forGetter(StructureDamage::repairing)
	).apply(i, StructureDamage::new));

	private static final Codec<Gate> GATE = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("id").forGetter(Gate::id),
		Codec.INT.fieldOf("village").forGetter(Gate::villageId),
		StateCodecs.POS.fieldOf("corner").forGetter(Gate::corner),
		Codec.BOOL.fieldOf("along_x").forGetter(Gate::alongX),
		Limits.atLeastOne("width").fieldOf("width").forGetter(Gate::width),
		Limits.atLeastOne("height").fieldOf("height").forGetter(Gate::height),
		Codec.BOOL.optionalFieldOf("open", false).forGetter(Gate::open),
		Limits.atLeastZero("lost").optionalFieldOf("lost", 0.0).forGetter(Gate::lost)
	).apply(i, Gate::new));

	static final Codec<SiegeDamage> DAMAGE = RecordCodecBuilder.create(i -> i.group(
		STRUCTURE.listOf().optionalFieldOf("structures", List.of())
			.forGetter(damage -> List.copyOf(damage.structures.values())),
		GATE.listOf().optionalFieldOf("gates", List.of()).forGetter(damage -> List.copyOf(damage.gates.values()))
	).apply(i, (structures, gates) -> {
		SiegeDamage damage = new SiegeDamage();
		structures.forEach(structure -> damage.structures.put(structure.id(), structure));
		gates.forEach(gate -> damage.gates.put(gate.id(), gate));
		return damage;
	}));

	private SiegeCodecs() {
	}
}
