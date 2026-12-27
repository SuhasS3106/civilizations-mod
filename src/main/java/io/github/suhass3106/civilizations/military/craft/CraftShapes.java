package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.military.craft.CraftKind;
import io.github.suhass3106.civilizations.sim.military.craft.CraftShape;
import io.github.suhass3106.civilizations.sim.military.craft.Weight;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityDataRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.resources.Identifier;

public final class CraftShapes {
	private static final StreamCodec<RegistryFriendlyByteBuf, CraftShape> CODEC =
		StreamCodec.of(CraftShapes::write, CraftShapes::read);

	static final EntityDataSerializer<CraftShape> SERIALIZER = EntityDataSerializer.forValueType(CODEC);

	private CraftShapes() {
	}

	public static void register() {
		FabricEntityDataRegistry.register(
			Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "craft_shape"), SERIALIZER);
	}

	private static void write(RegistryFriendlyByteBuf buffer, CraftShape shape) {
		buffer.writeUtf(shape.model());
		buffer.writeEnum(shape.kind());
		buffer.writeVarInt(shape.length());
		buffer.writeDouble(shape.width());
		buffer.writeDouble(shape.height());
		buffer.writeDouble(shape.seatHeight());
		buffer.writeDouble(shape.speed());
		buffer.writeDouble(shape.turnDegrees());
		buffer.writeVarInt(shape.waterDepth());
		buffer.writeDouble(shape.take().slowest());
		buffer.writeDouble(shape.take().acceleration());
		buffer.writeDouble(shape.helm().ahead());
		buffer.writeDouble(shape.helm().right());
		buffer.writeDouble(shape.helm().height());
		buffer.writeDouble(shape.handling().boostSpeed());
		buffer.writeDouble(shape.handling().agility());
		buffer.writeEnum(shape.weight());
	}

	private static CraftShape read(RegistryFriendlyByteBuf buffer) {
		return new CraftShape(buffer.readUtf(), buffer.readEnum(CraftKind.class), buffer.readVarInt(),
			buffer.readDouble(), buffer.readDouble(), buffer.readDouble(), buffer.readDouble(), buffer.readDouble(),
			buffer.readVarInt(), new CraftShape.Take(buffer.readDouble(), buffer.readDouble()),
			new UnitType.Helm(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()),
			new CraftShape.Handling(buffer.readDouble(), buffer.readDouble()), buffer.readEnum(Weight.class));
	}
}
