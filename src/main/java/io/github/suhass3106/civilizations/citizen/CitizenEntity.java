package io.github.suhass3106.civilizations.citizen;

import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.citizen.goal.AttackTargetGoal;
import io.github.suhass3106.civilizations.citizen.goal.BuildTaskGoal;
import io.github.suhass3106.civilizations.citizen.goal.CarryMessageGoal;
import io.github.suhass3106.civilizations.citizen.goal.FarmFieldGoal;
import io.github.suhass3106.civilizations.citizen.goal.FleeHostilesGoal;
import io.github.suhass3106.civilizations.citizen.goal.LeaveSiteGoal;
import io.github.suhass3106.civilizations.citizen.goal.PassDoorGoal;
import io.github.suhass3106.civilizations.citizen.goal.GuardGoal;
import io.github.suhass3106.civilizations.military.SoldierDriver;
import io.github.suhass3106.civilizations.military.gun.GunsmithTrades;
import io.github.suhass3106.civilizations.sim.military.Alarm;
import io.github.suhass3106.civilizations.citizen.goal.SleepInBedGoal;
import io.github.suhass3106.civilizations.citizen.goal.StayInVillageGoal;
import io.github.suhass3106.civilizations.citizen.goal.TeardownScaffoldingGoal;
import io.github.suhass3106.civilizations.citizen.goal.WorkInBuildingGoal;
import io.github.suhass3106.civilizations.citizen.goal.YieldAtDoorwayGoal;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.reputation.Standing;
import io.github.suhass3106.civilizations.world.CivServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.goal.LookAtTradingPlayerGoal;
import net.minecraft.world.entity.ai.goal.TradeWithPlayerGoal;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerData;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.npc.villager.VillagerType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class CitizenEntity extends Villager {
	private static final int HELD_BABY_AGE = -24000;
	private static final int STARTLED_TICKS = 200;
	private static final Brain.Provider<Villager> EMPTY_BRAIN = Brain.provider(BuiltInRegistries.MEMORY_MODULE_TYPE.stream().toList(), List.of(), brainOwner -> List.of());

	private int villageId = -1;
	private int citizenId = -1;
	private final GunsmithTrades gunsmithTrades = new GunsmithTrades();
	private Job job = Job.IDLE;
	private WorkItem task;
	private BlockPos destination;
	private BuildTaskGoal buildTaskGoal;
	private GuardGoal guardGoal;
	private long lastRestockDay = -1;
	private int startledUntilTick;
	private boolean carriesMessage;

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

	public long lastRestockDay() {
		return lastRestockDay;
	}

	public void markRestocked(long day) {
		lastRestockDay = day;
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

	public Optional<BlockPos> destination() {
		return Optional.ofNullable(destination);
	}

	public void sendTo(BlockPos spot) {
		destination = spot;
	}

	public void clearDestination() {
		destination = null;
	}

	boolean carriesMessage() {
		return carriesMessage;
	}

	void setCarriesMessage(boolean carries) {
		carriesMessage = carries;
	}

	public void show(Citizen record) {
		Job previous = job;
		job = record.job;
		ServerLevel server = (ServerLevel) level();
		boolean becameTrader = job == Job.TRADER && previous != Job.TRADER;
		Optional<TradeData> trade = becameTrader && record.tradeData != null
			? TradeData.decode(record.tradeData, server.registryAccess())
			: Optional.empty();
		VillagerData current = getVillagerData();
		Holder<VillagerType> type = resolve(server, Registries.VILLAGER_TYPE, record.variant, VillagerType.PLAINS);
		VillagerData data;
		if (job == Job.TRADER && !becameTrader && !record.child) {
			data = current.withType(type);
		} else {
			String profession = CitizenLooks.profession(job, record.child, record.nitwit,
				trade.map(TradeData::profession).or(() -> Optional.ofNullable(record.profession)));
			data = current.withType(type)
				.withProfession(resolve(server, Registries.VILLAGER_PROFESSION, profession, VillagerProfession.NONE))
				.withLevel(trade.map(TradeData::level).orElse(1));
		}
		if (!data.equals(current)) {
			setVillagerData(data);
		}
		if (trade.isPresent()) {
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
		if (job == Job.GUARD) {
			CivServer civ = CivServer.get(server.getServer());
			ItemStack wanted = village().map(v -> civ.garrisons().weapon(civ, v, citizenId)).orElse(ItemStack.EMPTY);
			if (!getMainHandItem().is(wanted.getItem())) {
				setItemInHand(InteractionHand.MAIN_HAND, wanted);
			}
		} else if (previous == Job.GUARD) {
			setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		}
	}

	private static <T> Holder<T> resolve(ServerLevel level, ResourceKey<? extends Registry<T>> registry, String id,
			ResourceKey<T> fallback) {
		Registry<T> lookup = level.registryAccess().lookupOrThrow(registry);
		Identifier parsed = Identifier.tryParse(id);
		return Optional.ofNullable(parsed)
			.flatMap(i -> lookup.get(ResourceKey.create(registry, i)))
			.<Holder<T>>map(h -> h)
			.orElseGet(() -> lookup.getOrThrow(fallback));
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		boolean hurt = super.hurtServer(level, source, amount);
		if (hurt) {
			startledUntilTick = tickCount + STARTLED_TICKS;
			if (source.getEntity() instanceof LivingEntity attacker) {
				CivServer civ = CivServer.get(level.getServer());
				civ.garrisons().attacked(civ, level, this, attacker);
			}
		}
		return hurt;
	}

	public boolean guardsNow() {
		return job == Job.GUARD && !isBaby() && (activity() == CitizenSchedule.Activity.WORK || startled());
	}

	public SoldierDriver driver() {
		return guardGoal.driver();
	}

	public boolean startled() {
		return tickCount < startledUntilTick;
	}

	public void leaveWorld() {
		if (isSleeping()) {
			stopSleeping();
		}
		discard();
	}

	@Override
	public void aiStep() {
		updateSwingTime();
		super.aiStep();
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide()) {
			return;
		}
		if (isSleeping() && activity() != CitizenSchedule.Activity.SLEEP) {
			stopSleeping();
		}
		if (isBaby() && getAge() > HELD_BABY_AGE) {
			setAge(HELD_BABY_AGE);
		}
		if (getTarget() != null && !CitizenTargets.keepTarget(this, getTarget())) {
			setTarget(null);
		}
		DoorwayTraffic.update(this);
		DoorClosing.tick(level());
	}

	@Override
	protected PathNavigation createNavigation(Level level) {
		return new CitizenPathNavigation(this, level);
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
		goalSelector.addGoal(0, new PassDoorGoal(this));
		goalSelector.addGoal(1, new FleeHostilesGoal(this));
		goalSelector.addGoal(1, new AttackTargetGoal(this));
		goalSelector.addGoal(1, new YieldAtDoorwayGoal(this));
		goalSelector.addGoal(1, new CarryMessageGoal(this));
		goalSelector.addGoal(1, new LeaveSiteGoal(this));
		buildTaskGoal = new BuildTaskGoal(this);
		goalSelector.addGoal(2, buildTaskGoal);
		guardGoal = new GuardGoal(this);
		goalSelector.addGoal(2, guardGoal);
		goalSelector.addGoal(2, new TeardownScaffoldingGoal(this));
		goalSelector.addGoal(3, new SleepInBedGoal(this));
		goalSelector.addGoal(4, new FarmFieldGoal(this));
		goalSelector.addGoal(4, new WorkInBuildingGoal(this));
		goalSelector.addGoal(5, new StayInVillageGoal(this));
		goalSelector.addGoal(6, new TradeWithPlayerGoal(this));
		goalSelector.addGoal(6, new LookAtTradingPlayerGoal(this));
		goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.5));
		goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
	}

	public List<BlockPos> intendedScaffolding() {
		if (buildTaskGoal == null || !(level() instanceof ServerLevel server)) {
			return List.of();
		}
		return buildTaskGoal.intendedScaffolding(server);
	}

	public Optional<Pos> plannedScaffoldColumn() {
		return buildTaskGoal == null ? Optional.empty() : buildTaskGoal.plannedColumn();
	}

	public Optional<Village> village() {
		if (!(level() instanceof ServerLevel server)) {
			return Optional.empty();
		}
		return Villages.byId(CivServer.get(server.getServer()).state(), villageId);
	}

	public Optional<Citizen> record() {
		return village().flatMap(v -> v.citizens.stream().filter(c -> c.id == citizenId).findFirst());
	}

	public CitizenSchedule.Activity activity() {
		Optional<Citizen> record = record();
		if (record.isEmpty()) {
			return CitizenSchedule.Activity.IDLE;
		}
		Citizen c = record.get();
		boolean alarm = level() instanceof ServerLevel server
			&& Alarm.active(CivServer.get(server.getServer()).state(), villageId);
		return CitizenSchedule.activity(level().getOverworldClockTime(), c.job, c.child, c.striking, task != null, c.id,
			alarm);
	}

	@Override
	public SoundEvent getAmbientSound() {
		return isBuilding() ? null : super.getAmbientSound();
	}

	private boolean isBuilding() {
		return task != null || job == Job.BUILDER && village()
			.filter(v -> !v.constructionQueue.isEmpty() || !v.backlog.isEmpty() || !v.scaffolding.isEmpty())
			.isPresent();
	}

	@Override
	public boolean canBreed() {
		return false;
	}

	@Override
	public MerchantOffers getOffers() {
		if (job == Job.GUNSMITH) {
			return gunsmithTrades.offers();
		}
		if (job != Job.TRADER) {
			return new MerchantOffers();
		}
		return super.getOffers();
	}

	@Override
	protected void rewardTradeXp(MerchantOffer offer) {
		if (job != Job.GUNSMITH) {
			super.rewardTradeXp(offer);
		} else if (getTradingPlayer() instanceof ServerPlayer player) {
			gunsmithTrades.sold(player, offer);
		}
	}

	@Override
	public boolean showProgressBar() {
		return job != Job.GUNSMITH && super.showProgressBar();
	}

	private boolean openShop(ServerPlayer player) {
		Optional<Village> village = village();
		if (job != Job.GUNSMITH || isBaby() || isSleeping() || isTrading() || village.isEmpty()) {
			return false;
		}
		gunsmithTrades.prepare(CivServer.get(player.level().getServer()), village.get(), citizenId, player);
		if (gunsmithTrades.offers().isEmpty()) {
			return false;
		}
		setTradingPlayer(player);
		openTradingScreen(player, getDisplayName(), gunsmithTrades.level());
		return true;
	}

	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		ItemStack held = player.getItemInHand(hand);
		boolean refused = !level().isClientSide() && player instanceof ServerPlayer serverPlayer
			&& standing(serverPlayer) != Standing.FRIENDLY && standing(serverPlayer) != Standing.NEUTRAL;
		boolean trades = job == Job.TRADER && !isBaby() && !isSleeping() && !getOffers().isEmpty();
		if (!refused && (trades || held.is(Items.NAME_TAG) || held.is(Items.LEAD))) {
			return super.mobInteract(player, hand);
		}
		if (!refused && player instanceof ServerPlayer serverPlayer && openShop(serverPlayer)) {
			return InteractionResult.SUCCESS;
		}
		if (!level().isClientSide()) {
			if (refused) {
				setUnhappyCounter(40);
			}
			playSound(SoundEvents.VILLAGER_NO, getSoundVolume(), getVoicePitch());
		}
		return InteractionResult.SUCCESS;
	}

	private Standing standing(ServerPlayer player) {
		if (!(level() instanceof ServerLevel server)) {
			return Standing.NEUTRAL;
		}
		CivServer civ = CivServer.get(server.getServer());
		Optional<Kingdom> kingdom = Kingdoms.of(civ.state(), villageId);
		if (kingdom.isEmpty()) {
			return Standing.NEUTRAL;
		}
		int rep = kingdom.get().reputation.getOrDefault(new PlayerRef(player.getUUID()), 0);
		return Standing.of(rep, civ.kingdomSettings());
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("civ_village", villageId);
		output.putInt("civ_citizen", citizenId);
		output.putLong("civ_restock_day", lastRestockDay);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		villageId = input.getIntOr("civ_village", -1);
		citizenId = input.getIntOr("civ_citizen", -1);
		lastRestockDay = input.getLongOr("civ_restock_day", -1);
	}
}
