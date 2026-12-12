package io.github.suhass3106.civilizations.citizen;

import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerData;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.npc.villager.VillagerType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class CitizenEntity extends Villager {
	private static final int HELD_BABY_AGE = -24000;
	private static final Brain.Provider<Villager> EMPTY_BRAIN = Brain.provider(List.of());

	private int villageId = -1;
	private int citizenId = -1;
	private Job job = Job.IDLE;
	private WorkItem task;

	public CitizenEntity(EntityType<? extends Villager> type, Level level) {
		super(type, level);
	}

	public int villageId() {
		return villageId;
	}

	public int citizenId() {
		return citizenId;
	}

	public void bind(int villageId, int citizenId) {
		this.villageId = villageId;
		this.citizenId = citizenId;
	}

	public Job job() {
		return job;
	}

	public Optional<WorkItem> task() {
		return Optional.ofNullable(task);
	}

	public void assign(WorkItem item) {
		task = item;
	}

	public void clearTask() {
		task = null;
	}

	public void show(Citizen record) {
		Job previous = job;
		job = record.job;
		ServerLevel server = (ServerLevel) level();
		Optional<TradeData> trade = job == Job.TRADER && record.tradeData != null
			? TradeData.decode(record.tradeData, server.registryAccess())
			: Optional.empty();
		String profession = CitizenLooks.profession(job, record.child, record.nitwit,
			trade.map(TradeData::profession));
		VillagerData data = getVillagerData()
			.withType(server.registryAccess(), ResourceKey.create(Registries.VILLAGER_TYPE,
				Identifier.parse(record.variant)))
			.withProfession(server.registryAccess(), ResourceKey.create(Registries.VILLAGER_PROFESSION,
				Identifier.parse(profession)))
			.withLevel(trade.map(TradeData::level).orElse(1));
		if (!data.equals(getVillagerData())) {
			setVillagerData(data);
		}
		if (job == Job.TRADER && previous != Job.TRADER && trade.isPresent()) {
			setOffers(trade.get().offers());
			setVillagerXp(trade.get().xp());
		}
		if (record.child) {
			setBaby(true);
			setAge(HELD_BABY_AGE);
		} else if (isBaby()) {
			setBaby(false);
		}
		Component name = Component.literal(record.name);
		if (!name.equals(getCustomName())) {
			setCustomName(name);
			setCustomNameVisible(false);
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (!level().isClientSide() && isBaby() && getAge() > HELD_BABY_AGE) {
			setAge(HELD_BABY_AGE);
		}
	}

	@Override
	protected Brain<Villager> makeBrain(Brain.Packed packed) {
		return EMPTY_BRAIN.makeBrain(this, Brain.Packed.EMPTY);
	}

	@Override
	public void refreshBrain(ServerLevel level) {
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 0.5));
		goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 8.0F));
	}

	@Override
	public boolean canBreed() {
		return false;
	}

	@Override
	public MerchantOffers getOffers() {
		if (job != Job.TRADER) {
			return new MerchantOffers();
		}
		return super.getOffers();
	}

	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		ItemStack held = player.getItemInHand(hand);
		boolean trades = job == Job.TRADER && !isBaby() && !isSleeping() && !getOffers().isEmpty();
		if (trades || held.is(Items.NAME_TAG) || held.is(Items.LEAD)) {
			return super.mobInteract(player, hand);
		}
		if (!level().isClientSide()) {
			playSound(SoundEvents.VILLAGER_NO, getSoundVolume(), getVoicePitch());
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("civ_village", villageId);
		output.putInt("civ_citizen", citizenId);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		villageId = input.getIntOr("civ_village", -1);
		citizenId = input.getIntOr("civ_citizen", -1);
	}
}
