package io.github.suhass3106.civilizations.network;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.Joints;
import io.github.suhass3106.civilizations.sim.rail.LineQuote;
import io.github.suhass3106.civilizations.sim.rail.Range;
import io.github.suhass3106.civilizations.sim.rail.train.CarKind;
import io.github.suhass3106.civilizations.sim.rail.train.TrainPhase;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.BuildingCountRequirement;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.sim.construction.CoinsCost;
import io.github.suhass3106.civilizations.sim.construction.ConstructionJob;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.LevelDefinition;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.sim.construction.WorkKind;
import io.github.suhass3106.civilizations.sim.economy.LinkKind;
import io.github.suhass3106.civilizations.sim.economy.LinkState;
import io.github.suhass3106.civilizations.sim.kingdom.Banner;
import io.github.suhass3106.civilizations.sim.kingdom.ClaimRefusal;
import io.github.suhass3106.civilizations.sim.kingdom.StationTowns.Stage;
import io.github.suhass3106.civilizations.sim.military.news.Telegraph;
import io.github.suhass3106.civilizations.sim.military.siege.StructureId;
import io.github.suhass3106.civilizations.sim.military.tactic.Appeal;
import io.github.suhass3106.civilizations.sim.reputation.Standing;
import io.github.suhass3106.civilizations.sim.world.ResourceLands.Resource;
import io.github.suhass3106.civilizations.ui.view.ForecastTile;
import io.github.suhass3106.civilizations.ui.view.MapWindow.TileKey;
import io.github.suhass3106.civilizations.ui.view.RealmView;
import io.github.suhass3106.civilizations.ui.view.RealmViews;
import io.github.suhass3106.civilizations.ui.view.ResourceTally;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import org.junit.jupiter.api.Test;

class RealmPayloadsTest {
	private static RealmView view() {
		List<BuildingDefinition> definitions = List.of(
			new BuildingDefinition(Building.HOUSE, "housing", List.of(
				new LevelDefinition("house", List.of(new CoinsCost(30)), List.of(),
					new Effects(4, 0, 0, 0, false, 0))), 1),
			new BuildingDefinition(Building.TOWN_HALL, "government", List.of(
				new LevelDefinition("hall", List.of(new CoinsCost(50)), List.of(), new Effects(0, 0, 0, 40, true, 0)),
				new LevelDefinition("hall2", List.of(new CoinsCost(100)),
					List.of(new BuildingCountRequirement(Building.HOUSE, 2)), new Effects(0, 0, 0, 60, true, 0))), 2));
		Village v = new Village(1, "Ashford", new Pos(0, 64, 0), 42L);
		v.buildRadius = 40;
		v.treasury.deposit(200);
		Building house = new Building(v.newId(), Building.HOUSE, 1, new Pos(5, 64, 5), 0,
			Set.of(new Pos(5, 64, 5), new Pos(6, 64, 6)), 4, 0);
		v.buildings.add(house);
		v.buildings.add(new Building(v.newId(), Building.TOWN_HALL, 1, new Pos(0, 64, 0), 0,
			Set.of(new Pos(0, 64, 0)), 0, 0));
		Citizen citizen = new Citizen(v.newId(), "Ada", false, false);
		citizen.job = Job.BUILDER;
		v.citizens.add(citizen);
		v.jobTargets.put(Job.BUILDER, 1);
		v.constructionQueue.add(new ConstructionJob(9, ConstructionJob.Type.UPGRADE, house, Effects.NONE,
			List.of(new WorkItem(WorkKind.PLACE, new Pos(1, 65, 1), "minecraft:stone", 1.0))));
		v.log("civilizations:house finished");
		byte[] colours = new byte[9];
		colours[4] = 42;
		ViewPart.MapPart map = new ViewPart.MapPart(3, -1, -1, 3, colours);
		return RealmViews.build(v, "medieval", SimConfig.defaults(), definitions, true,
			List.of(new ViewPart.Marker(2, 3, Job.BUILDER)), map, 3, new ViewPart.LinesPart(List.of(
				new ViewPart.LineRow(4, "Alpha", "Beta", EdgeStatus.ACTIVE, 200, 200, 450, List.of(new ViewPart.TrainRow(9,
					TrainPhase.CRUISING, 12, java.util.Map.of("minecraft:oak_log", 5L), 2,
					List.of(CarKind.LOCOMOTIVE, CarKind.WAGON), java.util.Map.of("minecraft:wheat", 32L),
					List.of(new ViewPart.StopRow(1, "Alpha")), List.of(), Optional.empty())),
					1, 2, 40.5, true, 3, 1, false, List.of(), true, false, 5),
					new ViewPart.LineRow(5, "Beta", "Gamma", EdgeStatus.QUOTED, 0, 412, 2960, List.of(), 2, 3, 0, false,
						1, 0, true, List.of(new ViewPart.QuoteRow(new LineQuote(2, 1648, 860, 452, 7, 36000,
							new Joints(List.of(new Range(40, 160.5)))), 12000)), false, true, 0)),
				List.of(new ViewPart.StationRow(1, "Alpha", 10, -20)),
				new ViewPart.RailTerms(2, 4096, 256, 8), List.of(new ViewPart.TrainRow(10, TrainPhase.DOCKED, 0,
					java.util.Map.of(), 0, List.of(CarKind.LOCOMOTIVE), java.util.Map.of(), List.of(),
					List.of(new ViewPart.StopRow(2, "Beta")), Optional.of("Gamma")))));
	}

