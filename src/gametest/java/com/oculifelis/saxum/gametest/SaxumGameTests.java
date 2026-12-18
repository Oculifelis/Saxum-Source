package com.oculifelis.saxum.gametest;

import com.mojang.authlib.GameProfile;
import com.oculifelis.saxum.Saxum;
import com.oculifelis.saxum.block.AccretingRockBlock;
import com.oculifelis.saxum.block.FossilBlock;
import com.oculifelis.saxum.block.FossilDisplayBlock;
import com.oculifelis.saxum.block.GeyserVentBlock;
import com.oculifelis.saxum.block.NataliteBlock;
import com.oculifelis.saxum.block.BuddingCrystalBlock;
import com.oculifelis.saxum.block.SaxumTags;
import com.oculifelis.saxum.block.SteamVentBlock;
import com.oculifelis.saxum.data.SaxumData;
import com.oculifelis.saxum.event.SaxumEvents;
import com.oculifelis.saxum.item.ProspectingHammerItem;
import com.oculifelis.saxum.registry.SaxumItems;
import com.oculifelis.saxum.world.BandFeature;
import com.oculifelis.saxum.world.BandSampler;
import com.oculifelis.saxum.world.FindsFeature;
import com.oculifelis.saxum.world.ProvinceMap;
import com.oculifelis.saxum.world.SaxumWorld;
import com.fundamentum.biome.BiomeSlices;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = Saxum.MODID)
public final class SaxumGameTests {
    private static final Map<String, Test> TESTS = new LinkedHashMap<>();

    private record Test(Consumer<GameTestHelper> body, int maxTicks) {}

    static {
        TESTS.put("tables_loaded", new Test(SaxumGameTests::tablesLoaded, 40));
        TESTS.put("furnace_heat", new Test(SaxumGameTests::furnaceHeat, 260));
        TESTS.put("lustrine_light", new Test(SaxumGameTests::lustrineLight, 40));
        TESTS.put("porous_roots", new Test(SaxumGameTests::porousRoots, 40));
        TESTS.put("hammer_readout", new Test(SaxumGameTests::hammerReadout, 40));
        TESTS.put("fossil_brushable", new Test(SaxumGameTests::fossilBrushable, 40));
        TESTS.put("chisel_unlock", new Test(SaxumGameTests::chiselUnlock, 40));
        TESTS.put("fossil_set", new Test(SaxumGameTests::fossilSet, 40));
        TESTS.put("band_fill", new Test(SaxumGameTests::bandFill, 40));
        TESTS.put("vent_launch", new Test(SaxumGameTests::ventLaunch, 40));
        TESTS.put("froth_stone_rise", new Test(SaxumGameTests::froth_stoneRise, 60));
        TESTS.put("natalite_pull", new Test(SaxumGameTests::natalitePull, 40));
        TESTS.put("terracite_grow", new Test(SaxumGameTests::terraciteGrow, 40));
        TESTS.put("slime_shy", new Test(SaxumGameTests::slimeShy, 40));
        TESTS.put("rock_fuel", new Test(SaxumGameTests::rockFuel, 40));
        TESTS.put("vent_furnace", new Test(SaxumGameTests::ventFurnace, 260));
        TESTS.put("world_features", new Test(SaxumGameTests::worldFeatures, 40));
        TESTS.put("rock_traits", new Test(SaxumGameTests::rockTraits, 40));
        TESTS.put("special_forms", new Test(SaxumGameTests::specialForms, 40));
        TESTS.put("special_cobble_drop", new Test(SaxumGameTests::specialCobbleDrop, 40));
        TESTS.put("pillar_variants", new Test(SaxumGameTests::pillarVariants, 40));
        TESTS.put("province_biomes", new Test(SaxumGameTests::provinceBiomes, 40));
        TESTS.put("cave_biomes", new Test(SaxumGameTests::caveBiomes, 40));
        TESTS.put("province_geodes", new Test(SaxumGameTests::provinceGeodes, 40));
        TESTS.put("finds_place", new Test(SaxumGameTests::findsPlace, 40));
        TESTS.put("natalite_compass", new Test(SaxumGameTests::nataliteCompass, 40));
        TESTS.put("budding_growth", new Test(SaxumGameTests::buddingGrowth, 40));
        TESTS.put("nether_quartz_geode", new Test(SaxumGameTests::netherQuartzGeode, 40));
        TESTS.put("sablite_nether", new Test(SaxumGameTests::sabliteNether, 40));
        TESTS.put("crystal_blocks", new Test(SaxumGameTests::crystalBlocks, 40));
        TESTS.put("lepidite_lithium", new Test(SaxumGameTests::lepiditeLithium, 40));
        TESTS.put("lepidite_pockets", new Test(SaxumGameTests::lepiditePockets, 40));
        TESTS.put("column_parts", new Test(SaxumGameTests::columnParts, 40));
        TESTS.put("hex_column_stack", new Test(SaxumGameTests::hexColumnStack, 40));
        TESTS.put("large_brick_grid", new Test(SaxumGameTests::largeBrickGrid, 40));
        TESTS.put("inlay_border", new Test(SaxumGameTests::inlayBorder, 40));
        TESTS.put("decor_forms", new Test(SaxumGameTests::decorForms, 40));
        TESTS.put("mosaic_grid", new Test(SaxumGameTests::mosaicGrid, 40));
        TESTS.put("pebble_carpet_joins", new Test(SaxumGameTests::pebbleCarpetJoins, 40));
        TESTS.put("lichen_joins", new Test(SaxumGameTests::lichenJoins, 40));
        TESTS.put("aurora_shinite", new Test(SaxumGameTests::auroraShinite, 40));
        TESTS.put("rock_dripstone", new Test(SaxumGameTests::rockDripstone, 60));
        TESTS.put("signature_seams", new Test(SaxumGameTests::signatureSeams, 40));
        TESTS.put("signature_coats", new Test(SaxumGameTests::signatureCoats, 40));
        TESTS.put("signature_blocks", new Test(SaxumGameTests::signatureBlocks, 40));
        TESTS.put("landforms_load", new Test(SaxumGameTests::landformsLoad, 20));
        TESTS.put("motif_stonecutting", new Test(SaxumGameTests::motifStonecutting, 20));
        TESTS.put("config_groups", new Test(SaxumGameTests::configGroups, 20));
        TESTS.put("geyser_lift", new Test(SaxumGameTests::geyserLift, 40));
        TESTS.put("chandelier_drops", new Test(SaxumGameTests::chandelierDrops, 40));
        TESTS.put("hoodoo_heights", new Test(SaxumGameTests::hoodooHeights, 20));
        TESTS.put("sea_stack_heights", new Test(SaxumGameTests::seaStackHeights, 20));
        TESTS.put("spire_deep_floor", new Test(SaxumGameTests::spireDeepFloor, 20));
        if (metallurgy()) TESTS.put("metallurgy_flux", new Test(SaxumGameTests::metallurgyFlux, 1600));
    }

    private SaxumGameTests() {}

