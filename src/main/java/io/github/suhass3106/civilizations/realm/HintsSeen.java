package io.github.suhass3106.civilizations.realm;

import com.mojang.serialization.Codec;
import io.github.suhass3106.civilizations.CivilizationsMod;
import java.util.HashSet;
import java.util.Set;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

public final class HintsSeen {
	private static final Codec<Set<String>> CODEC = Codec.STRING.listOf().xmap(
		list -> (Set<String>) new HashSet<>(list), set -> set.stream().sorted().toList());

	public static final AttachmentType<Set<String>> TYPE = AttachmentRegistry.create(
		Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "hints_seen"),
		builder -> builder.persistent(CODEC).copyOnDeath());

	private HintsSeen() {
	}

	public static Set<String> of(ServerPlayer player) {
		return Set.copyOf(player.getAttachedOrElse(TYPE, Set.of()));
	}

	public static void add(ServerPlayer player, String hintId) {
		Set<String> seen = new HashSet<>(of(player));
		seen.add(hintId);
		player.setAttached(TYPE, seen);
	}
}
