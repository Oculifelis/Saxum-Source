package com.oculifelis.saxum.registry;

import net.minecraft.world.level.block.IronBarsBlock;
import com.oculifelis.saxum.block.ConnectedGlassBlock;
import com.oculifelis.saxum.block.CrystalLanternBlock;
import com.oculifelis.saxum.Saxum;
import com.oculifelis.saxum.SaxumConfig;
import com.oculifelis.saxum.SaxumConfig.Group;
import com.oculifelis.saxum.block.AccretingRockBlock;
import com.oculifelis.saxum.block.FrothStoneBlock;
import com.oculifelis.saxum.block.FossilBlock;
import com.oculifelis.saxum.block.FossilDisplayBlock;
import com.oculifelis.saxum.block.GlintRockBlock;
import com.oculifelis.saxum.block.NataliteBlock;
import com.oculifelis.saxum.block.BitumiteBlock;
import com.oculifelis.saxum.block.SteamVentBlock;
import com.oculifelis.saxum.block.GeyserVentBlock;
import com.oculifelis.saxum.block.GemChandelierBlock;
import com.oculifelis.saxum.block.GemSconceBlock;
import com.oculifelis.saxum.block.GrilleBlock;
import com.oculifelis.saxum.block.HexColumnBlock;
import com.oculifelis.saxum.block.InlayBlock;
import com.oculifelis.saxum.block.KeystoneBlock;
import com.oculifelis.saxum.block.AuroraSeedBlock;
import com.oculifelis.saxum.block.LargeBrickBlock;
import com.oculifelis.saxum.block.LichenBlock;
import com.oculifelis.saxum.block.MosaicBlock;
import com.oculifelis.saxum.block.PebbleCarpetBlock;
import com.oculifelis.saxum.block.RockDripstoneBlock;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import com.oculifelis.saxum.block.StackedBlock;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.sounds.SoundEvents;
import com.oculifelis.saxum.block.BuddingCrystalBlock;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class SaxumBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Saxum.MODID);

    /**
     * A rock. {@code polishedLight} is the light level of its polished shapes, {@code friction} the slipperiness of
     * every form (0.6 is plain stone) and {@code behaviour} picks the block class of its raw form.
     */
    public record Rock(String name, float hardness, float blast, MapColor color, int polishedLight, SoundType sound,
                       float friction, String behaviour) {
        Rock(String name, float hardness, float blast, MapColor color, int polishedLight, SoundType sound) {
            this(name, hardness, blast, color, polishedLight, sound, 0.6F, "plain");
        }
    }

    public static final List<Rock> ROCKS = List.of(
            new Rock("guttalite", 1.0F, 4.0F, MapColor.SAND, 0, SoundType.STONE),
            new Rock("schizolith", 1.8F, 6.0F, MapColor.COLOR_GRAY, 0, SoundType.DEEPSLATE_TILES),
            new Rock("lustrine", 2.2F, 6.0F, MapColor.QUARTZ, 1, SoundType.STONE),
            new Rock("hearthrock", 3.5F, 9.0F, MapColor.COLOR_BLACK, 0, SoundType.DEEPSLATE),
            new Rock("cretite", 0.8F, 3.0F, MapColor.SNOW, 0, SoundType.CALCITE),
            new Rock("mirebed", 1.2F, 4.0F, MapColor.TERRACOTTA_GRAY, 0, SoundType.TUFF),
            new Rock("scintillite", 2.0F, 6.0F, MapColor.COLOR_LIGHT_GRAY, 0, SoundType.STONE, 0.6F, "glint"),
            new Rock("vittalite", 2.8F, 12.0F, MapColor.TERRACOTTA_PINK, 0, SoundType.STONE),
            new Rock("shinite", 2.4F, 6.0F, MapColor.TERRACOTTA_WHITE, 0, SoundType.STONE),
            new Rock("verdine", 1.8F, 6.0F, MapColor.COLOR_GREEN, 0, SoundType.STONE, 0.8F, "plain"),
            new Rock("ashveil", 1.4F, 5.0F, MapColor.TERRACOTTA_LIGHT_GRAY, 0, SoundType.TUFF),
            new Rock("terracite", 1.2F, 5.0F, MapColor.TERRACOTTA_YELLOW, 0, SoundType.DRIPSTONE_BLOCK, 0.6F, "accreting"));

    /** Special rocks: the full form set like the other rocks; only the raw block has the special behaviour. */
    public static final List<Rock> SPECIALS = List.of(
            new Rock("siphonite", 3.0F, 9.0F, MapColor.TERRACOTTA_BLUE, 0, SoundType.DEEPSLATE),
            new Rock("froth_stone", 0.6F, 2.0F, MapColor.TERRACOTTA_WHITE, 0, SoundType.TUFF, 0.6F, "float"),
            new Rock("natalite", 3.0F, 9.0F, MapColor.COLOR_BLACK, 0, SoundType.DEEPSLATE, 0.6F, "north"),
            new Rock("bitumite", 1.0F, 3.0F, MapColor.COLOR_BLACK, 0, SoundType.TUFF, 0.6F, "pitch"),
            new Rock("lepidite", 1.6F, 5.0F, MapColor.COLOR_PINK, 0, SoundType.STONE, 0.6F, "glint"),
            new Rock("sablite", 1.8F, 6.0F, MapColor.COLOR_BLACK, 0, SoundType.BASALT, 0.6F, "glint"),
            new Rock("fontalite", 1.2F, 5.0F, MapColor.TERRACOTTA_WHITE, 0, SoundType.CALCITE));

    /** Specials that ores show through, like the regular rocks. */
    public static final List<String> ORE_HOST_SPECIALS = List.of("siphonite");

    /** Full block forms of each rock, in creative tab order. */
    public static final List<String> FORMS = List.of("raw", "cobble", "mossy_cobble", "polished", "bricks",
            "cracked_bricks", "mossy_bricks", "tiles", "chiseled", "pillar");
    /** Forms that also come as stairs, slabs and walls. */
    public static final List<String> SHAPED_FORMS = List.of("raw", "cobble", "mossy_cobble", "polished", "bricks");
    public static final List<String> SHAPES = List.of("stairs", "slab", "wall");

    /** The fossil pieces; each places as a small display block. */
    public static final List<String> FOSSILS = List.of("ammonite_fossil", "trilobite_fossil", "fern_fossil", "fish_fossil",
            "crinoid_fossil", "sea_urchin_fossil", "shark_tooth", "amber_insect", "raptor_claw", "mammoth_tusk",
            "nautilus_fossil", "belemnite_fossil", "coral_fossil", "ginkgo_fossil", "sand_dollar_fossil", "dinosaur_egg_fossil");

    /** Rocks that come as pointed dripstone. */
    public static final List<String> DRIPSTONE_ROCKS = List.of("guttalite", "lustrine", "cretite", "terracite", "hearthrock");

    /** Every rock block by id, in creative tab order. */
    public static final Map<String, DeferredBlock<? extends Block>> ROCK_BLOCKS = new LinkedHashMap<>();
    public static final Map<String, DeferredBlock<FossilDisplayBlock>> DISPLAYS = new LinkedHashMap<>();
    public static final List<String> RAW_ROCK_IDS = new ArrayList<>();

    public static String formId(String form, String rock) {
        return switch (form) {
            case "raw" -> rock;
            case "cobble" -> rock + "_cobble";
            case "mossy_cobble" -> "mossy_" + rock + "_cobble";
            case "polished" -> "polished_" + rock;
            case "bricks" -> rock + "_bricks";
            case "cracked_bricks" -> "cracked_" + rock + "_bricks";
            case "mossy_bricks" -> "mossy_" + rock + "_bricks";
            case "tiles" -> rock + "_tiles";
            case "chiseled" -> "chiseled_" + rock;
            case "pillar" -> rock + "_pillar";
            default -> throw new IllegalArgumentException(form);
        };
    }

    /** Building pieces each rock also comes as. */
    public static final List<String> DECOR = List.of("column", "flared_column", "spire", "hex_column", "keystone",
            "large_bricks", "herringbone", "inlay", "grille", "frieze");

    /** Glowing rocks: id, the rock they are cut from, light level. */
    public static final List<String[]> LIT = List.of(
            new String[] {"ember_hearthrock_vent", "hearthrock", "7"},
            new String[] {"lava_lit_cobble", "hearthrock", "9"},
            new String[] {"starfield_sablite", "sablite", "3"},
            new String[] {"bioluminescent_verdine", "verdine", "6"},
            new String[] {"glinting_lepidite_bricks", "lepidite", "2"},
            new String[] {"phosphor_pitchblende", "bitumite", "7"},
            new String[] {"shimmering_shinite", "shinite", "3"});

    /** Signature rock faces from the geology plan: id, the rock whose stats they take, light level. */
    public static final List<String[]> SIGNATURE = List.of(
            new String[] {"ashveil_tafoni", "ashveil", "0"},
            new String[] {"guttalite_flowstone", "guttalite", "0"},
            new String[] {"lustrine_flowstone", "lustrine", "0"},
            new String[] {"smouldering_mirebed", "mirebed", "6"},
            new String[] {"lodestone_natalite", "natalite", "0"},
            new String[] {"rusty_natalite", "natalite", "0"},
            new String[] {"garnet_scintillite", "scintillite", "0"},
            new String[] {"rippled_shinite", "shinite", "0"},
            new String[] {"staurolite_scintillite", "scintillite", "0"},
            new String[] {"pipe_ring_siphonite", "siphonite", "0"});

    /** Signature ids that belong to the motif blocks group. */
    public static final List<String> MOTIFS = List.of("staurolite_scintillite", "pipe_ring_siphonite");

    public static String decorId(String d, String rock) {
        return d.equals("large_bricks") ? "large_" + rock + "_bricks" : rock + "_" + d;
    }

    private static final Map<StackedBlock.Part, net.minecraft.world.phys.shapes.VoxelShape> SPIRE = StackedBlock.shapes(
            new double[][] {{4, 0, 4, 12, 7, 12}, {5, 7, 5, 11, 12, 11}, {7, 12, 7, 9, 16, 9}},
            new double[][] {{1, 0, 1, 15, 10, 15}, {2, 10, 2, 14, 16, 14}},
            new double[][] {{3, 0, 3, 13, 8, 13}, {4, 8, 4, 12, 16, 12}},
            new double[][] {{5, 0, 5, 11, 6, 11}, {6, 6, 6, 10, 11, 10}, {7, 11, 7, 9, 16, 9}});
    private static final Map<StackedBlock.Part, net.minecraft.world.phys.shapes.VoxelShape> FLARED = StackedBlock.shapes(
            new double[][] {{0, 0, 0, 16, 3, 16}, {1, 3, 1, 15, 5, 15}, {3, 5, 3, 13, 11, 13}, {1, 11, 1, 15, 13, 15},
                    {0, 13, 0, 16, 16, 16}},
            new double[][] {{0, 0, 0, 16, 3, 16}, {1, 3, 1, 15, 6, 15}, {3, 6, 3, 13, 16, 13}},
            new double[][] {{3, 0, 3, 13, 16, 13}},
            new double[][] {{3, 0, 3, 13, 10, 13}, {1, 10, 1, 15, 13, 15}, {0, 13, 0, 16, 16, 16}});

    private static Function<BlockBehaviour.Properties, ? extends Block> decorFactory(String d) {
        return switch (d) {
            case "column" -> StackedBlock::new;
            case "flared_column" -> p -> new StackedBlock(FLARED, p);
            case "spire" -> p -> new StackedBlock(SPIRE, p);
            case "hex_column" -> HexColumnBlock::new;
            case "keystone" -> KeystoneBlock::new;
            case "large_bricks" -> LargeBrickBlock::new;
            case "inlay" -> InlayBlock::new;
            case "grille" -> GrilleBlock::new;
            default -> Block::new;
        };
    }

    private static BlockBehaviour.Properties decorProps(String d, Rock r) {
        BlockBehaviour.Properties p = props(r, false);
        return switch (d) {
            case "flared_column", "spire", "hex_column", "grille" -> p.noOcclusion().forceSolidOn();
            default -> p;
        };
    }

    /** The prefix of the stairs, slab and wall ids of a shaped form. */
    public static String shapeBase(String form, String rock) {
        return switch (form) {
            case "bricks" -> rock + "_brick";
            case "tiles" -> rock + "_tile";
            default -> formId(form, rock);
        };
    }

    private static BlockBehaviour.Properties props(Rock r, boolean polished) {
        BlockBehaviour.Properties p = BlockBehaviour.Properties.of().mapColor(r.color())
                .instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops()
                .strength(r.hardness(), r.blast());
        p = p.sound(r.sound());
        if (r.friction() != 0.6F) p = p.friction(r.friction());
        if (polished && r.polishedLight() > 0) {
            int light = r.polishedLight();
            p = p.lightLevel(s -> light);
        }
        return p;
    }

    /** Raw forms tick when their behaviour needs it. */
    private static BlockBehaviour.Properties rawProps(Rock r) {
        BlockBehaviour.Properties p = props(r, false);
        if (r.behaviour().equals("accreting") || r.behaviour().equals("north")) p = p.randomTicks();
        return p;
    }

    private static Function<BlockBehaviour.Properties, ? extends Block> factory(Rock r) {
        return switch (r.behaviour()) {
            case "glint" -> GlintRockBlock::new;
            case "accreting" -> AccretingRockBlock::new;
            case "float" -> FrothStoneBlock::new;
            case "north" -> NataliteBlock::new;
            case "pitch" -> BitumiteBlock::new;
            default -> Block::new;
        };
    }

    static {
        for (Rock r : java.util.stream.Stream.concat(ROCKS.stream(), SPECIALS.stream()).toList()) {
            boolean host = ROCKS.contains(r) || ORE_HOST_SPECIALS.contains(r.name());
            for (String form : FORMS) {
                String id = formId(form, r.name());
                boolean polished = form.equals("polished");
                Function<BlockBehaviour.Properties, ? extends Block> f =
                        form.equals("pillar") ? RotatedPillarBlock::new : form.equals("raw") ? factory(r) : Block::new;
                if (id.equals("polished_shinite") && SaxumConfig.on(Group.GLOWING_ROCKS)) f = p -> new AuroraSeedBlock(() -> get("aurora_shinite"), p);
                boolean raw = form.equals("raw");
                DeferredBlock<? extends Block> base = BLOCKS.registerBlock(id, f, () -> raw ? rawProps(r) : props(r, polished));
                ROCK_BLOCKS.put(id, base);
                if (form.equals("raw") && host) RAW_ROCK_IDS.add(id);
                if (SHAPED_FORMS.contains(form)) {
                    String sb = shapeBase(form, r.name());
                    ROCK_BLOCKS.put(sb + "_stairs", BLOCKS.registerBlock(sb + "_stairs",
                            p -> new StairBlock(base.get().defaultBlockState(), p), () -> props(r, polished)));
                    ROCK_BLOCKS.put(sb + "_slab", BLOCKS.registerBlock(sb + "_slab", SlabBlock::new, () -> props(r, polished)));
                    ROCK_BLOCKS.put(sb + "_wall", BLOCKS.registerBlock(sb + "_wall", WallBlock::new,
                            () -> props(r, polished).forceSolidOn()));
                }
            }
            if (SaxumConfig.on(Group.DECOR_SETS)) for (String d : DECOR) {
                String id = decorId(d, r.name());
                ROCK_BLOCKS.put(id, BLOCKS.registerBlock(id, decorFactory(d), () -> decorProps(d, r)));
            }
        }
        if (SaxumConfig.on(Group.MOSAICS)) ROCK_BLOCKS.put("strata_trim", BLOCKS.registerBlock("strata_trim", Block::new, () -> BlockBehaviour.Properties.of()
                .mapColor(MapColor.TERRACOTTA_ORANGE).instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops()
                .strength(1.5F, 6.0F)));
        if (SaxumConfig.on(Group.GLOWING_ROCKS)) for (String[] l : LIT) {
            Rock r = java.util.stream.Stream.concat(ROCKS.stream(), SPECIALS.stream())
                    .filter(k -> k.name().equals(l[1])).findFirst().orElseThrow();
            int light = Integer.parseInt(l[2]);
            ROCK_BLOCKS.put(l[0], BLOCKS.registerBlock(l[0], Block::new, () -> props(r, false).lightLevel(s -> light)));
        }
        for (String[] l : SIGNATURE) {
            if (!SaxumConfig.on(MOTIFS.contains(l[0]) ? Group.MOTIF_BLOCKS : Group.SIGNATURE_FACES)) continue;
            Rock r = java.util.stream.Stream.concat(ROCKS.stream(), SPECIALS.stream())
                    .filter(k -> k.name().equals(l[1])).findFirst().orElseThrow();
            int light = Integer.parseInt(l[2]);
            ROCK_BLOCKS.put(l[0], BLOCKS.registerBlock(l[0], Block::new,
                    () -> light > 0 ? props(r, false).lightLevel(st -> light) : props(r, false)));
        }
        // Tar from a seep: soft, sticky and slow to wade through, like honey.
        if (SaxumConfig.on(Group.SIGNATURE_FACES)) ROCK_BLOCKS.put("tar_seep", BLOCKS.registerBlock("tar_seep", Block::new, () -> BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_BLACK).strength(0.6F).sound(SoundType.HONEY_BLOCK).speedFactor(0.4F).jumpFactor(0.5F)));
        Rock shinite = ROCKS.stream().filter(k -> k.name().equals("shinite")).findFirst().orElseThrow();
        if (SaxumConfig.on(Group.GLOWING_ROCKS)) ROCK_BLOCKS.put("aurora_shinite", BLOCKS.registerBlock("aurora_shinite", Block::new,
                () -> props(shinite, true).lightLevel(st -> 4)));
        if (SaxumConfig.on(Group.MOSAICS)) ROCK_BLOCKS.put("offcut_mosaic", BLOCKS.registerBlock("offcut_mosaic", p -> new MosaicBlock(2, p), () -> BlockBehaviour.Properties.of()
                .mapColor(MapColor.TERRACOTTA_WHITE).instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops()
                .strength(1.5F, 6.0F)));
        if (SaxumConfig.on(Group.MOSAICS)) ROCK_BLOCKS.put("sun_mosaic", BLOCKS.registerBlock("sun_mosaic", p -> new MosaicBlock(3, p), () -> BlockBehaviour.Properties.of()
                .mapColor(MapColor.TERRACOTTA_ORANGE).instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops()
                .strength(1.5F, 6.0F)));
        if (SaxumConfig.on(Group.MOSAICS)) ROCK_BLOCKS.put("pebble_carpet", BLOCKS.registerBlock("pebble_carpet", PebbleCarpetBlock::new, () -> BlockBehaviour.Properties.of()
                .mapColor(MapColor.STONE).strength(0.3F).sound(SoundType.GRAVEL).pushReaction(PushReaction.DESTROY)));
        if (SaxumConfig.on(Group.LICHEN)) for (String l : new String[] {"ember_lichen", "pulse_lichen"}) {
            ROCK_BLOCKS.put(l, BLOCKS.registerBlock(l, LichenBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_GRAY).replaceable().noCollision().strength(0.2F).sound(SoundType.GLOW_LICHEN)
                    .lightLevel(st -> 7).pushReaction(PushReaction.DESTROY)));
        }
        // Pointed dripstone of the cave rocks. Guttalite drips water and hearthrock drips lava; hearthrock glows faintly.
        if (SaxumConfig.on(Group.DRIPSTONE)) for (String d : DRIPSTONE_ROCKS) {
            Rock r = ROCKS.stream().filter(k -> k.name().equals(d)).findFirst().orElseThrow();
            boolean hot = d.equals("hearthrock");
            SimpleParticleType drip = hot ? ParticleTypes.DRIPPING_DRIPSTONE_LAVA
                    : d.equals("guttalite") ? ParticleTypes.DRIPPING_DRIPSTONE_WATER : null;
            ROCK_BLOCKS.put(d + "_pointed_dripstone", BLOCKS.registerBlock(d + "_pointed_dripstone", p -> new RockDripstoneBlock(drip, p),
                    () -> BlockBehaviour.Properties.of().mapColor(r.color()).forceSolidOn().instrument(NoteBlockInstrument.BASEDRUM)
                            .noOcclusion().sound(SoundType.POINTED_DRIPSTONE).strength(1.5F, 3.0F)
                            .dynamicShape().offsetType(BlockBehaviour.OffsetType.XZ).pushReaction(PushReaction.DESTROY)
                            .isRedstoneConductor((st, l, ps) -> false).lightLevel(st -> hot ? 3 : 0)));
        }
        ROCK_BLOCKS.put("steam_vent",BLOCKS.registerBlock("steam_vent", SteamVentBlock::new, () -> BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_BLACK).instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops()
                .strength(2.5F, 6.0F).sound(SoundType.BASALT)));
        // Ash Fields geyser mouth (0.8.0): erupts every thirty seconds; placed by the geyser formation.
        ROCK_BLOCKS.put("geyser_vent", BLOCKS.registerBlock("geyser_vent", GeyserVentBlock::new, () -> BlockBehaviour.Properties.of()
                .mapColor(MapColor.TERRACOTTA_WHITE).instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops()
                .strength(2.5F, 6.0F).sound(SoundType.CALCITE).randomTicks()));
        if (SaxumConfig.on(Group.CRYSTALS)) ROCK_BLOCKS.put("quartz_cluster", BLOCKS.registerBlock("quartz_cluster", p -> new AmethystClusterBlock(7.0F, 3.0F, p),
                () -> clusterProps(MapColor.QUARTZ)));
        if (SaxumConfig.on(Group.CRYSTALS)) ROCK_BLOCKS.put("calcite_cluster", BLOCKS.registerBlock("calcite_cluster", p -> new AmethystClusterBlock(5.0F, 3.0F, p),
                () -> clusterProps(MapColor.TERRACOTTA_WHITE)));
        if (SaxumConfig.on(Group.CRYSTALS)) ROCK_BLOCKS.put("pyrite_cluster", BLOCKS.registerBlock("pyrite_cluster", p -> new AmethystClusterBlock(8.0F, 1.0F, p),
                () -> clusterProps(MapColor.GOLD)));
        if (SaxumConfig.on(Group.CRYSTALS)) ROCK_BLOCKS.put("olivine_cluster", BLOCKS.registerBlock("olivine_cluster", p -> new AmethystClusterBlock(5.0F, 3.0F, p),
                () -> clusterProps(MapColor.COLOR_LIGHT_GREEN)));
        // Budding crystals: the bud stages and the budding block, grown like amethyst (the cluster is registered above).
        // Each row: crystal, map colour, then height and side inset of the small, medium and large bud shapes.
        // Amethyst-shaped buds use the vanilla sizes; pyrite buds are low cubes.
        if (SaxumConfig.on(Group.CRYSTALS)) for (Object[] c : new Object[][] {
                {"olivine", MapColor.COLOR_LIGHT_GREEN, 3F, 4F, 4F, 3F, 5F, 3F},
                {"calcite", MapColor.TERRACOTTA_WHITE, 3F, 4F, 4F, 3F, 5F, 3F},
                {"quartz", MapColor.QUARTZ, 3F, 4F, 4F, 3F, 5F, 3F},
                {"pyrite", MapColor.GOLD, 3F, 5F, 5F, 4F, 8F, 1F}}) {
            String crystal = (String) c[0];
            MapColor color = (MapColor) c[1];
            float sh = (Float) c[2], so = (Float) c[3], mh = (Float) c[4], mo = (Float) c[5], lh = (Float) c[6], lo = (Float) c[7];
            ROCK_BLOCKS.put("small_" + crystal + "_bud", BLOCKS.registerBlock("small_" + crystal + "_bud",
                    p -> new AmethystClusterBlock(sh, so, p), () -> budProps(color, SoundType.SMALL_AMETHYST_BUD, 1)));
            ROCK_BLOCKS.put("medium_" + crystal + "_bud", BLOCKS.registerBlock("medium_" + crystal + "_bud",
                    p -> new AmethystClusterBlock(mh, mo, p), () -> budProps(color, SoundType.MEDIUM_AMETHYST_BUD, 1)));
            ROCK_BLOCKS.put("large_" + crystal + "_bud", BLOCKS.registerBlock("large_" + crystal + "_bud",
                    p -> new AmethystClusterBlock(lh, lo, p), () -> budProps(color, SoundType.LARGE_AMETHYST_BUD, 2)));
            ROCK_BLOCKS.put("budding_" + crystal, BLOCKS.registerBlock("budding_" + crystal,
                    p -> new BuddingCrystalBlock(crystal, p), () -> crystalProps(color).randomTicks().pushReaction(PushReaction.DESTROY)));
        }
        if (SaxumConfig.on(Group.CRYSTALS)) ROCK_BLOCKS.put("pyrite_block", BLOCKS.registerBlock("pyrite_block", Block::new, () -> crystalProps(MapColor.GOLD)));
        if (SaxumConfig.on(Group.CRYSTALS)) ROCK_BLOCKS.put("olivine_block", BLOCKS.registerBlock("olivine_block", Block::new, () -> crystalProps(MapColor.COLOR_LIGHT_GREEN)));
        // Giant crystals (0.7.0): the crystal block cave spears are built of, the pointed tip on their end, and a gem inlay
        // set in polished Fontalite. No gem item (saxum-tex-070): the blocks drop themselves.
        if (SaxumConfig.on(Group.GIANT_CRYSTALS)) for (Object[] g : new Object[][] {
                {"olivine", MapColor.COLOR_LIGHT_GREEN}, {"garnet", MapColor.COLOR_RED}, {"pyrite", MapColor.GOLD}}) {
            String gem = (String) g[0];
            MapColor color = (MapColor) g[1];
            ROCK_BLOCKS.put(gem + "_crystal", BLOCKS.registerBlock(gem + "_crystal", Block::new,
                    () -> crystalProps(color).lightLevel(st -> 2)));
            ROCK_BLOCKS.put(gem + "_crystal_point", BLOCKS.registerBlock(gem + "_crystal_point",
                    p -> new AmethystClusterBlock(12.0F, 2.0F, p), () -> clusterProps(color).lightLevel(st -> 5)));
            ROCK_BLOCKS.put(gem + "_inlay", BLOCKS.registerBlock(gem + "_inlay", Block::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_WHITE).requiresCorrectToolForDrops().strength(1.2F, 5.0F)
                    .sound(SoundType.CALCITE).instrument(NoteBlockInstrument.BASEDRUM)));
        }
        // Gem lighting (0.7.0, saxum-tex-070c/d/e): crystal lantern, pillar lamp, window lamp, veined crystal, vein bricks,
        // connected stained glass and its pane, per gem including amethyst.
        if (SaxumConfig.on(Group.GEM_LIGHTING)) for (Object[] g : new Object[][] {{"olivine", MapColor.COLOR_LIGHT_GREEN},
                {"garnet", MapColor.COLOR_RED}, {"pyrite", MapColor.GOLD}, {"amethyst", MapColor.COLOR_PURPLE}}) {
            String gem = (String) g[0];
            MapColor color = (MapColor) g[1];
            ROCK_BLOCKS.put(gem + "_lantern", BLOCKS.registerBlock(gem + "_lantern", CrystalLanternBlock::new,
                    () -> BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).forceSolidOn().strength(3.5F)
                            .sound(SoundType.LANTERN).lightLevel(st -> 15).noOcclusion().pushReaction(PushReaction.DESTROY)));
            ROCK_BLOCKS.put(gem + "_pillar_lamp", BLOCKS.registerBlock(gem + "_pillar_lamp", RotatedPillarBlock::new,
                    () -> lampProps(color, 15)));
            ROCK_BLOCKS.put(gem + "_window_lamp", BLOCKS.registerBlock(gem + "_window_lamp", Block::new,
                    () -> lampProps(color, 13)));
            ROCK_BLOCKS.put(gem + "_veined_crystal", BLOCKS.registerBlock(gem + "_veined_crystal", Block::new,
                    () -> crystalProps(color).lightLevel(st -> 11)));
            ROCK_BLOCKS.put(gem + "_vein_bricks", BLOCKS.registerBlock(gem + "_vein_bricks", Block::new,
                    () -> crystalProps(color).lightLevel(st -> 9)));
            ROCK_BLOCKS.put(gem + "_stained_glass", BLOCKS.registerBlock(gem + "_stained_glass", ConnectedGlassBlock::new,
                    () -> glassProps(color)));
            ROCK_BLOCKS.put(gem + "_stained_glass_pane", BLOCKS.registerBlock(gem + "_stained_glass_pane", IronBarsBlock::new,
                    () -> glassProps(color)));
            // gold chandelier and wall sconce holding the gem's crystals (0.8.0)
            ROCK_BLOCKS.put(gem + "_chandelier", BLOCKS.registerBlock(gem + "_chandelier", GemChandelierBlock::new,
                    () -> fixtureProps()));
            ROCK_BLOCKS.put(gem + "_sconce", BLOCKS.registerBlock(gem + "_sconce", GemSconceBlock::new,
                    () -> fixtureProps()));
        }
        ROCK_BLOCKS.put("pitchblende", BLOCKS.registerBlock("pitchblende", Block::new, () -> BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_BLACK).requiresCorrectToolForDrops().strength(4.0F, 6.0F).sound(SoundType.DEEPSLATE)
                .instrument(NoteBlockInstrument.BASEDRUM)));
        ROCK_BLOCKS.put("uranium_glass", BLOCKS.registerBlock("uranium_glass", TransparentBlock::new, () -> BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_LIGHT_GREEN).requiresCorrectToolForDrops().strength(1.0F, 3.0F).sound(SoundType.GLASS)
                .noOcclusion().isValidSpawn((st, l, ps, t) -> false).isRedstoneConductor((st, l, ps) -> false)
                .isSuffocating((st, l, ps) -> false).isViewBlocking((st, l, ps) -> false)));
        for (String f : FOSSILS) {
            DISPLAYS.put(f, BLOCKS.registerBlock(f, FossilDisplayBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_WHITE).strength(0.3F).noOcclusion().sound(SoundType.BONE_BLOCK)
                    .pushReaction(PushReaction.DESTROY)));
        }
    }

    public static final DeferredBlock<FossilBlock> GUTTALITE_FOSSIL = BLOCKS.registerBlock("guttalite_fossil",
            p -> new FossilBlock(ROCK_BLOCKS.get("guttalite").get(), SoundEvents.BRUSH_GRAVEL, SoundEvents.BRUSH_GRAVEL_COMPLETED, p),
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.SAND).instrument(NoteBlockInstrument.BASEDRUM)
                    .strength(0.8F, 4.0F).sound(SoundType.STONE).pushReaction(PushReaction.DESTROY));

    private static BlockBehaviour.Properties clusterProps(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).forceSolidOn().noOcclusion().strength(1.5F)
                .sound(SoundType.AMETHYST_CLUSTER).lightLevel(s -> 3).pushReaction(PushReaction.DESTROY);
    }

    private static BlockBehaviour.Properties budProps(MapColor color, SoundType sound, int light) {
        return BlockBehaviour.Properties.of().mapColor(color).forceSolidOn().noOcclusion().strength(1.5F)
                .sound(sound).lightLevel(s -> light).pushReaction(PushReaction.DESTROY);
    }

    private static BlockBehaviour.Properties glassProps(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(0.3F).sound(SoundType.GLASS).lightLevel(st -> 10)
                .noOcclusion().instrument(NoteBlockInstrument.HAT).isValidSpawn((st, l, ps, t) -> false)
                .isRedstoneConductor((st, l, ps) -> false).isSuffocating((st, l, ps) -> false)
                .isViewBlocking((st, l, ps) -> false);
    }

    /** Gold chandeliers and sconces: hang like lanterns, full light, drop when their support goes. */
    private static BlockBehaviour.Properties fixtureProps() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(3.5F).sound(SoundType.LANTERN)
                .lightLevel(st -> 15).noOcclusion().pushReaction(PushReaction.DESTROY);
    }

    private static BlockBehaviour.Properties lampProps(MapColor color, int light) {
        return BlockBehaviour.Properties.of().mapColor(color).requiresCorrectToolForDrops().strength(1.5F, 6.0F)
                .sound(SoundType.CALCITE).lightLevel(st -> light).instrument(NoteBlockInstrument.BASEDRUM);
    }

    private static BlockBehaviour.Properties crystalProps(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).requiresCorrectToolForDrops().strength(1.5F, 6.0F)
                .sound(SoundType.AMETHYST);
    }

    public static Block get(String id) {
        return ROCK_BLOCKS.get(id).get();
    }

    private SaxumBlocks() {}
}