	@Test
	void lineActionRoundTripsEachVerb() {
		for (RealmPayloads.LineVerb verb : RealmPayloads.LineVerb.values()) {
			RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
			RealmPayloads.LineAction action = new RealmPayloads.LineAction(17, verb, 3);
			RealmPayloads.LineAction.CODEC.encode(buf, action);
			assertEquals(action, RealmPayloads.LineAction.CODEC.decode(buf));
			assertEquals(0, buf.readableBytes());
		}
	}

	@Test
	void deltaRoundTrips() {
		RealmView view = view();
		FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
		RealmPartCodec.writeAll(buf, view.parts());
		List<ViewPart> read = RealmPartCodec.readAll(buf);
		assertEquals(view.parts(), read);
		assertArrayEquals(view.map().colours(), ((ViewPart.MapPart) read.get(6)).colours());
		assertEquals(0, buf.readableBytes());
	}

	@Test
	void plansRoundTrip() {
		ViewPart.PlansPart plans = new ViewPart.PlansPart(List.of(
			new ViewPart.ArmyPlansRow(7, "First Army", List.of(
				new ViewPart.PlanRow("flank", Appeal.Reason.STRONGER, 72),
				new ViewPart.PlanRow("hold_the_line", Appeal.Reason.SHOOTERS, 58)))),
			List.of(new ViewPart.ReportRow(12, -1, 5, 300, "Brenn"), new ViewPart.ReportRow(3, 1, 9, 0, "")));
		FriendlyByteBuf partBuf = new FriendlyByteBuf(Unpooled.buffer());
		RealmPartCodec.writeAll(partBuf, List.of(plans));
		assertEquals(List.of(plans), RealmPartCodec.readAll(partBuf));
		assertEquals(0, partBuf.readableBytes());
	}

	@Test
	void damageRoundTrips() {
		ViewPart.DamagePart damage = new ViewPart.DamagePart(List.of(
			new ViewPart.DamageRow(StructureId.building(4, 7), "civilizations:house", 35,
				List.of(new ViewPart.CostRow("civilizations:wood", 14, 2)), false),
			new ViewPart.DamageRow(StructureId.wall(4, 0), "civilizations:gate", 1, List.of(), true)), true);
		FriendlyByteBuf partBuf = new FriendlyByteBuf(Unpooled.buffer());
		RealmPartCodec.writeAll(partBuf, List.of(damage));
		assertEquals(List.of(damage), RealmPartCodec.readAll(partBuf));
		assertEquals(0, partBuf.readableBytes());
		assertEquals(List.of(new ViewPart.CostRow("civilizations:wood", 12, 2)), damage.rows().getFirst().missing());
	}

