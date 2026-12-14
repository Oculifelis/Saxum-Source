package com.oculifelis.saxum;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.util.StringRepresentable;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Saxum's on/off switches, in {@code config/saxum-common.toml}. The file loads before registration, so a block group
 * that is off registers no blocks or items, and its recipes, loot, tag entries and worldgen drop out through the
 * {@code saxum:enabled} data condition. A worldgen group that is off removes its placed features the same way.
 * Changes take effect on the next game start.
 */
public final class SaxumConfig {
    public enum Group implements StringRepresentable {
        DECOR_SETS(true, "Columns, spires, hex columns, keystones, large bricks, herringbone, inlays, grilles and friezes of every rock"),
        MOTIF_BLOCKS(true, "Motif blocks cut at the stonecutter (Staurolite Scintillite, Pipe Ring Siphonite)"),
        GLOWING_ROCKS(true, "Glowing rocks (ember vents, lava-lit cobble, starfield sablite, bioluminescent verdine and the rest) and Aurora Shinite"),
        SIGNATURE_FACES(true, "Signature rock faces (tafoni, flowstone, smouldering mirebed, lodestone, garnet schist, ripples) and tar seeps"),
        LICHEN(true, "Ember and pulse lichen"),
        DRIPSTONE(true, "Pointed dripstone of the cave rocks and its cave generation"),
        CRYSTALS(true, "Budding crystals, buds, clusters and crystal blocks, with the geodes and crystal caves made of them"),
        GIANT_CRYSTALS(true, "Giant olivine, garnet and pyrite crystals, crystal points and gem inlays"),
        GEM_LIGHTING(true, "Crystal lanterns, pillar lamps, window lamps, chandeliers, sconces, veined crystal, vein bricks and stained glass"),
        MOSAICS(true, "Mosaics, strata trim and pebble carpet"),
        LANDFORMS(false, "Sinkholes, limestone pavement, scree fans, spring cones, spring towers, exfoliation domes and lava tubes"),
        SIGNATURE_FORMATIONS(false, "Signature formations of each province (hoodoos, curtains, terraces, rafts, seams and the rest)"),
        GEODES(false, "Province geodes and crystal vaults"),
        CRYSTAL_SPEARS(false, "Giant crystal spears in caves"),
        OUTCROPS(false, "Rock pockets, outcrops, tors, stacks, vents and hot springs"),
        URANIUM(false, "Pitchblende and uranium glass generation"),
        BOULDERS(false, "Surface boulders");

        public static final Codec<Group> CODEC = StringRepresentable.fromEnum(Group::values);
        public final boolean blocks;
        final String what;

        Group(boolean blocks, String what) {
            this.blocks = blocks;
            this.what = what;
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private static final Map<Group, ModConfigSpec.BooleanValue> VALUES = new EnumMap<>(Group.class);
    static final ModConfigSpec SPEC;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.comment("Block groups. Off: the blocks and items are not registered, and their recipes, loot and generation are removed.").push("blocks");
        for (Group g : Group.values()) if (g.blocks) VALUES.put(g, b.comment(g.what).define(g.getSerializedName(), true));
        b.pop();
        b.comment("World generation groups. Off: these features no longer generate in new chunks.").push("worldgen");
        for (Group g : Group.values()) if (!g.blocks) VALUES.put(g, b.comment(g.what).define(g.getSerializedName(), true));
        b.pop();
        SPEC = b.build();
    }

    public static boolean on(Group g) {
        ModConfigSpec.BooleanValue v = VALUES.get(g);
        return !SPEC.isLoaded() ? v.getDefault() : v.getAsBoolean();
    }

    public static final DeferredRegister<MapCodec<? extends ICondition>> CONDITIONS =
            DeferredRegister.create(NeoForgeRegistries.Keys.CONDITION_CODECS, Saxum.MODID);

    /** {@code {"type": "saxum:enabled", "group": "decor_sets"}}: true while that group is on. */
    public record Enabled(Group group) implements ICondition {
        public static final MapCodec<Enabled> CODEC = Group.CODEC.fieldOf("group").xmap(Enabled::new, Enabled::group);

        @Override
        public boolean test(IContext context) {
            return on(group);
        }

        @Override
        public MapCodec<? extends ICondition> codec() {
            return CODEC;
        }
    }

    static {
        CONDITIONS.register("enabled", () -> Enabled.CODEC);
    }

    /** Loads the file before anything registers; call first in the mod constructor. */
    static void register(IEventBus bus, ModContainer container) {
        container.registerConfig(ModConfig.Type.STARTUP, SPEC, "saxum-common.toml");
        CONDITIONS.register(bus);
    }

    private SaxumConfig() {}
}
