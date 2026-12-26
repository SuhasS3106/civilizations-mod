package io.github.suhass3106.civilizations.military.gun;

import io.github.suhass3106.civilizations.network.PayloadGuard;
import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.block.CivBlocks;
import io.github.suhass3106.civilizations.network.GunPayloads.GunAssemble;
import io.github.suhass3106.civilizations.network.GunPayloads.GunAttach;
import io.github.suhass3106.civilizations.network.GunPayloads.GunDetach;
import io.github.suhass3106.civilizations.network.GunPayloads.GunStyle;
import io.github.suhass3106.civilizations.sim.military.gun.Attachment;
import io.github.suhass3106.civilizations.sim.military.gun.GunBuild;
import io.github.suhass3106.civilizations.sim.military.gun.GunPlan;
import io.github.suhass3106.civilizations.sim.military.gun.GunStats;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringUtil;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class GunTableMenu extends AbstractContainerMenu {
	public enum Mode {
		ASSEMBLE,
		WORKBENCH
	}

	public static final int GUN_SLOT = GunPlan.MOST_PARTS;
	public static final int OWN_SLOTS = GUN_SLOT + 1;
	public static final int CHOOSE_BUTTON = Mode.values().length;
	private static final int INVENTORY_SLOTS = 36;

	public static final ExtendedMenuType<GunTableMenu, GunTableData> TYPE = Registry.register(BuiltInRegistries.MENU,
		Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "gun_table"),
		new ExtendedMenuType<>((id, inventory, data) -> new GunTableMenu(id, inventory, data, ContainerLevelAccess.NULL),
			ByteBufCodecs.fromCodec(GunTableData.CODEC)));

	private final GunTableData data;
	private final ContainerLevelAccess access;
	private final SimpleContainer table = new SimpleContainer(OWN_SLOTS);
	private final DataSlot mode = DataSlot.standalone();
	private final DataSlot chosen = DataSlot.standalone();

	private GunTableMenu(int id, Inventory inventory, GunTableData data, ContainerLevelAccess access) {
		super(TYPE, id);
		this.data = data;
		this.access = access;
		for (int i = 0; i < GunPlan.MOST_PARTS; i++) {
			addSlot(new PartSlot(i));
		}
		addSlot(new WorkSlot());
		addStandardInventorySlots(inventory, 0, 0);
		addDataSlot(mode);
		addDataSlot(chosen);
	}

	public static void register() {
		receive(GunAssemble.TYPE, (menu, player, message) -> menu.assemble(player, message.weaponId()));
		receive(GunAttach.TYPE, (menu, player, message) -> menu.attach(player, message.slot(), message.inventorySlot()));
		receive(GunDetach.TYPE, (menu, player, message) -> menu.detach(player, message.slot()));
		receive(GunStyle.TYPE, (menu, player, message) -> menu.style(message.colour(), message.name()));
	}

	private interface Action<T> {
		Optional<GunRefusal> run(GunTableMenu menu, ServerPlayer player, T message);
	}

	private static final PayloadGuard GUARD = new PayloadGuard();

	private static <T extends CustomPacketPayload> void receive(CustomPacketPayload.Type<T> type, Action<T> action) {
		ServerPlayNetworking.registerGlobalReceiver(type, (message, context) -> {
			if (!GUARD.allowRate(context.player().getUUID(), System.currentTimeMillis())) {
				return;
			}
			if (context.player().containerMenu instanceof GunTableMenu menu && menu.stillValid(context.player())) {
				action.run(menu, context.player(), message)
					.ifPresent(refusal -> context.player().sendOverlayMessage(refusal.text()));
			}
		});
	}

	public static void open(ServerPlayer player, BlockPos pos) {
		player.openMenu(new ExtendedMenuProvider<GunTableData>() {
			@Override
			public GunTableData getScreenOpeningData(ServerPlayer viewer) {
				return GunTableData.of(viewer);
			}

			@Override
			public Component getDisplayName() {
				return Component.translatable("block.civilizations.gun_table");
			}

			@Override
			public AbstractContainerMenu createMenu(int id, Inventory inventory, Player viewer) {
				return new GunTableMenu(id, inventory, GunTableData.of(player),
					ContainerLevelAccess.create(viewer.level(), pos));
			}
		});
	}

	public GunTableData data() {
		return data;
	}

	public Mode mode() {
		return Mode.values()[mode.get()];
	}

	public Optional<GunPlan> plan() {
		return chosen.get() < data.plans().size() ? Optional.of(data.plans().get(chosen.get())) : Optional.empty();
	}

	public ItemStack gun() {
		return table.getItem(GUN_SLOT);
	}

	public List<ItemStack> parts() {
		return IntStream.range(0, GunPlan.MOST_PARTS).mapToObj(table::getItem).toList();
	}

	@Override
	public boolean clickMenuButton(Player player, int button) {
		if (button < 0 || button >= CHOOSE_BUTTON + data.plans().size()) {
			return false;
		}
		if (player instanceof ServerPlayer) {
			clearContainer(player, table);
		}
		if (button < CHOOSE_BUTTON) {
			mode.set(button);
		} else {
			chosen.set(button - CHOOSE_BUTTON);
		}
		return true;
	}

	public Optional<GunRefusal> assemble(ServerPlayer player, String weaponId) {
		Optional<GunPlan> plan = plan().filter(p -> p.weaponId().equals(weaponId));
		if (mode() != Mode.ASSEMBLE || plan.isEmpty() || !gun().isEmpty()) {
			return Optional.of(GunRefusal.TABLE_IN_USE);
		}
		Optional<GunRefusal> refusal = GunTableData.of(player).refusal(weaponId);
		if (refusal.isPresent()) {
			return refusal;
		}
		Optional<GunBuild> build = GunParts.assemble(plan.get(), parts());
		if (build.isEmpty()) {
			return Optional.of(GunRefusal.WRONG_PARTS);
		}
		for (int i = 0; i < GunPlan.MOST_PARTS; i++) {
			table.removeItem(i, 1);
		}
		table.setItem(GUN_SLOT, GunParts.gun(build.get()));
		mode.set(Mode.WORKBENCH.ordinal());
		play(SoundEvents.SMITHING_TABLE_USE);
		return Optional.empty();
	}

	public Optional<GunRefusal> attach(ServerPlayer player, String slot, int inventorySlot) {
		Optional<GunBuild> build = GunParts.build(gun());
		Optional<GunStats> base = build.flatMap(b -> CivilizationsMod.MILITARY.gun(b.weaponId()));
		if (base.isEmpty()) {
			return Optional.of(GunRefusal.NO_GUN);
		}
		Optional<GunRefusal> refusal = GunTableData.of(player).refusal(build.get().weaponId());
		if (refusal.isPresent()) {
			return refusal;
		}
		if (inventorySlot < 0 || inventorySlot >= INVENTORY_SLOTS) {
			return Optional.of(GunRefusal.WRONG_SLOT);
		}
		ItemStack carried = player.getInventory().getItem(inventorySlot);
		Optional<Attachment> attachment = carried.isEmpty() ? Optional.empty()
			: CivilizationsMod.GUNS.attachment(GunParts.id(carried.getItem()));
		Optional<GunBuild> changed = attachment.flatMap(a -> build.get().detach(slot).attach(base.get(), slot, a));
		if (changed.isEmpty()) {
			return Optional.of(GunRefusal.WRONG_SLOT);
		}
		carried.shrink(1);
		change(changed.get());
		giveBack(player, build.get().attachments().get(slot));
		return Optional.empty();
	}

	public Optional<GunRefusal> detach(ServerPlayer player, String slot) {
		Optional<GunBuild> build = GunParts.build(gun());
		if (build.isEmpty()) {
			return Optional.of(GunRefusal.NO_GUN);
		}
		String old = build.get().attachments().get(slot);
		if (old == null) {
			return Optional.of(GunRefusal.WRONG_SLOT);
		}
		change(build.get().detach(slot));
		giveBack(player, old);
		return Optional.empty();
	}

	public Optional<GunRefusal> style(int colour, String name) {
		Optional<GunBuild> build = GunParts.build(gun());
		if (build.isEmpty()) {
			return Optional.of(GunRefusal.NO_GUN);
		}
		String clean = StringUtil.filterText(name).strip();
		String shorter = clean.substring(0, Math.min(clean.length(), GunBuild.LONGEST_NAME));
		change(build.get().styled(colour < 0 ? GunBuild.NO_COLOUR : colour & 0xFFFFFF, shorter));
		return Optional.empty();
	}

	private void change(GunBuild build) {
		ItemStack changed = gun().copy();
		GunParts.write(changed, build);
		table.setItem(GUN_SLOT, changed);
		play(SoundEvents.ARMOR_EQUIP_IRON.value());
	}

	private static void giveBack(ServerPlayer player, String attachmentId) {
		if (attachmentId != null) {
			player.getInventory().placeItemBackInInventory(GunParts.item(attachmentId));
		}
	}

	private void play(SoundEvent sound) {
		access.execute((level, pos) -> level.playSound(null, pos, sound, SoundSource.BLOCKS, 0.7F, 1));
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		Slot slot = slots.get(index);
		ItemStack moved = slot.getItem();
		if (moved.isEmpty()) {
			return ItemStack.EMPTY;
		}
		ItemStack before = moved.copy();
		boolean done = index < OWN_SLOTS ? moveItemStackTo(moved, OWN_SLOTS, slots.size(), true)
			: moveItemStackTo(moved, 0, OWN_SLOTS, false);
		if (!done) {
			return ItemStack.EMPTY;
		}
		slot.setByPlayer(moved.isEmpty() ? ItemStack.EMPTY : moved);
		slot.onTake(player, moved);
		return before;
	}

	@Override
	public boolean stillValid(Player player) {
		return stillValid(access, player, CivBlocks.GUN_TABLE);
	}

	@Override
	public void removed(Player player) {
		super.removed(player);
		access.execute((level, pos) -> clearContainer(player, table));
	}

	private final class PartSlot extends Slot {
		private final int part;

		private PartSlot(int part) {
			super(table, part, 0, 0);
			this.part = part;
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return isActive() && GunParts.fits(stack, plan().orElseThrow().parts().get(part));
		}

		@Override
		public void setByPlayer(ItemStack stack, ItemStack previous) {
			super.setByPlayer(stack, previous);
			if (!stack.isEmpty()) {
				play(SoundEvents.STONE_BUTTON_CLICK_ON);
			}
		}

		@Override
		public boolean isActive() {
			return mode() == Mode.ASSEMBLE&& plan().filter(p -> part < p.parts().size()).isPresent();
		}

		@Override
		public int getMaxStackSize() {
			return 1;
		}
	}

	private final class WorkSlot extends Slot {
		private WorkSlot() {
			super(table, GUN_SLOT, 0, 0);
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return isActive() && stack.getItem() instanceof GunItem;
		}

		@Override
		public boolean isActive() {
			return mode() == Mode.WORKBENCH;
		}

		@Override
		public int getMaxStackSize() {
			return 1;
		}
	}
}