	@Test
	void resourcesRoundTrip() {
		ViewPart.ResourcesPart resources = new ViewPart.ResourcesPart(
			Map.of("civilizations:wood", 120L, "civilizations:ore", 8L), 1280L, 66L,
			List.of(new ViewPart.FlowRow("civilizations:wood", 12L, 5L, 30L)),
			List.of(new ViewPart.OutpostRow(4, "Outpost 4", Resource.ORE, Stage.HAMLET, 3, 4, 18L, 40L, 256L)),
			List.of(new ViewPart.LinkRow(4, 1, LinkKind.ROAD, LinkState.BROKEN, 150, new Pos(300, 64, 0),
				new Pos(0, 64, 0), Telegraph.Wire.CUT)),
			List.of(new ViewPart.LandRow("r:1:2:0", Resource.RICH_WOOD, -340, 512, 615, true, Optional.empty()),
				new ViewPart.LandRow("r:1:3:0", Resource.ORE, 40, -12, 42, false,
					Optional.of(ClaimRefusal.CANNOT_PAY))));
		FriendlyByteBuf partBuf = new FriendlyByteBuf(Unpooled.buffer());
		RealmPartCodec.writeAll(partBuf, List.of(resources));
		assertEquals(List.of(resources), RealmPartCodec.readAll(partBuf));
		assertEquals(0, partBuf.readableBytes());
	}

	@Test
	void payloadsRoundTrip() {
		Banner banner = new Banner(0x2E86C1, List.of(new Banner.Layer("minecraft:cross", 0xFFFFFF)));
		ViewPart.TerritoryPart territory = new ViewPart.TerritoryPart(-32, -32, 2,
			new byte[] {0, 1, 2, 2},
			List.of(new ViewPart.HolderRow(Optional.of(1), "Arden", 0x2E86C1)),
			List.of(new ViewPart.PlaceRow("Ashford", 10, 20, "capital")));
		ViewPart.KingdomsPart kingdoms = new ViewPart.KingdomsPart(List.of(
			new ViewPart.KingdomRow(1, "Arden", 0x2E86C1, banner, -40, Standing.WARNED, 2, 80L)));
		FriendlyByteBuf partBuf = new FriendlyByteBuf(Unpooled.buffer());
		RealmPartCodec.writeAll(partBuf, List.of(territory, kingdoms));
		assertEquals(List.of(territory, kingdoms), RealmPartCodec.readAll(partBuf));
		assertEquals(0, partBuf.readableBytes());

		roundTripPayload(RealmPayloads.ResourceBar.CODEC, new RealmPayloads.ResourceBar(Optional.empty()));
		roundTripPayload(RealmPayloads.ResourceBar.CODEC, new RealmPayloads.ResourceBar(Optional.of(
			new ResourceTally(1, 2, 3, 4, 5, 6, 7, 8))));
		roundTripPayload(RealmPayloads.SelectSettlement.CODEC, new RealmPayloads.SelectSettlement(5));
		roundTripPayload(RealmPayloads.ChangeComplex.CODEC,
			new RealmPayloads.ChangeComplex(5, RealmPayloads.ComplexChange.REMOVE));
		roundTripPayload(RealmPayloads.ClaimLand.CODEC, new RealmPayloads.ClaimLand("r:1:2:0"));
		roundTripPayload(RealmPayloads.RenameKingdom.CODEC, new RealmPayloads.RenameKingdom("Ardenia"));
		roundTripPayload(RealmPayloads.SetKingdomColour.CODEC, new RealmPayloads.SetKingdomColour(0xC0392B));
		roundTripPayload(RealmPayloads.SetBanner.CODEC, new RealmPayloads.SetBanner(banner));
		roundTripPayload(RealmPayloads.PayFine.CODEC, new RealmPayloads.PayFine(3));
		roundTripPayload(RealmPayloads.StartResearch.CODEC, new RealmPayloads.StartResearch("spearmen"));
		roundTripPayload(RealmPayloads.CancelResearch.CODEC, new RealmPayloads.CancelResearch("spearmen"));
		roundTripPayload(RealmPayloads.SpeedUpResearch.CODEC, new RealmPayloads.SpeedUpResearch(3));
		roundTripPayload(RealmPayloads.MapFocus.CODEC, new RealmPayloads.MapFocus(-1200, 34));
	}

