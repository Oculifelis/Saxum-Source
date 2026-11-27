package com.oculifelis.saxum.gametest;

import com.mojang.authlib.GameProfile;
import com.oculifelis.saxum.Saxum;
import com.oculifelis.saxum.block.FossilBlock;
import com.oculifelis.saxum.block.FossilDisplayBlock;
import com.oculifelis.saxum.data.SaxumData;
import com.oculifelis.saxum.event.SaxumEvents;
import com.oculifelis.saxum.item.ProspectingHammerItem;
import com.oculifelis.saxum.registry.SaxumItems;
import com.oculifelis.saxum.world.BandFeature;
import com.oculifelis.saxum.world.BandSampler;
import com.oculifelis.saxum.world.ProvinceMap;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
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

    private static Block block(String path) {
        return BuiltInRegistries.BLOCK.getOptional(Saxum.id(path)).orElseThrow(() -> new IllegalStateException("missing block " + path));
    }

    private static void tablesLoaded(GameTestHelper h) {
        h.assertValueEqual(SaxumData.rocks().size(), 4, "rocks");
        h.assertValueEqual(SaxumData.provinces().size(), 4, "provinces");
        h.assertValueEqual(SaxumData.traits().size(), 3, "traits");
        h.assertValueEqual(SaxumData.fossilSets().size(), 5, "fossil sets");
        SaxumData.Derived d = SaxumData.derived();
        h.assertTrue(!d.bandRocks().isEmpty(), "band rocks resolved");
        h.assertValueEqual(d.bands().size(), 4, "band lists");
        h.assertTrue(SaxumData.rockOf(block("seepstone")).isPresent(), "seepstone is a rock");
        h.assertTrue(SaxumData.rockOf(block("polished_hearthrock")).isPresent(), "polished hearthrock is a rock");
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
        BlockState seep = block("seepstone").defaultBlockState();
        h.assertTrue(seep.is(roots), "seepstone feeds dripstone");
        h.assertTrue(SaxumData.trait(seep.getBlock(), SaxumData.POROUS) > 1.0, "seepstone is porous");
        h.assertTrue(SaxumData.trait(block("shearslate"), SaxumData.POROUS) == 0.0, "shearslate is not porous");
        h.succeed();
    }

    private static void hammerReadout(GameTestHelper h) {
        ServerPlayer sp = player(h);
        BlockPos rel = new BlockPos(4, 2, 4);
        h.setBlock(rel, block("shearslate"));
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
        Block fossil = block("seepstone_fossil");
        h.setBlock(rel, fossil);
        h.assertTrue(h.getBlockEntity(rel, BrushableBlockEntity.class) != null, "fossil has a brush entity");
        h.assertValueEqual(((FossilBlock) fossil).lootTable().identifier().toString(), "saxum:archaeology/seepstone_fossil", "loot table");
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
}
