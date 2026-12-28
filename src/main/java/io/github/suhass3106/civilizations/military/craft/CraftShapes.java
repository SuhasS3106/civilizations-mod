package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.military.craft.CraftKind;
import io.github.suhass3106.civilizations.sim.military.craft.CraftShape;
import io.github.suhass3106.civilizations.sim.military.craft.DeckSpot;
import io.github.suhass3106.civilizations.sim.military.craft.FlightDeck;
import io.github.suhass3106.civilizations.sim.military.craft.Weight;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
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
		buffer.writeBoolean(shape.deck().isPresent());
		if (shape.deck().isPresent()) {
			FlightDeck d = shape.deck().get();
			buffer.writeDouble(d.height());
			buffer.writeDouble(d.width());
			buffer.writeDouble(d.catapult());
			buffer.writeDouble(d.cable());
			buffer.writeVarInt(d.places().size());
			for (DeckSpot spot : d.places()) {
				buffer.writeDouble(spot.along());
				buffer.writeDouble(spot.across());
			}
		}
	}

	private static CraftShape read(RegistryFriendlyByteBuf buffer) {
		String model = buffer.readUtf();
		CraftKind kind = buffer.readEnum(CraftKind.class);
		int length = buffer.readVarInt();
		double width = buffer.readDouble();
		double height = buffer.readDouble();
		double seatHeight = buffer.readDouble();
		double speed = buffer.readDouble();
		double turnDegrees = buffer.readDouble();
		int waterDepth = buffer.readVarInt();
		CraftShape.Take take = new CraftShape.Take(buffer.readDouble(), buffer.readDouble());
		UnitType.Helm helm = new UnitType.Helm(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
		CraftShape.Handling handling = new CraftShape.Handling(buffer.readDouble(), buffer.readDouble());
		Weight weight = buffer.readEnum(Weight.class);
		Optional<FlightDeck> deck = Optional.empty();
		if (buffer.readBoolean()) {
			double deckHeight = buffer.readDouble();
			double deckWidth = buffer.readDouble();
			double catapult = buffer.readDouble();
			double cable = buffer.readDouble();
			int count = buffer.readVarInt();
			List<DeckSpot> places = new ArrayList<>(count);
			for (int i = 0; i < count; i++) {
				places.add(new DeckSpot(buffer.readDouble(), buffer.readDouble()));
			}
			deck = Optional.of(new FlightDeck(deckHeight, deckWidth, catapult, cable, places));
		}
		return new CraftShape(model, kind, length, width, height, seatHeight, speed, turnDegrees, waterDepth, take,
			helm, handling, weight, deck);
	}
}