	@Test
	void settlementsRoundTrip() {
		ViewPart.SettlementsPart settlements = new ViewPart.SettlementsPart(List.of(
			new ViewPart.SettlementShape("Ashford", "Arden", 0x2E86C1, true, -900, 1200,
				List.of(new ViewPart.Rect(-910, 1190, -890, 1194)),
				List.of(new ViewPart.Outline(0, "civilizations:house", -905, 1196, -897, 1203, false)))),
			new ViewPart.Rect(-5000, -4000, 3000, 2000));
		FriendlyByteBuf partBuf = new FriendlyByteBuf(Unpooled.buffer());
		ViewPart.SightPart sight = new ViewPart.SightPart(-72, 40, 4, new byte[] {5, -128});
		RealmPartCodec.writeAll(partBuf, List.of(settlements, sight));
		assertEquals(List.of(settlements, sight), RealmPartCodec.readAll(partBuf));
		assertEquals(0, partBuf.readableBytes());
	}

	@Test
	void terrainTilesRoundTrip() {
		byte[] cells = new byte[ForecastTile.CELLS * ForecastTile.CELLS];
		cells[77] = 5;
		RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
		RealmPayloads.TerrainTiles.CODEC.encode(buf,
			new RealmPayloads.TerrainTiles(List.of(new ForecastTile(new TileKey(-4, 9), cells))));
		ForecastTile read = RealmPayloads.TerrainTiles.CODEC.decode(buf).tiles().getFirst();
		assertEquals(new TileKey(-4, 9), read.key());
		assertArrayEquals(cells, read.cells());
		assertEquals(0, buf.readableBytes());
	}

	@Test
	void oversizedAndNegativeListsAreRejectedOnDecode() {
		RegistryFriendlyByteBuf buyBuf = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
		buyBuf.writeVarInt(1);
		buyBuf.writeVarInt(Integer.MAX_VALUE);
		assertThrows(DecoderException.class, () -> RealmPayloads.BuyTrain.CODEC.decode(buyBuf));

		RegistryFriendlyByteBuf stopsBuf = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
		RealmPayloads.SetTrainStops.CODEC.encode(stopsBuf, new RealmPayloads.SetTrainStops(1,
			java.util.Collections.nCopies(9, 1)));
		assertThrows(DecoderException.class, () -> RealmPayloads.SetTrainStops.CODEC.decode(stopsBuf));

		RegistryFriendlyByteBuf bannerBuf = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
		bannerBuf.writeInt(0xFFFFFF);
		bannerBuf.writeVarInt(Banner.MAX_LAYERS + 1);
		assertThrows(DecoderException.class, () -> RealmPayloads.SetBanner.CODEC.decode(bannerBuf));

		FriendlyByteBuf negativeBuf = new FriendlyByteBuf(Unpooled.buffer());
		negativeBuf.writeVarInt(-1);
		assertThrows(DecoderException.class, () -> RealmPartCodec.readList(negativeBuf, FriendlyByteBuf::readVarInt, 10));
	}

	@Test
	void rleCompressesLargeSparseTerritoryAndTerrainGrids() {
		byte[] holders = new byte[144 * 144];
		for (int i = 500; i < 900; i++) {
			holders[i] = 1;
		}
		holders[700] = 2;
		holders[701] = 3;
		ViewPart.TerritoryPart territory = new ViewPart.TerritoryPart(-72, -72, 144, holders,
			List.of(new ViewPart.HolderRow(Optional.of(1), "Arden", 0x2E86C1)), List.of());
		FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
		RealmPartCodec.writeAll(buf, List.of(territory));
		int encodedBytes = buf.readableBytes();
		assertTrue(encodedBytes < 1000, "Expected compressed TerritoryPart < 1000 bytes, got " + encodedBytes);
		assertEquals(List.of(territory), RealmPartCodec.readAll(buf));
		assertEquals(0, buf.readableBytes());

		byte[] mixed = new byte[513];
		for (int i = 0; i < mixed.length; i++) {
			mixed[i] = (byte) (i % 7 == 0 ? 42 : i);
		}
		FriendlyByteBuf rleBuf = new FriendlyByteBuf(Unpooled.buffer());
		RealmPartCodec.writeRleBytes(rleBuf, mixed);
		assertArrayEquals(mixed, RealmPartCodec.readRleBytes(rleBuf, mixed.length));
		assertEquals(0, rleBuf.readableBytes());
	}

	private static <T> void roundTripPayload(
			net.minecraft.network.codec.StreamCodec<RegistryFriendlyByteBuf, T> codec, T value) {
		RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
		codec.encode(buf, value);
		assertEquals(value, codec.decode(buf));
		assertEquals(0, buf.readableBytes());
	}
}
