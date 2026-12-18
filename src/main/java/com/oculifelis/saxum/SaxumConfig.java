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
 * {@code saxum:enabled} data condition. A worldgen group that is off registers none of its feature types and removes
 * its configured and placed features the same way. A compat group that is off loads none of that compat code or data.
 * Changes take effect on the next game start.
 */
public final class SaxumConfig {
    public enum Group implements StringRepresentable {
        DECOR_SETS("blocks", "Columns, spires, hex columns, keystones, large bricks, herringbone, inlays, grilles and friezes of every rock"),
        MOTIF_BLOCKS("blocks", "Motif blocks cut at the stonecutter (Staurolite Scintillite, Pipe Ring Siphonite)"),
        GLOWING_ROCKS("blocks", "Glowing rocks (ember vents, lava-lit cobble, starfield sablite, bioluminescent verdine and the rest) and Aurora Shinite"),
        SIGNATURE_FACES("blocks", "Signature rock faces (tafoni, flowstone, smouldering mirebed, lodestone, garnet schist, ripples) and tar seeps"),
        LICHEN("blocks", "Ember and pulse lichen"),
        DRIPSTONE("blocks", "Pointed dripstone of the cave rocks and its cave generation"),
        CRYSTALS("blocks", "Budding crystals, buds, clusters and crystal blocks, with the geodes and crystal caves made of them"),
        GIANT_CRYSTALS("blocks", "Giant olivine, garnet and pyrite crystals, crystal points and gem inlays"),
        GEM_LIGHTING("blocks", "Crystal lanterns, pillar lamps, window lamps, chandeliers, sconces, veined crystal, vein bricks and stained glass"),
        MOSAICS("blocks", "Mosaics, strata trim and pebble carpet"),
        LANDFORMS("worldgen", "Sinkholes, dolines, limestone pavement, scree fans, spring cones, spring towers, exfoliation domes, lava tubes, natural arches, glacial erratics, sea stacks and Sablite spires"),
        SIGNATURE_FORMATIONS("worldgen", "Signature formations of each province (hoodoos, curtains, terraces, rafts, seams and the rest)"),
        GEODES("worldgen", "Province geodes and crystal vaults"),
        CRYSTAL_SPEARS("worldgen", "Giant crystal spears in caves"),
        OUTCROPS("worldgen", "Rock pockets, outcrops, tors, stacks, vents and hot springs"),
        URANIUM("worldgen", "Pitchblende and uranium glass generation"),
        LODES("worldgen", "Ore lodes: long ore veins through each province's rock, wrapped in a gangue rock"),
        BOULDERS("worldgen", "Surface boulders"),
        METALLURGY("compat", "Metallurgy veins in the provinces, bronze, brass and steel prospecting hammers, and rock boosts to Metallurgy machines. Only used when Metallurgy is installed");

        public static final Codec<Group> CODEC = StringRepresentable.fromEnum(Group::values);
        public final boolean blocks;
        /** The config section the switch sits in: blocks, worldgen or compat. */
        public final String section;
        final String what;

        Group(String section, String what) {
            this.section = section;
            this.blocks = section.equals("blocks");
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
        section(b, "blocks", "Block groups. Off: the blocks and items are not registered, and their recipes, loot and generation are removed.");
        section(b, "worldgen", "World generation groups. Off: these features are not registered and no longer generate in new chunks.");
        section(b, "compat", "Compat with other mods. Off: that compat code, items and data are not loaded.");
        SPEC = b.build();
    }

    private static void section(ModConfigSpec.Builder b, String name, String comment) {
        b.comment(comment).push(name);
        for (Group g : Group.values()) if (g.section.equals(name)) VALUES.put(g, b.comment(g.what).define(g.getSerializedName(), true));
        b.pop();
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
