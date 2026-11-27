package com.oculifelis.saxum.registry;

import com.oculifelis.saxum.Saxum;
import com.oculifelis.saxum.block.FossilBlock;
import com.oculifelis.saxum.block.FossilDisplayBlock;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class SaxumBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Saxum.MODID);

    /** A rock. {@code polishedLight} is the light level of its polished shapes. */
    public record Rock(String name, float hardness, float blast, MapColor color, int polishedLight) {}

    public static final List<Rock> ROCKS = List.of(
            new Rock("seepstone", 1.0F, 4.0F, MapColor.SAND, 0),
            new Rock("shearslate", 1.8F, 6.0F, MapColor.COLOR_GRAY, 0),
            new Rock("lustrine", 2.2F, 6.0F, MapColor.QUARTZ, 1),
            new Rock("hearthrock", 3.5F, 9.0F, MapColor.COLOR_BLACK, 0));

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
        if (r.name().equals("shearslate")) p = p.sound(SoundType.DEEPSLATE_TILES);
        else if (r.name().equals("hearthrock")) p = p.sound(SoundType.DEEPSLATE);
        else p = p.sound(SoundType.STONE);
        if (polished && r.polishedLight() > 0) {
            int light = r.polishedLight();
            p = p.lightLevel(s -> light);
        }
        return p;
    }

    static {
        for (Rock r : ROCKS) {
            for (String form : FORMS) {
                String id = formId(form, r.name());
                boolean polished = form.equals("polished");
                Function<BlockBehaviour.Properties, ? extends Block> f =
                        form.equals("pillar") ? RotatedPillarBlock::new : Block::new;
                DeferredBlock<? extends Block> base = BLOCKS.registerBlock(id, f, () -> props(r, polished));
                ROCK_BLOCKS.put(id, base);
                if (form.equals("raw")) RAW_ROCK_IDS.add(id);
                if (SHAPED_FORMS.contains(form)) {
                    String sb = shapeBase(form, r.name());
                    ROCK_BLOCKS.put(sb + "_stairs", BLOCKS.registerBlock(sb + "_stairs",
                            p -> new StairBlock(base.get().defaultBlockState(), p), () -> props(r, polished)));
                    ROCK_BLOCKS.put(sb + "_slab", BLOCKS.registerBlock(sb + "_slab", SlabBlock::new, () -> props(r, polished)));
                    ROCK_BLOCKS.put(sb + "_wall", BLOCKS.registerBlock(sb + "_wall", WallBlock::new,
                            () -> props(r, polished).forceSolidOn()));
                }
            }
        }
        for (String f : FOSSILS) {
            DISPLAYS.put(f, BLOCKS.registerBlock(f, FossilDisplayBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_WHITE).strength(0.3F).noOcclusion().sound(SoundType.BONE_BLOCK)
                    .pushReaction(PushReaction.DESTROY)));
        }
    }

    public static final DeferredBlock<FossilBlock> SEEPSTONE_FOSSIL = BLOCKS.registerBlock("seepstone_fossil",
            p -> new FossilBlock(ROCK_BLOCKS.get("seepstone").get(), SoundEvents.BRUSH_GRAVEL, SoundEvents.BRUSH_GRAVEL_COMPLETED, p),
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.SAND).instrument(NoteBlockInstrument.BASEDRUM)
                    .strength(0.8F, 4.0F).sound(SoundType.STONE).pushReaction(PushReaction.DESTROY));

    public static Block get(String id) {
        return ROCK_BLOCKS.get(id).get();
    }

    private SaxumBlocks() {}
}
