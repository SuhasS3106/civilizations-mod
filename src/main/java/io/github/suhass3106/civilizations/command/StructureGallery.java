package io.github.suhass3106.civilizations.command;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.command.GalleryLayout.Item;
import io.github.suhass3106.civilizations.command.GalleryLayout.Slot;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

public final class StructureGallery {
	private static final String FOLDER = "structure";
	private static final String EXTENSION = ".nbt";
	private static final int SIGN_LINE_LENGTH = 15;

	public record Result(int placed, BlockPos from, BlockPos to) {
	}

	private StructureGallery() {
	}

	public static Result place(ServerLevel level, BlockPos origin) {
		StructureTemplateManager manager = level.getStructureManager();
		List<Item> items = new ArrayList<>();
		Map<String, StructureTemplate> templates = new HashMap<>();
		for (String id : templateIds(level)) {
			Optional<StructureTemplate> template = manager.get(Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, id));
			if (template.isEmpty()) {
				continue;
			}
			Vec3i size = template.get().getSize();
			items.add(new Item(id, size.getX(), size.getZ()));
			templates.put(id, template.get());
		}
		StructurePlaceSettings settings = new StructurePlaceSettings().addProcessor(BlockIgnoreProcessor.STRUCTURE_BLOCK);
		BlockPos far = origin;
		for (Slot slot : GalleryLayout.arrange(items)) {
			StructureTemplate template = templates.get(slot.id());
			BlockPos corner = origin.offset(slot.x(), 0, slot.z());
			template.placeInWorld(level, corner, corner, settings, level.getRandom(), Block.UPDATE_CLIENTS);
			Vec3i size = template.getSize();
			label(level, corner.offset(0, 1, size.getZ() + 1), slot.id());
			far = max(far, corner.offset(size.getX(), size.getY(), size.getZ() + 1));
		}
		return new Result(items.size(), origin, far);
	}

	static List<String> templateIds(ServerLevel level) {
		return level.getServer().getResourceManager()
			.listResources(FOLDER, id -> id.getPath().endsWith(EXTENSION)).keySet().stream()
			.filter(id -> id.getNamespace().equals(CivilizationsMod.MOD_ID))
			.map(id -> id.getPath().substring(FOLDER.length() + 1, id.getPath().length() - EXTENSION.length()))
			.sorted()
			.toList();
	}

	private static void label(ServerLevel level, BlockPos pos, String id) {
		level.setBlock(pos, Blocks.OAK_SIGN.defaultBlockState(), Block.UPDATE_CLIENTS);
		if (level.getBlockEntity(pos) instanceof SignBlockEntity sign) {
			sign.setText(signText(id), true);
			sign.setChanged();
			level.sendBlockUpdated(pos, sign.getBlockState(), sign.getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	private static SignText signText(String id) {
		SignText text = new SignText();
		List<String> lines = signLines(id);
		for (int i = 0; i < lines.size(); i++) {
			text = text.setMessage(i, Component.literal(lines.get(i)));
		}
		return text;
	}

	static List<String> signLines(String id) {
		List<String> lines = new ArrayList<>();
		for (String part : id.split("/")) {
			for (int start = 0; start < part.length() && lines.size() < 4; start += SIGN_LINE_LENGTH) {
				lines.add(part.substring(start, Math.min(part.length(), start + SIGN_LINE_LENGTH)));
			}
		}
		return lines;
	}

	private static BlockPos max(BlockPos a, BlockPos b) {
		return new BlockPos(Math.max(a.getX(), b.getX()), Math.max(a.getY(), b.getY()), Math.max(a.getZ(), b.getZ()));
	}
}