    @SubscribeEvent
    public static void registerFunctions(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, helper -> TESTS.forEach((name, test) -> helper.register(Saxum.id(name), test.body())));
    }

    @SubscribeEvent
    public static void registerTests(RegisterGameTestsEvent event) {
        TESTS.forEach((name, test) -> {
            Holder<TestEnvironmentDefinition<?>> env = event.registerEnvironment(Saxum.id("env_" + name),
                    new TestEnvironmentDefinition.AllOf(List.of()));
            event.registerTest(Saxum.id(name), new FunctionGameTestInstance(
                    ResourceKey.create(Registries.TEST_FUNCTION, Saxum.id(name)),
                    new TestData<>(env, Saxum.id("platform"), test.maxTicks(), 0, true)));
        });
    }

    /** A fake player of its own per test, so unlocks from one test never leak into another. */
    private static ServerPlayer player(GameTestHelper h) {
        String name = "sxt_" + Long.toHexString(h.absolutePos(BlockPos.ZERO).asLong() & 0xFFFFFFL);
        return FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()), name));
    }

    private static boolean metallurgy() {
        return net.neoforged.fml.ModList.get().isLoaded("metallurgy");
    }

    private static int metallurgyProgress(net.minecraft.world.Container machine) {
        try {
            return machine.getClass().getField("progress").getInt(machine);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Metallurgy machine has no progress field", e);
        }
    }

    /**
     * Runs only with Metallurgy installed. Three alloyers make bronze (three copper and one tin give four bronze).
     * One stands on Cretite, a fluxing rock, and must give one extra ingot on every fourth batch. One stands on plain
     * ground and gives exactly four per batch. The third stands on Cretite and has its copper taken out shortly before
     * each batch would end, by both ways a player can take it; its output must never grow.
     */
    private static void metallurgyFlux(GameTestHelper h) {
        Block alloyer = BuiltInRegistries.BLOCK.getOptional(Identifier.fromNamespaceAndPath("metallurgy", "alloyer"))
                .orElseThrow(() -> h.assertionException("metallurgy:alloyer missing"));
        Item tin = BuiltInRegistries.ITEM.getOptional(Identifier.fromNamespaceAndPath("metallurgy", "tin_ingot"))
                .orElseThrow(() -> h.assertionException("metallurgy:tin_ingot missing"));
        Item bronze = BuiltInRegistries.ITEM.getOptional(Identifier.fromNamespaceAndPath("metallurgy", "bronze_ingot"))
                .orElseThrow(() -> h.assertionException("metallurgy:bronze_ingot missing"));
        BlockPos flux = new BlockPos(2, 2, 2), plain = new BlockPos(6, 2, 2), taken = new BlockPos(2, 2, 6);
        BlockPos[] at = {flux, plain, taken};
        for (BlockPos p : at) {
            h.setBlock(p.below(), p == plain ? Blocks.STONE.defaultBlockState() : block("cretite").defaultBlockState());
            h.setBlock(p, alloyer);
        }
        net.minecraft.world.Container[] m = new net.minecraft.world.Container[3];
        for (int i = 0; i < 3; i++) {
            if (!(h.getBlockEntity(at[i], net.minecraft.world.level.block.entity.BlockEntity.class) instanceof net.minecraft.world.Container c))
                throw h.assertionException("alloyer has no container");
            m[i] = c;
            c.setItem(0, new ItemStack(Items.COPPER_INGOT, 48));
            c.setItem(1, new ItemStack(tin, 16));
            c.setItem(2, new ItemStack(Items.COAL, 8));
        }
        m[2].setItem(3, new ItemStack(bronze, 10));
        int[] batches = new int[2];
        int[] lastIn = {48, 48};
        int[] cuts = {0};
        h.onEachTick(() -> {
            for (int i = 0; i < 2; i++) {
                int in = m[i].getItem(0).getCount();
                if (in < lastIn[i]) batches[i]++;
                lastIn[i] = in;
            }
            net.minecraft.world.Container t = m[2];
            if (t.getItem(0).isEmpty()) {
                t.setItem(0, new ItemStack(Items.COPPER_INGOT, 48));
            } else if (metallurgyProgress(t) >= 128) {
                // A player's click goes through removeItem, which leaves progress alone; setItem resets it.
                if (cuts[0] % 2 == 0) t.removeItem(0, 64);
                else t.setItem(0, ItemStack.EMPTY);
                cuts[0]++;
            }
        });
        h.succeedWhen(() -> {
            if (batches[0] < 5 || batches[1] < 5 || cuts[0] < 6) throw h.assertionException("still running");
            int plainOut = m[1].getItem(3).getCount(), fluxOut = m[0].getItem(3).getCount(), takenOut = m[2].getItem(3).getCount();
            if (plainOut != batches[1] * 4) throw h.assertionException("plain alloyer gave " + plainOut + " for " + batches[1] + " batches");
            if (fluxOut != batches[0] * 4 + batches[0] / 4)
                throw h.assertionException("fluxed alloyer gave " + fluxOut + " for " + batches[0] + " batches");
            if (takenOut != 10) throw h.assertionException("emptied alloyer output grew to " + takenOut + " after " + cuts[0] + " cuts");
            com.mojang.logging.LogUtils.getLogger().info("Metallurgy flux check: plain {} batches -> {}, fluxed {} batches -> {}, emptied {} times -> {}",
                    batches[1], plainOut, batches[0], fluxOut, cuts[0], takenOut);
        });
    }

    /**
     * A pad of built ground well away from the test grid, on finished chunks the level hands out, so the hoodoo, sea
     * stack and spire features read the real heightmaps there. Clears the box, lays stone under {@code groundY} and
     * returns the centre column at ground level.
     */
    private static BlockPos pad(GameTestHelper h, int index, int groundY, int half, int airAbove) {
        ServerLevel level = h.getLevel();
        BlockPos o = h.absolutePos(BlockPos.ZERO);
        int cx = o.getX() + 3000 + index * 48, cz = o.getZ() + 3000;
        for (int x = (cx - half - 16) >> 4; x <= (cx + half + 16) >> 4; x++)
            for (int z = (cz - half - 16) >> 4; z <= (cz + half + 16) >> 4; z++) level.getChunk(x, z);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = cx - half; x <= cx + half; x++) for (int z = cz - half; z <= cz + half; z++) {
            for (int y = groundY - 4; y < groundY; y++) level.setBlock(m.set(x, y, z), Blocks.STONE.defaultBlockState(), 2);
            for (int y = groundY; y < groundY + airAbove; y++) level.setBlock(m.set(x, y, z), Blocks.AIR.defaultBlockState(), 2);
        }
        return new BlockPos(cx, groundY, cz);
    }

    private static boolean placeSig(GameTestHelper h, String feature, BlockPos at, long seed) {
        var cf = h.getLevel().registryAccess().lookupOrThrow(Registries.CONFIGURED_FEATURE)
                .getOrThrow(ResourceKey.create(Registries.CONFIGURED_FEATURE, Saxum.id("sig/" + feature))).value();
        return cf.place(h.getLevel(), h.getLevel().getChunkSource().getGenerator(), RandomSource.create(seed), at);
    }

    /**
     * Hoodoo houses on flat ground, placed on finished chunks: the house stands on the ground (rooms open at ground
     * level over solid rock), and the ladder runs unbroken from the ground floor to the top floor, every rung held.
     */
    private static void hoodooHeights(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        int groundY = 200;
        for (int i = 0; i < 6; i++) {
            BlockPos c = pad(h, i, groundY, 12, 30);
            h.assertValueEqual(SaxumWorld.height(level, net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR_WG, c.getX(), c.getZ()),
                    groundY, "pad ground height");
            h.assertTrue(placeSig(h, "hoodoo_houses", c.above(10), i + 1), "hoodoo " + i + " placed on flat ground");
            h.assertTrue(level.getBlockState(c).isAir() && level.getBlockState(c.above()).isAir() && level.getBlockState(c.above(2)).isAir(),
                    "hoodoo " + i + " ground room is open at ground level");
            h.assertTrue(level.getBlockState(c.below()).isSolidRender(), "hoodoo " + i + " stands on solid ground");
            int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE, rungs = 0;
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
            for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) for (int y = -2; y < 25; y++) {
                m.set(c.getX() + x, groundY + y, c.getZ() + z);
                BlockState s = level.getBlockState(m);
                if (!s.is(Blocks.LADDER)) continue;
                h.assertTrue(s.canSurvive(level, m), "hoodoo " + i + " rung at " + m.toShortString() + " is held by the wall");
                low = Math.min(low, m.getY());
                high = Math.max(high, m.getY());
                rungs++;
            }
            h.assertValueEqual(low, groundY, "hoodoo " + i + " ladder starts on the ground floor");
            h.assertTrue(high >= groundY + com.oculifelis.saxum.world.HoodooShape.STOREY, "hoodoo " + i + " ladder reaches an upper floor");
            h.assertValueEqual(rungs, high - low + 1, "hoodoo " + i + " ladder is one unbroken column");
            com.mojang.logging.LogUtils.getLogger().info("Hoodoo house {}: ladder y {}..{} on ground {}", i, low, high, groundY);
        }
        h.succeed();
    }

    /** Sea stacks in shallow water beside land, placed on finished chunks: the foot sits on the sea floor and the top stands clear of the water. */
    private static void seaStackHeights(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        int sea = 200, seaFloor = 195;
        Block rock = block("cretite"), rubble = block("cretite_cobble");
        for (int i = 0; i < 6; i++) {
            BlockPos c = pad(h, 10 + i, seaFloor, 16, 40);
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
            for (int x = -16; x <= 16; x++) for (int z = -16; z <= 16; z++)
                for (int y = seaFloor; y < sea; y++)
                    level.setBlock(m.set(c.getX() + x, y, c.getZ() + z), x >= 9 ? Blocks.STONE.defaultBlockState() : Blocks.WATER.defaultBlockState(), 2);
            h.assertTrue(placeSig(h, "sea_stacks", new BlockPos(c.getX(), sea + 10, c.getZ()), i + 1), "sea stack " + i + " placed in shallows");
            BlockState foot = level.getBlockState(new BlockPos(c.getX(), seaFloor, c.getZ()));
            h.assertTrue(foot.is(rock) || foot.is(rubble), "sea stack " + i + " foot on the sea floor, found " + foot);
            h.assertTrue(level.getBlockState(new BlockPos(c.getX(), seaFloor - 1, c.getZ())).isSolidRender(), "sea stack " + i + " sea floor still solid");
            int top = Integer.MIN_VALUE, bottom = Integer.MAX_VALUE;
            for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) for (int y = seaFloor - 4; y < sea + 30; y++) {
                BlockState s = level.getBlockState(m.set(c.getX() + x, y, c.getZ() + z));
                if (s.is(rock) || s.is(rubble)) {
                    top = Math.max(top, y);
                    bottom = Math.min(bottom, y);
                }
            }
            h.assertTrue(top >= sea + 3, "sea stack " + i + " stands clear of the water, top " + top);
            h.assertTrue(bottom >= seaFloor - 2, "sea stack " + i + " not sunk into the bed, bottom " + bottom);
            com.mojang.logging.LogUtils.getLogger().info("Sea stack {}: rock y {}..{}, sea floor {}, sea {}", i, bottom, top, seaFloor, sea);
        }
        h.succeed();
    }

    /** Sablite spires on a cave floor below y 0: they find that floor and stand on it, rooted at most two blocks into it. */
    private static void spireDeepFloor(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        int floorY = level.getMinY() + 16;
        h.assertTrue(floorY < 0, "test floor lies below y 0");
        Block sablite = block("sablite");
        for (int i = 0; i < 8; i++) {
            BlockPos c = pad(h, 20 + i, floorY, 14, 48);
            h.assertTrue(placeSig(h, "sablite_spires", c.above(12), i + 1), "spire " + i + " placed on the floor at y " + floorY);
            int low = Integer.MAX_VALUE, nearCentre = 0;
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
            for (int x = -14; x <= 14; x++) for (int z = -14; z <= 14; z++) for (int y = -4; y < 46; y++) {
                BlockState s = level.getBlockState(m.set(c.getX() + x, floorY + y, c.getZ() + z));
                if (y == 0 && Math.abs(x) <= 1 && Math.abs(z) <= 1 && !s.isAir() && !s.is(Blocks.STONE)) nearCentre++;
                if (s.is(sablite)) low = Math.min(low, m.getY());
            }
            h.assertTrue(low >= floorY - 2 && low <= floorY, "spire " + i + " foot sits on the floor at y " + floorY + ", lowest block " + low);
            h.assertTrue(nearCentre > 0, "spire " + i + " foot is at the placed column");
            h.assertTrue(level.getBlockState(c.below()).isSolidRender(), "spire " + i + " floor under it is still solid");
            com.mojang.logging.LogUtils.getLogger().info("Sablite spire {}: foot y {} on floor {}", i, low, floorY);
        }
        h.succeed();
    }

    private static Block block(String path) {
        return BuiltInRegistries.BLOCK.getOptional(Saxum.id(path)).orElseThrow(() -> new IllegalStateException("missing block " + path));
    }

    private static void tablesLoaded(GameTestHelper h) {
        h.assertValueEqual(SaxumData.rocks().size(), 19, "rocks");
        h.assertValueEqual(SaxumData.provinces().size(), 8, "provinces");
        h.assertValueEqual(SaxumData.traits().size(), 12, "traits");
        h.assertValueEqual(SaxumData.fossilSets().size(), 5, "fossil sets");
        SaxumData.Derived d = SaxumData.derived();
        h.assertTrue(!d.bandRocks().isEmpty(), "band rocks resolved");
        h.assertValueEqual(d.bands().size(), 8, "band lists");
        h.assertTrue(SaxumData.rockOf(block("guttalite")).isPresent(), "guttalite is a rock");
        h.assertTrue(SaxumData.rockOf(block("polished_hearthrock")).isPresent(), "polished hearthrock is a rock");
        h.assertTrue(SaxumData.rockOf(block("verdine_brick_wall")).isPresent(), "verdine brick wall is a rock");
        h.assertTrue(SaxumData.rockOf(block("siphonite")).isPresent(), "siphonite is a rock");
        boolean metallurgy = net.neoforged.fml.ModList.get().isLoaded("metallurgy");
        long metallurgyTables = SaxumData.provinceOres().keySet().stream().filter(k -> k.getPath().startsWith("metallurgy_")).count();
        h.assertTrue(metallurgy || metallurgyTables == 0, "metallurgy veins load only with metallurgy");
        long lodeTables = SaxumData.provinceOres().keySet().stream().filter(k -> k.getPath().startsWith("lodes_")).count();
        h.assertValueEqual(lodeTables, com.oculifelis.saxum.SaxumConfig.on(com.oculifelis.saxum.SaxumConfig.Group.LODES) ? 8L : 0L, "lode tables");
        h.succeed();
    }

    private static void furnaceHeat(GameTestHelper h) {
        BlockPos warm = new BlockPos(2, 2, 2);
        BlockPos plain = new BlockPos(6, 2, 6);
        h.setBlock(warm.below(), block("hearthrock"));
        for (BlockPos p : List.of(warm, plain)) {
            h.setBlock(p, Blocks.FURNACE);
            FurnaceBlockEntity f = h.getBlockEntity(p, FurnaceBlockEntity.class);
            f.setItem(0, new ItemStack(Items.RAW_IRON));
            f.setItem(1, new ItemStack(Items.COAL));
        }
        // A plain furnace takes 200 ticks. Heat-holding rock at 0.15 per tick finishes near tick 175.
        h.runAtTickTime(192, () -> {
            h.assertTrue(!h.getBlockEntity(warm, FurnaceBlockEntity.class).getItem(2).isEmpty(), "warm furnace finished early");
            h.assertTrue(h.getBlockEntity(plain, FurnaceBlockEntity.class).getItem(2).isEmpty(), "plain furnace still cooking");
            h.succeed();
        });
    }

    private static void lustrineLight(GameTestHelper h) {
        h.assertValueEqual(block("polished_lustrine").defaultBlockState().getLightEmission(), 1, "polished lustrine light");
        h.assertValueEqual(block("lustrine").defaultBlockState().getLightEmission(), 0, "raw lustrine light");
        h.succeed();
    }

    private static void porousRoots(GameTestHelper h) {
        TagKey<Block> roots = TagKey.create(Registries.BLOCK, Saxum.id("dripstone_roots"));
        BlockState seep = block("guttalite").defaultBlockState();
        h.assertTrue(seep.is(roots), "guttalite feeds dripstone");
        h.assertTrue(SaxumData.trait(seep.getBlock(), SaxumData.POROUS) > 1.0, "guttalite is porous");
        h.assertTrue(SaxumData.trait(block("schizolith"), SaxumData.POROUS) == 0.0, "schizolith is not porous");
        h.succeed();
    }

    private static void hammerReadout(GameTestHelper h) {
        ServerPlayer sp = player(h);
        BlockPos rel = new BlockPos(4, 2, 4);
        h.setBlock(rel, block("schizolith"));
        BlockPos abs = h.absolutePos(rel);
        for (var item : SaxumItems.HAMMER_ITEMS.values()) {
            ProspectingHammerItem hammer = item.get();
            String text = hammer.readout(h.getLevel(), abs, h.getLevel().getBlockState(abs), Direction.NORTH, sp).getString();
            h.assertTrue(!text.isBlank(), "readout text");
        }
        h.succeed();
    }

    private static void fossilBrushable(GameTestHelper h) {
        BlockPos rel = new BlockPos(4, 2, 4);
        Block fossil = block("guttalite_fossil");
        h.setBlock(rel, fossil);
        h.assertTrue(h.getBlockEntity(rel, BrushableBlockEntity.class) != null, "fossil has a brush entity");
        h.assertValueEqual(((FossilBlock) fossil).lootTable().identifier().toString(), "saxum:archaeology/guttalite_fossil", "loot table");
        h.succeed();
    }

    private static void chiselUnlock(GameTestHelper h) {
        ServerPlayer sp = player(h);
        sp.setGameMode(GameType.SURVIVAL);
        BlockPos rel = new BlockPos(4, 2, 4);
        h.setBlock(rel, block("polished_lustrine"));
        BlockPos abs = h.absolutePos(rel);
        ServerLevel level = h.getLevel();
        ProspectingHammerItem.tryChisel(level, abs, level.getBlockState(abs), sp);
        h.assertBlockPresent(block("polished_lustrine"), rel);
        h.assertTrue(SaxumEvents.addSamples(sp, "lustrine", SaxumEvents.PAGE_SIZE), "a full page fills");
        ProspectingHammerItem.tryChisel(level, abs, level.getBlockState(abs), sp);
        h.assertBlockPresent(block("chiseled_lustrine"), rel);
        h.succeed();
    }

    private static void fossilSet(GameTestHelper h) {
        ServerPlayer sp = player(h);
        List<String> pieces = List.of("coral_fossil", "nautilus_fossil", "sand_dollar_fossil");
        for (int i = 0; i < pieces.size(); i++) h.setBlock(new BlockPos(2 + i * 2, 2, 4), block(pieces.get(i)));
        Set<Identifier> done = FossilDisplayBlock.checkSets(h.getLevel(), h.absolutePos(new BlockPos(6, 2, 4)), sp);
        h.assertTrue(done.contains(Saxum.id("deep_reef")), "deep reef set completes");
        h.assertTrue(FossilDisplayBlock.checkSets(h.getLevel(), h.absolutePos(new BlockPos(6, 2, 4)), sp).isEmpty(), "a set rewards once");
        h.succeed();
    }

    private static void bandFill(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos rel = new BlockPos(4, 2, 4);
        h.setBlock(rel, Blocks.STONE);
        h.setBlock(rel.above(), Blocks.STONE);
        BlockPos abs = h.absolutePos(rel);
        SaxumData.Derived d = SaxumData.derived();
        ProvinceMap map = SaxumData.map(level.getSeed());
        h.assertTrue(map != null, "province map");
        int lustrine = d.bandRocks().indexOf(block("lustrine").defaultBlockState());
        h.assertTrue(lustrine >= 0, "lustrine is a band rock");
        List<List<BandSampler.Band>> bands = new ArrayList<>();
        for (int i = 0; i < d.bands().size(); i++) {
            bands.add(List.of(new BandSampler.Band(lustrine, abs.getY(), abs.getY() + 1, 0, 0, 0)));
        }
        var chunk = level.getChunk(abs);
        BandFeature.fill(chunk, level.getSeed(), map, bands, d.bandRocks(), chunk.getPos().getMinBlockX(), chunk.getPos().getMinBlockZ());
        h.assertBlockPresent(block("lustrine"), rel);
        h.assertBlockPresent(block("lustrine"), rel.above());
        h.succeed();
    }

    private static void ventLaunch(GameTestHelper h) {
        BlockPos rel = new BlockPos(4, 2, 4);
        h.setBlock(rel, block("steam_vent"));
        BlockPos abs = h.absolutePos(rel);
        long start = h.getLevel().getGameTime();
        int puffs = 0;
        for (int t = 0; t < SteamVentBlock.CYCLE; t++) {
            if (Math.floorMod(start + t + (abs.asLong() & 63L), SteamVentBlock.CYCLE) < SteamVentBlock.PUFF) puffs++;
        }
        h.assertValueEqual(puffs, SteamVentBlock.PUFF, "puff length per cycle");
        Pig pig = h.spawn(EntityType.PIG, rel.above());
        SteamVentBlock.launch(pig);
        h.assertTrue(pig.getDeltaMovement().y >= SteamVentBlock.LIFT, "vent throws the pig up");
        h.succeed();
    }

    private static void geyserLift(GameTestHelper h) {
        BlockPos rel = new BlockPos(4, 2, 4);
        h.setBlock(rel, block("geyser_vent"));
        BlockPos abs = h.absolutePos(rel);
        long start = h.getLevel().getGameTime();
        int burst = 0;
        for (int t = 0; t < GeyserVentBlock.CYCLE; t++) {
            if (GeyserVentBlock.phase(start + t, abs) < GeyserVentBlock.ERUPTION) burst++;
        }
        h.assertValueEqual(burst, GeyserVentBlock.ERUPTION, "eruption length per cycle");
        h.assertTrue(GeyserVentBlock.open(h.getLevel(), abs), "open vent");
        Pig pig = h.spawn(EntityType.PIG, rel.above());
        pig.fallDistance = 6.0;
        GeyserVentBlock.launch(pig, 0);
        h.assertTrue(pig.getDeltaMovement().y >= 1.5, "geyser throws the pig high");
        h.assertTrue(pig.fallDistance == 0.0, "fall distance reset");
        h.assertTrue(GeyserVentBlock.throwable(pig), "the geyser throws living things");
        h.assertTrue(!GeyserVentBlock.throwable(h.spawn(EntityType.ARMOR_STAND, rel.above(2))), "armor stands stay put");
        for (int dy = 2; dy <= 12; dy++) h.setBlock(rel.above(dy), Blocks.AIR);   // clear whatever sits above the test platform
        h.assertValueEqual(GeyserVentBlock.column(h.getLevel(), abs), GeyserVentBlock.COLUMN, "open column height");
        h.setBlock(rel.above(4), Blocks.STONE);
        h.assertValueEqual(GeyserVentBlock.column(h.getLevel(), abs), 3.0, "a ceiling ends the column");
        h.setBlock(rel.above(), Blocks.STONE);
        h.assertTrue(!GeyserVentBlock.open(h.getLevel(), abs), "a block on top caps the vent");
        h.succeed();
    }

    private static void chandelierDrops(GameTestHelper h) {
        BlockPos rel = new BlockPos(4, 4, 4);
        h.setBlock(rel.above(), Blocks.STONE);
        h.setBlock(rel, block("olivine_chandelier"));
        h.assertBlockPresent(block("olivine_chandelier"), rel);
        h.setBlock(rel.above(), Blocks.AIR);
        h.succeedWhen(() -> h.assertBlockPresent(Blocks.AIR, rel));
    }

    private static void froth_stoneRise(GameTestHelper h) {
        BlockPos rel = new BlockPos(4, 2, 4);
        for (int dy = 0; dy <= 3; dy++) {
            for (Direction d : Direction.Plane.HORIZONTAL) h.setBlock(rel.above(dy).relative(d), Blocks.GLASS);
        }
        h.setBlock(rel.above(3), Blocks.GLASS);
        h.setBlock(rel.above(), Blocks.WATER);
        h.setBlock(rel.above(2), Blocks.WATER);
        h.setBlock(rel, block("froth_stone"));
        h.succeedWhen(() -> {
            h.assertBlockPresent(block("froth_stone"), rel.above(2));
            h.assertBlockPresent(Blocks.WATER, rel);
        });
    }

    private static void natalitePull(GameTestHelper h) {
        BlockPos rel = new BlockPos(4, 2, 4);
        h.setBlock(rel, block("natalite"));
        h.spawnItem(Items.IRON_INGOT, new BlockPos(7, 3, 4));
        h.spawnItem(Items.GOLD_INGOT, new BlockPos(4, 3, 7));
        h.assertValueEqual(NataliteBlock.pull(h.getLevel(), h.absolutePos(rel)), 1, "only the iron is pulled");
        h.succeed();
    }

    private static void terraciteGrow(GameTestHelper h) {
        BlockPos rel = new BlockPos(4, 3, 4);
        ServerLevel level = h.getLevel();
        h.setBlock(rel.below(), Blocks.STONE);
        h.setBlock(rel, block("terracite"));
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos w = rel.relative(d);
            h.setBlock(w.below(), block("steam_vent"));
            h.setBlock(w, Blocks.WATER);
        }
        BlockPos water = rel.east();
        h.assertTrue(AccretingRockBlock.heated(level, h.absolutePos(water)), "a steam vent counts as heat");
        BlockState rock = block("terracite").defaultBlockState();
        RandomSource random = RandomSource.create(7);
        boolean grew = false;
        for (int i = 0; i < 200 && !grew; i++) grew = AccretingRockBlock.grow(rock, level, h.absolutePos(rel), random);
        h.assertTrue(grew, "terracite grew into heated water");
        h.succeed();
    }

    private static void slimeShy(GameTestHelper h) {
        h.assertTrue(block("verdine").defaultBlockState().is(SaxumTags.REPELS_SLIMES), "verdine repels slimes");
        h.assertTrue(block("polished_verdine").defaultBlockState().is(SaxumTags.REPELS_SLIMES), "polished verdine repels slimes");
        h.assertTrue(!block("guttalite").defaultBlockState().is(SaxumTags.REPELS_SLIMES), "guttalite allows slimes");
        h.assertTrue(EntityType.SLIME.builtInRegistryHolder().is(SaxumTags.SLICK_ROCK_SHY), "slimes are shy");
        h.succeed();
    }

    private static void rockFuel(GameTestHelper h) {
        var fuels = h.getLevel().fuelValues();
        h.assertValueEqual(new ItemStack(block("bitumite")).getBurnTime(RecipeType.SMELTING, fuels), 2400, "bitumite burn time");
        h.assertValueEqual(new ItemStack(block("mirebed")).getBurnTime(RecipeType.SMELTING, fuels), 400, "mirebed burn time");
        h.assertValueEqual(new ItemStack(block("guttalite")).getBurnTime(RecipeType.SMELTING, fuels), 0, "guttalite does not burn");
        h.succeed();
    }

    private static void ventFurnace(GameTestHelper h) {
        BlockPos warm = new BlockPos(2, 2, 2);
        BlockPos plain = new BlockPos(6, 2, 6);
        h.setBlock(warm.below(), block("steam_vent"));
        for (BlockPos p : List.of(warm, plain)) {
            h.setBlock(p, Blocks.FURNACE);
            FurnaceBlockEntity f = h.getBlockEntity(p, FurnaceBlockEntity.class);
            f.setItem(0, new ItemStack(Items.RAW_IRON));
            f.setItem(1, new ItemStack(Items.COAL));
        }
        // A heat source adds 0.25 per tick, so the warm furnace finishes near tick 160.
        h.runAtTickTime(185, () -> {
            h.assertTrue(!h.getBlockEntity(warm, FurnaceBlockEntity.class).getItem(2).isEmpty(), "vent furnace finished early");
            h.assertTrue(h.getBlockEntity(plain, FurnaceBlockEntity.class).getItem(2).isEmpty(), "plain furnace still cooking");
            h.succeed();
        });
    }

    private static void worldFeatures(GameTestHelper h) {
        var placed = h.getLevel().registryAccess().lookupOrThrow(Registries.PLACED_FEATURE);
        for (String id : List.of("extra/chalk_stack", "extra/gneiss_tor", "extra/diamond_pipe", "extra/ash_vents",
                "extra/deep_vents", "extra/hot_spring", "extra/quartz_geode", "extra/calcite_geode", "extra/quartz_vault",
                "extra/fossil_cave", "extra/pitch_pockets", "extra/froth_stone_pockets", "extra/natalite_pockets", "extra/lepidite_pockets", "extra/lepidite_granite_pockets", "extra/sablite_masses", "extra/emerald")) {
            h.assertTrue(placed.get(ResourceKey.create(Registries.PLACED_FEATURE, Saxum.id(id))).isPresent(), "placed feature " + id);
        }
        h.assertValueEqual(placed.get(ResourceKey.create(Registries.PLACED_FEATURE, Saxum.id("compat/metallurgy/manganese"))).isPresent(),
                metallurgy(), "metallurgy features load with metallurgy and only then");
        boolean sulfur = BuiltInRegistries.BLOCK.containsKey(Identifier.withDefaultNamespace("sulfur"));
        h.assertValueEqual(placed.get(ResourceKey.create(Registries.PLACED_FEATURE, Saxum.id("compat/sulfur_ore"))).isPresent(), sulfur,
                "sulfur ore follows the game's sulfur");
        h.succeed();
    }

    private static void rockTraits(GameTestHelper h) {
        h.assertTrue(SaxumData.hasTrait(block("cretite"), SaxumData.CRUMBLING), "cretite crumbles");
        h.assertTrue(SaxumData.hasTrait(block("cretite"), SaxumData.FLUXING), "cretite is a flux");
        h.assertTrue(SaxumData.hasTrait(block("terracite"), SaxumData.ACCRETING), "terracite accretes");
        h.assertTrue(block("siphonite").defaultBlockState().is(TagKey.create(Registries.BLOCK,
                Identifier.withDefaultNamespace("stone_ore_replaceables"))), "siphonite hosts ores");
        h.succeed();
    }

    private static final List<String> SPECIALS = List.of("froth_stone", "natalite", "bitumite", "siphonite", "lepidite", "sablite");

    private static void specialForms(GameTestHelper h) {
        for (String r : SPECIALS) {
            for (String f : List.of(r, r + "_cobble", "mossy_" + r + "_cobble", "polished_" + r, r + "_bricks",
                    "cracked_" + r + "_bricks", "mossy_" + r + "_bricks", r + "_tiles", "chiseled_" + r, r + "_pillar")) {
                h.assertTrue(SaxumData.rockOf(block(f)).isPresent(), f + " is a rock form");
            }
            for (String base : List.of(r, r + "_cobble", "mossy_" + r + "_cobble", "polished_" + r, r + "_brick")) {
                h.assertTrue(block(base + "_stairs") instanceof StairBlock, base + " stairs");
                h.assertTrue(block(base + "_slab") instanceof SlabBlock, base + " slab");
                h.assertTrue(block(base + "_wall") instanceof WallBlock, base + " wall");
            }
            h.assertTrue(block(r + "_pillar") instanceof RotatedPillarBlock, r + " pillar turns");
        }
        // only the raw block keeps the special behaviour
        h.assertTrue(block("natalite").getClass() != block("natalite_bricks").getClass(), "natalite bricks are plain");
        h.succeed();
    }

    private static void specialCobbleDrop(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos pos = h.absolutePos(new BlockPos(2, 2, 2));
        for (String r : SPECIALS) {
            List<ItemStack> drops = Block.getDrops(block(r).defaultBlockState(), level, pos, null, null,
                    new ItemStack(Items.IRON_PICKAXE));
            h.assertTrue(drops.size() == 1 && drops.get(0).is(block(r + "_cobble").asItem()), r + " drops its cobble, got " + drops);
        }
        h.succeed();
    }

    private static void pillarVariants(GameTestHelper h) {
        // 8 side variants per axis, each its own model; read from the blockstate file packed in the jar
        for (String r : List.of("froth_stone", "natalite", "siphonite")) {
            String path = "/assets/saxum/blockstates/" + r + "_pillar.json";
            try (var in = SaxumGameTests.class.getResourceAsStream(path)) {
                h.assertTrue(in != null, "blockstate " + path);
                var json = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in)).getAsJsonObject();
                var axisY = json.getAsJsonObject("variants").get("axis=y");
                h.assertTrue(axisY.isJsonArray() && axisY.getAsJsonArray().size() > 1, r + " pillar has side variants");
            } catch (java.io.IOException e) {
                throw new IllegalStateException(e);
            }
            h.assertTrue(block(r + "_pillar").defaultBlockState().hasProperty(RotatedPillarBlock.AXIS), r + " pillar axis");
        }
        h.succeed();
    }

    private static void provinceBiomes(GameTestHelper h) {
        var biomes = h.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);
        var ids = SaxumData.derived().provinceIds();
        h.assertValueEqual(ids.size(), 8, "provinces");
        for (int i = 0; i < ids.size(); i++) {
            Identifier id = ids.get(i);
            var b = biomes.get(ResourceKey.create(Registries.BIOME, id));
            h.assertTrue(b.isPresent(), "biome " + id);
            h.assertValueEqual(SaxumWorld.provinceOfBiome(b.get()), i, "province of biome " + id);
            h.assertTrue(b.get().is(TagKey.create(Registries.BIOME, Identifier.withDefaultNamespace("is_overworld"))), id + " is overworld");
            h.assertTrue(BiomeSlices.status().stream().anyMatch(st -> st.biome().equals(id.toString())), "slice for " + id);
            var fx = b.get().value().getSpecialEffects();
            h.assertTrue(fx.grassColorOverride().isPresent() && fx.foliageColorOverride().isPresent(), id + " has its own grass and foliage");
            var def = SaxumData.provinces().get(id);
            h.assertTrue(def != null && def.boulderChance() > 0 && def.boulderBlock().isPresent(), id + " has surface boulders");
        }
        var plains = biomes.get(ResourceKey.create(Registries.BIOME, Identifier.withDefaultNamespace("plains"))).orElseThrow();
        h.assertValueEqual(SaxumWorld.provinceOfBiome(plains), -1, "plains is no province");
        h.succeed();
    }

    private static void caveBiomes(GameTestHelper h) {
        var biomes = h.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);
        TagKey<Biome> named = TagKey.create(Registries.BIOME, Saxum.id("hammer_named"));
        TagKey<Biome> cave = TagKey.create(Registries.BIOME, Identifier.fromNamespaceAndPath("c", "is_cave"));
        for (String path : List.of("fossil_caves", "crystal_vaults")) {
            Identifier id = Saxum.id(path);
            var b = biomes.get(ResourceKey.create(Registries.BIOME, id));
            h.assertTrue(b.isPresent(), "biome " + id);
            h.assertTrue(b.get().is(named), id + " is named by the hammer");
            h.assertTrue(b.get().is(cave), id + " is a cave biome");
            h.assertTrue(b.get().is(TagKey.create(Registries.BIOME, Identifier.withDefaultNamespace("is_overworld"))), id + " is overworld");
            h.assertTrue(BiomeSlices.status().stream().anyMatch(st -> st.biome().equals(id.toString())), "slice for " + id);
            h.assertValueEqual(SaxumWorld.provinceOfBiome(b.get()), -1, id + " is no province");
        }
        // the hammer also names the vanilla cave biomes
        for (String path : List.of("lush_caves", "dripstone_caves", "deep_dark")) {
            var b = biomes.get(ResourceKey.create(Registries.BIOME, Identifier.withDefaultNamespace(path)));
            h.assertTrue(b.isPresent() && b.get().is(named), path + " is named by the hammer");
        }
        // wide climate boxes, clear of lush caves (humidity 0.7+) and dripstone caves (continentalness 0.8+)
        var fossil = sliceClimate("fossil_caves");
        var crystal = sliceClimate("crystal_vaults");
        h.assertTrue(span(fossil, "humidity") >= 0.7 && span(fossil, "continentalness") >= 0.99, "fossil caves box is wide");
        h.assertTrue(span(crystal, "humidity") >= 0.75 && span(crystal, "temperature") >= 0.8
                && span(crystal, "continentalness") >= 0.8, "crystal vaults box is wide");
        for (var c : List.of(fossil, crystal)) {
            h.assertTrue(c.getAsJsonArray("humidity").get(1).getAsDouble() < 0.7, "cave box stays out of lush caves");
            h.assertTrue(c.getAsJsonArray("continentalness").get(1).getAsDouble() <= 0.8, "cave box stays out of dripstone caves");
        }
        h.assertTrue(fossil.getAsJsonArray("humidity").get(1).getAsDouble()
                <= crystal.getAsJsonArray("humidity").get(0).getAsDouble(), "cave boxes do not overlap");
        h.succeed();
    }

    private static com.google.gson.JsonObject sliceClimate(String biome) {
        String path = "/data/saxum/fundamentum/biome_slices/" + biome + ".json";
        try (var in = SaxumGameTests.class.getResourceAsStream(path)) {
            if (in == null) throw new IllegalStateException("missing " + path);
            return com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in)).getAsJsonObject()
                    .getAsJsonObject("climate");
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static double span(com.google.gson.JsonObject climate, String axis) {
        var a = climate.getAsJsonArray(axis);
        return a.get(1).getAsDouble() - a.get(0).getAsDouble();
    }

    private static final Map<String, Identifier> GEODE_CLUSTERS = Map.of(
            "old_seabed", Identifier.withDefaultNamespace("amethyst_cluster"),
            "folded_belt", Saxum.id("pyrite_cluster"),
            "deep_root", Saxum.id("olivine_cluster"),
            "chalk_downs", Saxum.id("quartz_cluster"),
            "old_shield", Saxum.id("pyrite_cluster"),
            "green_scar", Saxum.id("olivine_cluster"),
            "marble_hollow", Saxum.id("calcite_cluster"));

    private static void provinceGeodes(GameTestHelper h) {
        var placed = h.getLevel().registryAccess().lookupOrThrow(Registries.PLACED_FEATURE);
        h.assertValueEqual(SaxumData.provinces().size(), 8, "provinces");
        SaxumData.provinces().forEach((id, def) -> {
            var geode = def.extraFeatures().stream().filter(f -> f.getPath().endsWith("_geode")).findFirst();
            // Ash Fields has no geode: its quartz geode moved to the Nether, and only the quartz vault stays
            if (id.getPath().equals("ash_fields")) {
                h.assertTrue(geode.isEmpty(), "ash_fields has no geode");
                h.assertTrue(def.extraFeatures().contains(Saxum.id("extra/quartz_vault")), "ash_fields keeps its quartz vault");
                return;
            }
            h.assertTrue(geode.isPresent(), id + " has a geode");
            var pf = placed.get(ResourceKey.create(Registries.PLACED_FEATURE, geode.get()));
            h.assertTrue(pf.isPresent(), "placed feature " + geode.get());
            var cfg = (net.minecraft.world.level.levelgen.feature.configurations.GeodeConfiguration)
                    pf.get().value().feature().value().config();
            var placements = cfg.geodeBlockSettings.innerPlacements;
            Identifier cluster = BuiltInRegistries.BLOCK.getKey(placements.get(placements.size() - 1).getBlock());
            Identifier want = GEODE_CLUSTERS.get(id.getPath());
            h.assertValueEqual(cluster, want, id + " geode cluster");
            // every geode that grows crystals carries its own budding block as the alternate inner layer
            {
                var encoded = net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider.CODEC
                        .encodeStart(com.mojang.serialization.JsonOps.INSTANCE, cfg.geodeBlockSettings.alternateInnerLayerProvider)
                        .getOrThrow().getAsJsonObject();
                Identifier budding = Identifier.parse(encoded.getAsJsonObject("state").get("Name").getAsString());
                Identifier wantBudding = want.getNamespace().equals("minecraft") ? Identifier.withDefaultNamespace("budding_amethyst")
                        : Saxum.id("budding_" + want.getPath().replace("_cluster", ""));
                h.assertValueEqual(budding, wantBudding, id + " geode budding block");
            }
        });
        // varied: no cluster fills more than two provinces
        for (Identifier c : Set.copyOf(GEODE_CLUSTERS.values())) {
            long n = GEODE_CLUSTERS.values().stream().filter(c::equals).count();
            h.assertTrue(n <= 2, c + " fills " + n + " provinces");
        }
        for (String id : List.of("cave/fossil_floor", "cave/fossil_finds", "cave/crystal_ceiling", "cave/crystal_floor",
                "finds", "uranium/pitchblende", "uranium/glass")) {
            h.assertTrue(placed.get(ResourceKey.create(Registries.PLACED_FEATURE, Saxum.id(id))).isPresent(), "placed feature " + id);
        }
        h.succeed();
    }

    private static void findsPlace(GameTestHelper h) {
        h.assertValueEqual(SaxumData.finds().size(), 19, "finds tables");
        h.assertTrue(SaxumData.findsFor(Saxum.id("guttalite")).isPresent(), "guttalite has finds");
        for (String r : SPECIALS) h.assertTrue(SaxumData.findsFor(Saxum.id(r)).isPresent(), r + " has finds");
        BlockPos rel = new BlockPos(4, 2, 4);
        h.setBlock(rel.below(), Blocks.STONE);
        h.setBlock(rel, block("guttalite"));
        h.setBlock(rel.above(), Blocks.AIR);
        h.assertTrue(FindsFeature.place(h.getLevel(), h.absolutePos(rel), RandomSource.create(7)), "finds placed");
        h.assertBlockPresent(Blocks.SUSPICIOUS_GRAVEL, rel);
        BrushableBlockEntity be = h.getBlockEntity(rel, BrushableBlockEntity.class);
        h.assertTrue(be != null, "finds block has a brush entity");
        String saved = be.saveWithoutMetadata(h.getLevel().registryAccess()).toString();
        h.assertTrue(saved.contains("saxum:finds/guttalite"), "finds loot table, saved " + saved);
        // plain stone takes no finds
        BlockPos other = new BlockPos(6, 2, 4);
        h.setBlock(other, Blocks.STONE);
        h.assertTrue(!FindsFeature.place(h.getLevel(), h.absolutePos(other), RandomSource.create(7)), "stone gets no finds");
        // a special rock's cave floor takes its own finds
        BlockPos sp = new BlockPos(2, 2, 2);
        h.setBlock(sp.below(), Blocks.STONE);
        h.setBlock(sp, block("bitumite"));
        h.setBlock(sp.above(), Blocks.AIR);
        h.assertTrue(FindsFeature.place(h.getLevel(), h.absolutePos(sp), RandomSource.create(7)), "bitumite finds placed");
        BrushableBlockEntity sbe = h.getBlockEntity(sp, BrushableBlockEntity.class);
        String ssaved = sbe.saveWithoutMetadata(h.getLevel().registryAccess()).toString();
        h.assertTrue(ssaved.contains("saxum:finds/bitumite"), "bitumite finds loot table, saved " + ssaved);
        h.succeed();
    }

    private static void nataliteCompass(GameTestHelper h) {
        ServerPlayer sp = player(h);
        BlockPos abs = h.absolutePos(new BlockPos(4, 2, 4));
        ItemStack compass = new ItemStack(Items.COMPASS);
        NataliteBlock.bindCompass(compass, h.getLevel(), abs, sp);
        var tracker = compass.get(net.minecraft.core.component.DataComponents.LODESTONE_TRACKER);
        h.assertTrue(tracker != null && tracker.target().isPresent(), "compass bound");
        h.assertValueEqual(tracker.target().get().pos(), abs, "compass target");
        h.assertTrue(!tracker.tracked(), "compass keeps its target");
        h.succeed();
    }

    private static void lepiditeLithium(GameTestHelper h) {
        TagKey<Block> lithiumOre = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", "ores/lithium"));
        TagKey<Item> lithiumItem = TagKey.create(Registries.ITEM, Saxum.id("lithium_sources"));
        h.assertTrue(block("lepidite").defaultBlockState().is(lithiumOre), "lepidite is lithium ore");
        h.assertTrue(block("lepidite").asItem().getDefaultInstance().is(lithiumItem), "lepidite item is a lithium source");
        h.assertTrue(block("lepidite_cobble").asItem().getDefaultInstance().is(lithiumItem), "lepidite cobble is a lithium source");
        h.assertTrue(block("lepidite") instanceof com.oculifelis.saxum.block.GlintRockBlock, "lepidite glints");
        h.assertTrue(!(block("lepidite_bricks") instanceof com.oculifelis.saxum.block.GlintRockBlock), "lepidite bricks are plain");
        // random texture variants, read from the blockstate files packed in the jar
        for (var e : Map.of("lepidite", 12, "lepidite_cobble", 12, "mossy_lepidite_cobble", 8, "polished_lepidite", 20,
                "chiseled_lepidite", 1).entrySet()) {
            h.assertValueEqual(variantCount(e.getKey(), ""), e.getValue(), e.getKey() + " variants");
        }
        h.assertValueEqual(variantCount("lepidite_pillar", "axis=y"), 12, "lepidite pillar side variants");
        h.succeed();
    }

    private static int variantCount(String id, String key) {
        String path = "/assets/saxum/blockstates/" + id + ".json";
        try (var in = SaxumGameTests.class.getResourceAsStream(path)) {
            if (in == null) return -1;
            var v = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in)).getAsJsonObject()
                    .getAsJsonObject("variants").get(key);
            return v.isJsonArray() ? v.getAsJsonArray().size() : 1;
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Lepidite generates in two places: pockets in Old Shield gneiss and schist, and rare pockets in granite anywhere. */
    private static void lepiditePockets(GameTestHelper h) {
        var shield = SaxumData.provinces().get(Saxum.id("old_shield"));
        h.assertTrue(shield != null && shield.extraFeatures().contains(Saxum.id("extra/lepidite_pockets")),
                "the old shield runs lepidite pockets");
        var placed = h.getLevel().registryAccess().lookupOrThrow(Registries.PLACED_FEATURE);
        ResourceKey<net.minecraft.world.level.levelgen.placement.PlacedFeature> granite =
                ResourceKey.create(Registries.PLACED_FEATURE, Saxum.id("extra/lepidite_granite_pockets"));
        h.assertTrue(placed.get(granite).isPresent(), "granite pocket feature");
        for (var key : List.of(net.minecraft.world.level.biome.Biomes.PLAINS, net.minecraft.world.level.biome.Biomes.FOREST,
                net.minecraft.world.level.biome.Biomes.DRIPSTONE_CAVES)) {
            Biome b = h.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(key).value();
            boolean has = b.getGenerationSettings().features().stream().anyMatch(set -> set.stream().anyMatch(f -> f.is(granite)));
            h.assertTrue(has, "granite lepidite pockets run in " + key.identifier());
        }
        h.assertTrue(pocket(h, "extra/lepidite_pockets", block("vittalite").defaultBlockState(), Blocks.GRANITE.defaultBlockState()) > 0,
                "old shield pocket grows in vittalite");
        h.assertTrue(pocket(h, "extra/lepidite_granite_pockets", Blocks.GRANITE.defaultBlockState(), Blocks.STONE.defaultBlockState()) > 0,
                "granite pocket grows in granite");
        h.assertTrue(pocket(h, "extra/lepidite_granite_pockets", block("vittalite").defaultBlockState(), Blocks.STONE.defaultBlockState()) == 0,
                "granite pocket leaves other rock alone");
        h.succeed();
    }

    /** Fills a box with host rock (every fifth block another rock), places the pocket a few times, counts lepidite. */
    private static int pocket(GameTestHelper h, String feature, BlockState host, BlockState other) {
        var cf = h.getLevel().registryAccess().lookupOrThrow(Registries.CONFIGURED_FEATURE)
                .getOrThrow(ResourceKey.create(Registries.CONFIGURED_FEATURE, Saxum.id(feature))).value();
        for (int x = 1; x <= 7; x++) for (int y = 1; y <= 5; y++) for (int z = 1; z <= 7; z++)
            h.setBlock(new BlockPos(x, y, z), (x + y + z) % 5 == 0 ? other : host);
        for (long seed = 1; seed <= 12; seed++)
            cf.place(h.getLevel(), h.getLevel().getChunkSource().getGenerator(), RandomSource.create(seed), h.absolutePos(new BlockPos(4, 3, 4)));
        int n = 0;
        for (int x = 1; x <= 7; x++) for (int y = 1; y <= 5; y++) for (int z = 1; z <= 7; z++) {
            BlockState s = h.getBlockState(new BlockPos(x, y, z));
            if (s.is(block("lepidite"))) n++;
            if ((x + y + z) % 5 == 0) h.assertTrue(s == other, feature + " left " + other + " alone");
        }
        return n;
    }

    private static void crystalBlocks(GameTestHelper h) {
        TagKey<Block> uraniumOre = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", "ores/uranium"));
        TagKey<Block> sources = TagKey.create(Registries.BLOCK, Saxum.id("uranium_sources"));
        h.assertTrue(block("pitchblende").defaultBlockState().is(uraniumOre), "pitchblende is uranium ore");
        h.assertTrue(block("pitchblende").defaultBlockState().is(sources), "pitchblende is a uranium source");
        h.assertTrue(block("uranium_glass").defaultBlockState().is(sources), "uranium glass is a uranium source");
        h.assertTrue(block("pitchblende").asItem().getDefaultInstance().is(TagKey.create(Registries.ITEM,
                Identifier.fromNamespaceAndPath("c", "ores/uranium"))), "pitchblende item is uranium ore");
        for (String b : List.of("pyrite_block", "olivine_block", "pyrite_cluster", "olivine_cluster")) block(b);
        ServerLevel level = h.getLevel();
        BlockPos pos = h.absolutePos(new BlockPos(2, 2, 2));
        // a pickaxe takes 4 from a cluster, like amethyst
        for (String[] c : new String[][] {{"pyrite_cluster", "pyrite_cube"}, {"olivine_cluster", "olivine"}}) {
            List<ItemStack> drops = Block.getDrops(block(c[0]).defaultBlockState(), level, pos, null, null,
                    new ItemStack(Items.IRON_PICKAXE));
            int n = drops.stream().filter(s -> BuiltInRegistries.ITEM.getKey(s.getItem()).equals(Saxum.id(c[1])))
                    .mapToInt(ItemStack::getCount).sum();
            h.assertValueEqual(n, 4, c[0] + " drops, got " + drops);
        }
        h.succeed();
    }

    private static void buddingGrowth(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        for (String c : List.of("olivine", "calcite", "quartz", "pyrite")) {
            Block budding = block("budding_" + c);
            BlockPos rel = new BlockPos(2, 2, 2);
            BlockPos pos = h.absolutePos(rel);
            h.setBlock(rel, budding);
            for (Direction d : Direction.values()) h.setBlock(rel.relative(d), Blocks.AIR);
            h.assertTrue(budding.defaultBlockState().is(Blocks.BUDDING_AMETHYST) == false, c + " budding is its own block");
            h.assertValueEqual(budding.defaultBlockState().getPistonPushReaction(),
                    net.minecraft.world.level.material.PushReaction.DESTROY, c + " budding push reaction");
            // stage by stage: small, medium, large, cluster, then nothing more
            BuddingCrystalBlock b = (BuddingCrystalBlock) budding;
            List<String> stages = List.of("small_" + c + "_bud", "medium_" + c + "_bud", "large_" + c + "_bud", c + "_cluster");
            for (String stage : stages) {
                h.assertTrue(b.grow(level, pos, Direction.UP), c + " grows " + stage);
                h.assertBlockPresent(block(stage), rel.above());
                h.assertValueEqual(h.getBlockState(rel.above()).getValue(net.minecraft.world.level.block.AmethystClusterBlock.FACING),
                        Direction.UP, stage + " faces away from the budding block");
            }
            h.assertTrue(!b.grow(level, pos, Direction.UP), c + " stops at the cluster");
            // a solid neighbour takes no bud
            h.setBlock(rel.north(), Blocks.STONE);
            h.assertTrue(!b.grow(level, pos, Direction.NORTH), c + " does not grow into stone");
            // random ticks grow buds on their own, roughly one tick in five tries a side
            h.setBlock(rel.above(), Blocks.AIR);
            RandomSource rand = RandomSource.create(11);
            for (int i = 0; i < 400; i++) budding.defaultBlockState().randomTick(level, pos, rand);
            boolean any = false;
            for (Direction d : Direction.values()) any |= h.getBlockState(rel.relative(d)).is(block("small_" + c + "_bud"))
                    || h.getBlockState(rel.relative(d)).is(block("medium_" + c + "_bud"))
                    || h.getBlockState(rel.relative(d)).is(block("large_" + c + "_bud"))
                    || h.getBlockState(rel.relative(d)).is(block(c + "_cluster"));
            h.assertTrue(any, c + " budding block grew a bud on random ticks");
            // drops: nothing from the budding block even with silk touch, silk touch keeps a bud, a pickaxe gets nothing from it
            ItemStack silk = new ItemStack(Items.IRON_PICKAXE);
            silk.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                    .getOrThrow(net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH), 1);
            h.assertTrue(Block.getDrops(budding.defaultBlockState(), level, pos, null, null, silk).isEmpty(), c + " budding drops nothing");
            h.assertTrue(Block.getDrops(budding.defaultBlockState(), level, pos, null, null, new ItemStack(Items.IRON_PICKAXE)).isEmpty(),
                    c + " budding drops nothing to a pickaxe");
            for (String stage : stages.subList(0, 3)) {
                h.assertTrue(Block.getDrops(block(stage).defaultBlockState(), level, pos, null, null, new ItemStack(Items.IRON_PICKAXE)).isEmpty(),
                        stage + " drops nothing without silk touch");
                List<ItemStack> kept = Block.getDrops(block(stage).defaultBlockState(), level, pos, null, null, silk);
                h.assertTrue(kept.size() == 1 && kept.get(0).is(block(stage).asItem()), stage + " silk touch keeps the bud, got " + kept);
            }
        }
        h.succeed();
    }

    private static void netherQuartzGeode(GameTestHelper h) {
        var biomes = h.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);
        var placed = h.getLevel().registryAccess().lookupOrThrow(Registries.PLACED_FEATURE)
                .getOrThrow(ResourceKey.create(Registries.PLACED_FEATURE, Saxum.id("extra/quartz_geode")));
        TagKey<Biome> nether = TagKey.create(Registries.BIOME, Identifier.withDefaultNamespace("is_nether"));
        TagKey<Biome> overworld = TagKey.create(Registries.BIOME, Identifier.withDefaultNamespace("is_overworld"));
        int inNether = 0;
        for (Holder<Biome> b : biomes.getTagOrEmpty(nether)) {
            inNether++;
            h.assertTrue(b.value().getGenerationSettings().features().stream().anyMatch(step -> step.contains(placed)),
                    b.getRegisteredName() + " places the quartz geode");
        }
        h.assertTrue(inNether > 0, "nether biomes found");
        for (Holder<Biome> b : biomes.getTagOrEmpty(overworld)) {
            h.assertTrue(b.value().getGenerationSettings().features().stream().noneMatch(step -> step.contains(placed)),
                    b.getRegisteredName() + " no longer places the quartz geode");
        }
        // province extras no longer list it
        SaxumData.provinces().forEach((id, def) -> h.assertTrue(!def.extraFeatures().contains(Saxum.id("extra/quartz_geode")),
                id + " leaves the quartz geode to the Nether"));
        h.succeed();
    }

    private static void sabliteNether(GameTestHelper h) {
        var biomes = h.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);
        var placed = h.getLevel().registryAccess().lookupOrThrow(Registries.PLACED_FEATURE)
                .getOrThrow(ResourceKey.create(Registries.PLACED_FEATURE, Saxum.id("extra/sablite_masses")));
        int inNether = 0;
        for (Holder<Biome> b : biomes.getTagOrEmpty(TagKey.create(Registries.BIOME, Identifier.withDefaultNamespace("is_nether")))) {
            inNether++;
            h.assertTrue(b.value().getGenerationSettings().features().stream().anyMatch(step -> step.contains(placed)),
                    b.getRegisteredName() + " places sablite masses");
        }
        h.assertTrue(inNether > 0, "nether biomes found");
        for (Holder<Biome> b : biomes.getTagOrEmpty(TagKey.create(Registries.BIOME, Identifier.withDefaultNamespace("is_overworld")))) {
            h.assertTrue(b.value().getGenerationSettings().features().stream().noneMatch(step -> step.contains(placed)),
                    b.getRegisteredName() + " places no sablite");
        }
        h.assertTrue(sablite(h, Blocks.NETHERRACK.defaultBlockState()) > 0, "sablite grows in netherrack");
        h.assertTrue(sablite(h, Blocks.BLACKSTONE.defaultBlockState()) > 0, "sablite grows in blackstone");
        h.assertTrue(sablite(h, Blocks.STONE.defaultBlockState()) == 0, "sablite leaves overworld stone alone");
        h.succeed();
    }

    private static int sablite(GameTestHelper h, BlockState host) {
        var cf = h.getLevel().registryAccess().lookupOrThrow(Registries.CONFIGURED_FEATURE)
                .getOrThrow(ResourceKey.create(Registries.CONFIGURED_FEATURE, Saxum.id("extra/sablite_masses"))).value();
        for (int x = 1; x <= 7; x++) for (int y = 1; y <= 5; y++) for (int z = 1; z <= 7; z++) h.setBlock(new BlockPos(x, y, z), host);
        for (long seed = 1; seed <= 6; seed++)
            cf.place(h.getLevel(), h.getLevel().getChunkSource().getGenerator(), RandomSource.create(seed), h.absolutePos(new BlockPos(4, 3, 4)));
        int n = 0;
        for (int x = 1; x <= 7; x++) for (int y = 1; y <= 5; y++) for (int z = 1; z <= 7; z++)
            if (h.getBlockState(new BlockPos(x, y, z)).is(block("sablite"))) n++;
        return n;
    }

    /** Stacked columns, flared columns and spires pick base, middle and top from the same block above and below. */
    private static void columnParts(GameTestHelper h) {
        for (String id : List.of("guttalite_column", "sablite_flared_column", "terracite_spire")) {
            Block b = block(id);
            BlockPos p0 = new BlockPos(2, 2, 2);
            for (int i = 0; i < 3; i++) h.setBlock(p0.above(i), b);
            for (int i = 0; i < 3; i++) {
                BlockPos p = p0.above(i);
                h.setBlock(p, ((com.oculifelis.saxum.block.StackedBlock) b).partAt(h.getLevel(), h.absolutePos(p))
                        == null ? b.defaultBlockState() : b.defaultBlockState().setValue(com.oculifelis.saxum.block.StackedBlock.PART,
                        ((com.oculifelis.saxum.block.StackedBlock) b).partAt(h.getLevel(), h.absolutePos(p))));
            }
            h.assertBlockProperty(p0, com.oculifelis.saxum.block.StackedBlock.PART, com.oculifelis.saxum.block.StackedBlock.Part.BASE);
            h.assertBlockProperty(p0.above(), com.oculifelis.saxum.block.StackedBlock.PART, com.oculifelis.saxum.block.StackedBlock.Part.MIDDLE);
            h.assertBlockProperty(p0.above(2), com.oculifelis.saxum.block.StackedBlock.PART, com.oculifelis.saxum.block.StackedBlock.Part.TOP);
            // breaking the top turns the middle into the new top through the neighbour update
            h.setBlock(p0.above(2), net.minecraft.world.level.block.Blocks.AIR);
            h.assertBlockProperty(p0.above(), com.oculifelis.saxum.block.StackedBlock.PART, com.oculifelis.saxum.block.StackedBlock.Part.TOP);
            h.setBlock(p0, net.minecraft.world.level.block.Blocks.AIR);
            h.assertBlockProperty(p0.above(), com.oculifelis.saxum.block.StackedBlock.PART, com.oculifelis.saxum.block.StackedBlock.Part.SINGLE);
            h.setBlock(p0.above(), net.minecraft.world.level.block.Blocks.AIR);
        }
        h.succeed();
    }

    /** Hex column stubs drop one stub per layer. */
    private static void hexColumnStack(GameTestHelper h) {
        Block b = block("sablite_hex_column");
        for (int n = 1; n <= 4; n++) {
            BlockState s = b.defaultBlockState().setValue(com.oculifelis.saxum.block.HexColumnBlock.HEIGHT, n);
            List<ItemStack> drops = Block.getDrops(s, h.getLevel(), h.absolutePos(new BlockPos(1, 2, 1)), null, null,
                    new ItemStack(Items.IRON_PICKAXE));
            int count = drops.stream().mapToInt(ItemStack::getCount).sum();
            h.assertTrue(count == n, "height " + n + " drops " + count);
        }
        h.succeed();
    }

    /** Large bricks take their pattern piece from their place in the world grid, whatever state they were set with. */
    private static void largeBrickGrid(GameTestHelper h) {
        Block b = block("large_cretite_bricks");
        for (int x = 0; x < 3; x++) {
            for (int y = 2; y < 4; y++) {
                BlockPos p = new BlockPos(x, y, 1);
                h.getLevel().setBlock(h.absolutePos(p), b.defaultBlockState(), Block.UPDATE_ALL);
                BlockPos a = h.absolutePos(p);
                BlockState s = h.getBlockState(p);
                h.assertTrue(s.getValue(com.oculifelis.saxum.block.LargeBrickBlock.GX) == Math.floorMod(a.getX(), 3)
                        && s.getValue(com.oculifelis.saxum.block.LargeBrickBlock.GY) == Math.floorMod(a.getY(), 2)
                        && s.getValue(com.oculifelis.saxum.block.LargeBrickBlock.GZ) == Math.floorMod(a.getZ(), 3), "grid piece at " + a);
            }
        }
        h.succeed();
    }

    /** Inlay joins to inlay beside it, so a floor shows one border around its edge. */
    private static void inlayBorder(GameTestHelper h) {
        Block b = block("guttalite_inlay");
        BlockPos a = new BlockPos(1, 1, 1);
        BlockPos c = a.east();
        h.setBlock(a, b);
        h.setBlock(c, ((com.oculifelis.saxum.block.InlayBlock) b).connect(h.getLevel(), h.absolutePos(c)));
        h.assertBlockProperty(c, com.oculifelis.saxum.block.InlayBlock.WEST, true);
        h.assertBlockProperty(a, com.oculifelis.saxum.block.InlayBlock.EAST, true);
        h.assertBlockProperty(a, com.oculifelis.saxum.block.InlayBlock.WEST, false);
        h.succeed();
    }

    /** Every rock comes as each building piece, and each piece drops itself. */
    private static void decorForms(GameTestHelper h) {
        BlockPos pos = h.absolutePos(new BlockPos(2, 2, 2));
        int n = 0;
        for (var r : java.util.stream.Stream.concat(com.oculifelis.saxum.registry.SaxumBlocks.ROCKS.stream(),
                com.oculifelis.saxum.registry.SaxumBlocks.SPECIALS.stream()).toList()) {
            for (String d : com.oculifelis.saxum.registry.SaxumBlocks.DECOR) {
                Block b = block(com.oculifelis.saxum.registry.SaxumBlocks.decorId(d, r.name()));
                List<ItemStack> drops = Block.getDrops(b.defaultBlockState(), h.getLevel(), pos, null, null,
                        new ItemStack(Items.IRON_PICKAXE));
                h.assertTrue(drops.size() == 1 && drops.get(0).is(b.asItem()), b + " drops itself, got " + drops);
                n++;
            }
        }
        h.assertTrue(n == 190, "decor count " + n);
        for (String id : List.of("strata_trim", "ember_hearthrock_vent", "lava_lit_cobble", "starfield_sablite",
                "bioluminescent_verdine", "glinting_lepidite_bricks", "phosphor_pitchblende", "shimmering_shinite")) {
            Block b = block(id);
            List<ItemStack> drops = Block.getDrops(b.defaultBlockState(), h.getLevel(), pos, null, null, new ItemStack(Items.IRON_PICKAXE));
            h.assertTrue(drops.size() == 1 && drops.get(0).is(b.asItem()), id + " drops itself");
        }
        h.assertTrue(block("lava_lit_cobble").defaultBlockState().getLightEmission() > 0, "lava-lit cobble glows");
        h.succeed();
    }

    /** Mosaics pick their tile from their place in the world: offcut repeats every two blocks, sun every three. */
    private static void mosaicGrid(GameTestHelper h) {
        for (String id : List.of("offcut_mosaic", "sun_mosaic")) {
            var b = (com.oculifelis.saxum.block.MosaicBlock) block(id);
            int size = id.startsWith("offcut") ? 2 : 3;
            for (int x = 0; x < 3; x++) {
                for (int z = 0; z < 3; z++) {
                    BlockPos p = new BlockPos(x, 1 + (id.startsWith("sun") ? 1 : 0), z);
                    BlockPos a = h.absolutePos(p);
                    h.getLevel().setBlock(a, b.defaultBlockState(), Block.UPDATE_ALL);
                    BlockState s = h.getBlockState(p);
                    h.assertTrue(s.getValue(com.oculifelis.saxum.block.MosaicBlock.PX) == Math.floorMod(a.getX(), size)
                            && s.getValue(com.oculifelis.saxum.block.MosaicBlock.PZ) == Math.floorMod(a.getZ(), size), id + " tile at " + a);
                }
            }
        }
        h.succeed();
    }

    /** Pebble carpet joins to carpet beside it and breaks when its floor is gone. */
    private static void pebbleCarpetJoins(GameTestHelper h) {
        var b = (com.oculifelis.saxum.block.PebbleCarpetBlock) block("pebble_carpet");
        BlockPos a = new BlockPos(1, 2, 1);
        BlockPos c = a.east();
        h.setBlock(a.below(), Blocks.STONE);
        h.setBlock(c.below(), Blocks.STONE);
        h.setBlock(a, b);
        h.setBlock(c, b.connect(h.getLevel(), h.absolutePos(c)));
        h.assertBlockProperty(c, com.oculifelis.saxum.block.PebbleCarpetBlock.WEST, true);
        h.assertBlockProperty(a, com.oculifelis.saxum.block.PebbleCarpetBlock.EAST, true);
        h.assertBlockProperty(a, com.oculifelis.saxum.block.PebbleCarpetBlock.NORTH, false);
        h.setBlock(c.below(), Blocks.AIR);
        h.assertBlockNotPresent(b, c);
        h.succeed();
    }

    /** Lichen on the same surface joins up, lichen on another surface does not, and lichen falls off when its rock goes. */
    private static void lichenJoins(GameTestHelper h) {
        for (String id : List.of("ember_lichen", "pulse_lichen")) {
            var b = (com.oculifelis.saxum.block.LichenBlock) block(id);
            int y = id.startsWith("ember") ? 2 : 4;
            BlockPos a = new BlockPos(1, y, 1);
            BlockPos c = a.east();
            h.setBlock(a.below(), Blocks.STONE);
            h.setBlock(c.below(), Blocks.STONE);
            h.setBlock(a, b.connect(h.getLevel(), h.absolutePos(a), Direction.DOWN));
            h.setBlock(c, b.connect(h.getLevel(), h.absolutePos(c), Direction.DOWN));
            h.assertBlockProperty(a, com.oculifelis.saxum.block.LichenBlock.SIDES.get(Direction.EAST), true);
            h.assertBlockProperty(c, com.oculifelis.saxum.block.LichenBlock.SIDES.get(Direction.WEST), true);
            h.assertBlockProperty(a, com.oculifelis.saxum.block.LichenBlock.SIDES.get(Direction.WEST), false);
            BlockPos ac = h.absolutePos(c);
            h.assertTrue(h.getBlockState(c).getValue(com.oculifelis.saxum.block.LichenBlock.TILE)
                    == com.oculifelis.saxum.block.LichenBlock.tile(ac, Direction.DOWN), id + " tile");
            h.assertTrue(b.defaultBlockState().getLightEmission() > 0, id + " glows");
            BlockPos odd = new BlockPos(3, y, 3);
            h.setBlock(odd.below(), Blocks.STONE);
            h.setBlock(odd, b);
            h.assertTrue(h.getBlockState(odd).getValue(com.oculifelis.saxum.block.LichenBlock.TILE)
                    == com.oculifelis.saxum.block.LichenBlock.tile(h.absolutePos(odd), Direction.DOWN), id + " tile when set directly");
            h.setBlock(c.below(), Blocks.AIR);
            h.assertBlockNotPresent(b, c);
            h.assertBlockProperty(a, com.oculifelis.saxum.block.LichenBlock.SIDES.get(Direction.EAST), false);
        }
        h.succeed();
    }

    /** Rock dripstone hangs in tapering columns, re-tips when its tip breaks and falls apart when its rock is gone. */
    private static void rockDripstone(GameTestHelper h) {
        var T = com.oculifelis.saxum.block.RockDripstoneBlock.THICKNESS;
        int x = 0;
        for (String r : com.oculifelis.saxum.registry.SaxumBlocks.DRIPSTONE_ROCKS) {
            var d = (com.oculifelis.saxum.block.RockDripstoneBlock) block(r + "_pointed_dripstone");
            BlockPos top = new BlockPos(x, 4, 1);
            h.setBlock(top, block(r));
            int len = com.oculifelis.saxum.world.RockDripstoneFeature.column(h.getLevel(), h.absolutePos(top.below()), Direction.DOWN, d, 3);
            h.assertTrue(len == 3, r + " column length " + len);
            h.assertBlockProperty(top.below(), T, net.minecraft.world.level.block.state.properties.DripstoneThickness.BASE);
            h.assertBlockProperty(top.below(2), T, net.minecraft.world.level.block.state.properties.DripstoneThickness.FRUSTUM);
            h.assertBlockProperty(top.below(3), T, net.minecraft.world.level.block.state.properties.DripstoneThickness.TIP);
            h.setBlock(top.below(3), Blocks.AIR);
            h.assertBlockProperty(top.below(2), T, net.minecraft.world.level.block.state.properties.DripstoneThickness.TIP);
            h.assertTrue(d.defaultBlockState().getLightEmission() == (r.equals("hearthrock") ? 3 : 0), r + " light");
            h.setBlock(top, Blocks.AIR);
            x += 1;
        }
        h.succeedWhen(() -> {
            for (int i = 0; i < com.oculifelis.saxum.registry.SaxumBlocks.DRIPSTONE_ROCKS.size(); i++) {
                h.assertBlockPresent(Blocks.AIR, new BlockPos(i, 3, 1));
                h.assertBlockPresent(Blocks.AIR, new BlockPos(i, 2, 1));
            }
        });
    }

    /** Polished shinite turns into aurora shinite only with an upright end rod on top under the night sky. */
    private static void auroraShinite(GameTestHelper h) {
        var seed = (com.oculifelis.saxum.block.AuroraSeedBlock) block("polished_shinite");
        BlockPos p = new BlockPos(1, 1, 1);
        h.setBlock(p, seed);
        h.assertTrue(!seed.charge(h.getLevel(), h.absolutePos(p)), "no rod, no aurora");
        h.setBlock(p.above(), Blocks.END_ROD.defaultBlockState().setValue(net.minecraft.world.level.block.EndRodBlock.FACING, Direction.DOWN));
        h.assertTrue(!seed.charge(h.getLevel(), h.absolutePos(p)), "a hanging rod does not count");
        h.setBlock(p.above(), Blocks.END_ROD.defaultBlockState().setValue(net.minecraft.world.level.block.EndRodBlock.FACING, Direction.UP));
        boolean night = h.getLevel().isDarkOutside() && h.getLevel().canSeeSky(h.absolutePos(p.above(2)));
        h.assertTrue(seed.charge(h.getLevel(), h.absolutePos(p)) == night, "turns only at night under open sky");
        if (night) h.assertBlockPresent(block("aurora_shinite"), p);
        BlockPos pos = h.absolutePos(new BlockPos(3, 3, 3));
        for (String id : List.of("aurora_shinite", "offcut_mosaic", "sun_mosaic", "pebble_carpet", "ember_lichen", "pulse_lichen")) {
            Block b = block(id);
            List<ItemStack> drops = Block.getDrops(b.defaultBlockState(), h.getLevel(), pos, null, null, new ItemStack(Items.IRON_PICKAXE));
            h.assertTrue(drops.size() == 1 && drops.get(0).is(b.asItem()), id + " drops itself, got " + drops);
        }
        h.succeed();
    }

    /** Places a saxum:sig/ feature a few times at the box middle. */
    private static void sig(GameTestHelper h, String feature, BlockPos at) {
        var cf = h.getLevel().registryAccess().lookupOrThrow(Registries.CONFIGURED_FEATURE)
                .getOrThrow(ResourceKey.create(Registries.CONFIGURED_FEATURE, Saxum.id("sig/" + feature))).value();
        for (long seed = 1; seed <= 12; seed++)
            cf.place(h.getLevel(), h.getLevel().getChunkSource().getGenerator(), RandomSource.create(seed), h.absolutePos(at));
    }

    private static int countIn(GameTestHelper h, Block b) {
        int n = 0;
        for (int x = 1; x <= 7; x++) for (int y = 1; y <= 5; y++) for (int z = 1; z <= 7; z++)
            if (h.getBlockState(new BlockPos(x, y, z)).is(b)) n++;
        return n;
    }

    private static void fillBox(GameTestHelper h, BlockState host, boolean hollow) {
        for (int x = 1; x <= 7; x++) for (int y = 1; y <= 5; y++) for (int z = 1; z <= 7; z++) {
            boolean inside = hollow && x > 1 && x < 7 && y > 1 && y < 5 && z > 1 && z < 7;
            h.setBlock(new BlockPos(x, y, z), inside ? Blocks.AIR.defaultBlockState() : host);
        }
    }

    /** Signature seams run through their own rock and nowhere else. */
    private static void signatureSeams(GameTestHelper h) {
        String[][] cases = {{"smouldering_seams", "mirebed", "smouldering_mirebed"},
                {"garnet_schist", "scintillite", "garnet_scintillite"},
                {"starfield_glitter", "sablite", "starfield_sablite"}};
        for (String[] c : cases) {
            fillBox(h, block(c[1]).defaultBlockState(), false);
            sig(h, c[0], new BlockPos(4, 3, 4));
            h.assertTrue(countIn(h, block(c[2])) > 0, c[0] + " makes " + c[2] + " in " + c[1]);
            fillBox(h, Blocks.STONE.defaultBlockState(), false);
            sig(h, c[0], new BlockPos(4, 3, 4));
            h.assertTrue(countIn(h, block(c[2])) == 0, c[0] + " leaves stone alone");
        }
        h.succeed();
    }

    /** Coats and curtains dress the open faces of a hollow in their rock. */
    private static void signatureCoats(GameTestHelper h) {
        String[][] cases = {{"karst_flowstone", "guttalite", "guttalite_flowstone"}, {"shinite_ripples", "shinite", "rippled_shinite"},
                {"ashveil_tafoni", "ashveil", "ashveil_tafoni"},
                {"verdine_slickensides", "verdine", "bioluminescent_verdine"}, {"lustrine_curtains", "lustrine", "lustrine_flowstone"}};
        for (String[] c : cases) {
            fillBox(h, block(c[1]).defaultBlockState(), true);
            sig(h, c[0], new BlockPos(4, 2, 4));
            h.assertTrue(countIn(h, block(c[2])) > 0, c[0] + " makes " + c[2]);
            // a coat never fills the hollow itself
            if (!c[0].equals("lustrine_curtains")) h.assertBlockPresent(Blocks.AIR, new BlockPos(4, 3, 4));
        }
        h.succeed();
    }

    private static void signatureBlocks(GameTestHelper h) {
        h.assertTrue(block("smouldering_mirebed").defaultBlockState().getLightEmission() > 0, "smouldering mirebed glows");
        h.assertTrue(block("tar_seep").defaultBlockState().is(net.minecraft.tags.BlockTags.MINEABLE_WITH_SHOVEL), "tar is dug with a shovel");
        h.assertTrue(block("tar_seep").getSpeedFactor() < 1.0F, "tar slows walking");
        BlockPos pos = h.absolutePos(new BlockPos(3, 3, 3));
        for (String id : com.oculifelis.saxum.registry.SaxumBlocks.SIGNATURE.stream().map(l -> l[0]).toList()) {
            Block b = block(id);
            h.assertTrue(b.defaultBlockState().is(net.minecraft.tags.BlockTags.MINEABLE_WITH_PICKAXE), id + " is mined with a pickaxe");
            List<ItemStack> drops = Block.getDrops(b.defaultBlockState(), h.getLevel(), pos, null, null, new ItemStack(Items.IRON_PICKAXE));
            h.assertTrue(drops.size() == 1 && drops.get(0).is(b.asItem()), id + " drops itself, got " + drops);
        }
        h.succeed();
    }

    /** Every landform loads as a saxum:landform feature and sits in a province. */
    private static void landformsLoad(GameTestHelper h) {
        var reg = h.getLevel().registryAccess().lookupOrThrow(Registries.CONFIGURED_FEATURE);
        for (String id : List.of("karst_sinkholes", "chalk_dolines", "limestone_pavement", "slate_scree", "gneiss_scree",
                "spring_cones", "exfoliation_domes")) {
            var cf = reg.getOrThrow(ResourceKey.create(Registries.CONFIGURED_FEATURE, Saxum.id("sig/" + id))).value();
            h.assertTrue(cf.feature() == com.oculifelis.saxum.registry.SaxumRegistries.LANDFORM.get(), id + " is a landform");
        }
        h.succeed();
    }

    /** Motif blocks are cut at the stonecutter from the rock and from its polished form. */
    private static void motifStonecutting(GameTestHelper h) {
        var recipes = h.getLevel().recipeAccess();
        String[][] cases = {{"staurolite_scintillite", "scintillite"}, {"pipe_ring_siphonite", "siphonite"}};
        for (String[] c : cases) for (String src : List.of(c[1], "polished_" + c[1])) {
            var key = ResourceKey.create(Registries.RECIPE, Saxum.id("stonecutting/" + c[0] + "_from_" + src));
            h.assertTrue(recipes.byKey(key).isPresent(), "stonecutter makes " + c[0] + " from " + src);
        }
        h.succeed();
    }

    /** Every config group is on by default, the data condition is registered, and moved biome features load. */
    private static void configGroups(GameTestHelper h) {
        for (com.oculifelis.saxum.SaxumConfig.Group g : com.oculifelis.saxum.SaxumConfig.Group.values()) {
            if (!com.oculifelis.saxum.SaxumConfig.on(g)) throw h.assertionException("group off by default: " + g.getSerializedName());
        }
        if (!net.neoforged.neoforge.registries.NeoForgeRegistries.CONDITION_SERIALIZERS.containsKey(Saxum.id("enabled"))) {
            throw h.assertionException("saxum:enabled condition not registered");
        }
        var mods = h.getLevel().registryAccess().lookupOrThrow(net.neoforged.neoforge.registries.NeoForgeRegistries.Keys.BIOME_MODIFIERS);
        for (String id : new String[] {"biome_crystal_vaults_crystal_ceiling", "biome_crystal_vaults_crystal_floor",
                "extra_sablite_masses_starfield_glitter"}) {
            if (mods.get(ResourceKey.create(net.neoforged.neoforge.registries.NeoForgeRegistries.Keys.BIOME_MODIFIERS, Saxum.id(id))).isEmpty()) {
                throw h.assertionException("biome modifier missing: " + id);
            }
        }
        for (String id : new String[] {"staurolite_scintillite", "natalite_inlay", "budding_quartz", "ember_lichen",
                "guttalite_pointed_dripstone", "sun_mosaic", "starfield_sablite", "tar_seep"}) {
            if (!BuiltInRegistries.BLOCK.containsKey(Saxum.id(id))) throw h.assertionException("block missing: " + id);
        }
        h.succeed();
    }

}
