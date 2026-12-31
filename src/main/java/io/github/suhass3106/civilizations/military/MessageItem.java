package io.github.suhass3106.civilizations.military;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.economy.CivItems;
import io.github.suhass3106.civilizations.persist.MilitaryCodecs;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.Members;
import io.github.suhass3106.civilizations.sim.military.news.Message;
import io.github.suhass3106.civilizations.sim.military.news.Messages;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Vectors;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class MessageItem extends Item {
	private static final long TICKS_IN_A_MINUTE = 1200;

	public static final DataComponentType<Message> MESSAGE = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "message"),
		DataComponentType.<Message>builder().persistent(MilitaryCodecs.MESSAGE).build());

	public MessageItem(Properties properties) {
		super(properties);
	}

	public static ItemStack stack(Message message) {
		ItemStack stack = new ItemStack(CivItems.MESSAGE);
		stack.set(MESSAGE, message);
		return stack;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		Message message = stack.get(MESSAGE);
		if (message == null) {
			return InteractionResult.PASS;
		}
		if (player instanceof ServerPlayer reader) {
			CivServer civ = CivServer.get(reader.level().getServer());
			if (handOver(civ, reader, message)) {
				stack.shrink(1);
				civ.markDirty();
			}
		}
		return InteractionResult.SUCCESS;
	}

	private static boolean handOver(CivServer civ, ServerPlayer reader, Message message) {
		CivWorldState state = civ.state();
		PlayerRef player = new PlayerRef(reader.getUUID());
		Optional<Kingdom> receiver = Kingdoms.byId(state, message.kingdomId());
		if (Messages.handOver(state, message, player, Vectors.of(reader.position()))) {
			if (!Members.isMember(state, receiver.orElseThrow().id, player)) {
				reader.sendSystemMessage(Component.translatable("civilizations.message.message_given",
					receiver.get().name));
			}
			return true;
		}
		List<Object> words = new ArrayList<>(message.words());
		words.add(Math.max(0, state.lastTick - message.sentTick()) / TICKS_IN_A_MINUTE);
		reader.sendSystemMessage(Component.translatable("civilizations.message.message_to",
			receiver.map(kingdom -> kingdom.name).orElse("?"),
			Component.translatable("civilizations.message.news." + message.event(), words.toArray())));
		return false;
	}
}
