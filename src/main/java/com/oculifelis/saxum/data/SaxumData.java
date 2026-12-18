package com.oculifelis.saxum.data;

import com.mojang.serialization.Codec;
import com.oculifelis.saxum.Saxum;
import com.oculifelis.saxum.world.BandSampler;
import com.oculifelis.saxum.world.ProvinceMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Consumer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;

/**
 * The datapack tables: rocks, traits, provinces, fossil sets and world settings, each from its own folder under
 * {@code data/<namespace>/saxum/}. Lookups built from them are rebuilt on first use after a reload.
 */
public final class SaxumData {
    public static final Identifier POROUS = Saxum.id("porous");
    public static final Identifier CLEAVING = Saxum.id("cleaving");
    public static final Identifier HEAT_HOLDING = Saxum.id("heat_holding");
    public static final Identifier CRUMBLING = Saxum.id("crumbling");
    public static final Identifier ACCRETING = Saxum.id("accreting");
    public static final Identifier FLUXING = Saxum.id("fluxing");

    private static volatile Map<Identifier, RockDef> rocks = Map.of();
    private static volatile Map<Identifier, TraitDef> traits = Map.of();
    private static volatile Map<Identifier, ProvinceDef> provinces = Map.of();
    private static volatile Map<Identifier, FossilSetDef> fossilSets = Map.of();
    private static volatile Map<Identifier, ProvinceOresDef> provinceOres = Map.of();
    private static volatile Map<Identifier, FindsDef> finds = Map.of();
    private static volatile WorldSettings settings = WorldSettings.DEFAULT;
    private static volatile Derived derived;
    private record CachedProvinceMap(long seed, Derived derived, ProvinceMap map) {}
    private static volatile CachedProvinceMap cachedMap;

    /** Lookups built from the tables. Band rock indices point into {@code bandRocks}. */
    public record Derived(Map<Block, Identifier> rockOfBlock, Map<Block, Set<Identifier>> traitsOfBlock,
                          List<Identifier> provinceIds, List<ProvinceDef> provinceList,
                          List<BlockState> bandRocks, List<List<BandSampler.Band>> bands, int[] weights) {}

    private SaxumData() {}

    public static void onReload(AddServerReloadListenersEvent event) {
        event.addListener(Saxum.id("rocks"), new Listener<>(RockDef.CODEC, "saxum/rocks", m -> rocks = m));
        event.addListener(Saxum.id("traits"), new Listener<>(TraitDef.CODEC, "saxum/traits", m -> traits = m));
        event.addListener(Saxum.id("provinces"), new Listener<>(ProvinceDef.CODEC, "saxum/provinces", m -> provinces = m));
        event.addListener(Saxum.id("fossil_sets"), new Listener<>(FossilSetDef.CODEC, "saxum/fossil_sets", m -> fossilSets = m));
        event.addListener(Saxum.id("province_ores"), new Listener<>(ProvinceOresDef.CODEC, "saxum/province_ores",
                m -> provinceOres = m));
        event.addListener(Saxum.id("finds"), new Listener<>(FindsDef.CODEC, "saxum/finds", m -> finds = m));
        event.addListener(Saxum.id("world"), new Listener<>(WorldSettings.CODEC, "saxum/world",
                m -> settings = m.getOrDefault(Saxum.id("settings"), WorldSettings.DEFAULT)));
    }

    static final class Listener<T> extends SimpleJsonResourceReloadListener<T> {
        private final Consumer<Map<Identifier, T>> sink;
        private final String folder;

        Listener(Codec<T> codec, String folder, Consumer<Map<Identifier, T>> sink) {
            super(codec, FileToIdConverter.json(folder));
            this.sink = sink;
            this.folder = folder;
        }

        @Override
        protected void apply(Map<Identifier, T> map, ResourceManager manager, ProfilerFiller profiler) {
            synchronized (SaxumData.class) {
                sink.accept(Collections.unmodifiableMap(new TreeMap<>(map)));
                derived = null;
            }
            Saxum.LOG.info("Loaded {} entries from {}", map.size(), folder);
        }
    }

    public static Map<Identifier, RockDef> rocks() {
        return rocks;
    }

    public static Map<Identifier, TraitDef> traits() {
        return traits;
    }

    public static Map<Identifier, ProvinceDef> provinces() {
        return provinces;
    }

    public static Map<Identifier, FossilSetDef> fossilSets() {
        return fossilSets;
    }

    public static Map<Identifier, ProvinceOresDef> provinceOres() {
        return provinceOres;
    }

    /** Every province ore table for a province, in id order. */
    public static List<ProvinceOresDef> oresFor(Identifier province) {
        List<ProvinceOresDef> out = new ArrayList<>();
        for (ProvinceOresDef o : provinceOres.values()) {
            if (o.province().equals(province)) out.add(o);
        }
        return out;
    }

    public static Map<Identifier, FindsDef> finds() {
        return finds;
    }

    /** The finds table for a rock, if any; the first by id wins when several name the same rock. */
    public static Optional<FindsDef> findsFor(Identifier rock) {
        for (FindsDef f : finds.values()) {
            if (f.rock().equals(rock)) return Optional.of(f);
        }
        return Optional.empty();
    }

    public static WorldSettings settings() {
        return settings;
    }

    public static Derived derived() {
        Derived d = derived;
        if (d == null) {
            synchronized (SaxumData.class) {
                d = derived;
                if (d == null) {
                    d = build();
                    derived = d;
                }
            }
        }
        return d;
    }

    private static Block block(Identifier id) {
        return BuiltInRegistries.BLOCK.getOptional(id).filter(b -> b != Blocks.AIR).orElse(null);
    }

    private static Derived build() {
        Map<Block, Identifier> rockOf = new HashMap<>();
        Map<Block, Set<Identifier>> traitsOf = new HashMap<>();
        for (Map.Entry<Identifier, RockDef> e : new TreeMap<>(rocks).entrySet()) {
            for (Identifier bid : e.getValue().blocks()) {
                Block b = block(bid);
                if (b == null) continue;
                rockOf.putIfAbsent(b, e.getKey());
                traitsOf.computeIfAbsent(b, k -> new HashSet<>()).addAll(e.getValue().traits());
            }
        }
        List<Identifier> ids = new ArrayList<>();
        List<ProvinceDef> list = new ArrayList<>();
        List<BlockState> bandRocks = new ArrayList<>();
        Map<Block, Integer> rockIndex = new HashMap<>();
        List<List<BandSampler.Band>> bands = new ArrayList<>();
        for (Map.Entry<Identifier, ProvinceDef> e : new TreeMap<>(provinces).entrySet()) {
            ids.add(e.getKey());
            list.add(e.getValue());
            List<BandSampler.Band> bl = new ArrayList<>();
            for (BandDef b : e.getValue().bands()) {
                Block blk = block(b.block());
                if (blk == null) continue;
                Integer idx = rockIndex.get(blk);
                if (idx == null) {
                    bandRocks.add(blk.defaultBlockState());
                    idx = bandRocks.size() - 1;
                    rockIndex.put(blk, idx);
                }
                bl.add(new BandSampler.Band(idx, b.minY(), b.maxY(), b.wave(), b.foldAmplitude(), b.foldWavelength()));
            }
            bands.add(List.copyOf(bl));
        }
        int[] weights = list.stream().mapToInt(ProvinceDef::weight).toArray();
        return new Derived(Map.copyOf(rockOf), Map.copyOf(traitsOf), List.copyOf(ids), List.copyOf(list),
                List.copyOf(bandRocks), List.copyOf(bands), weights);
    }

    /** The province map for a world seed, or null when no provinces are loaded. */
    public static ProvinceMap map(long seed) {
        Derived d = derived();
        if (d.weights().length == 0) return null;
        CachedProvinceMap cached = cachedMap;
        if (cached == null || cached.derived() != d || cached.seed() != seed) {
            WorldSettings s = settings;
            cached = new CachedProvinceMap(seed, d, new ProvinceMap(seed, s.cellSize(), s.border(), s.warp(), d.weights()));
            cachedMap = cached;
        }
        return cached.map();
    }

    public static Optional<Identifier> rockOf(Block block) {
        return Optional.ofNullable(derived().rockOfBlock().get(block));
    }

    public static boolean hasTrait(Block block, Identifier trait) {
        Set<Identifier> t = derived().traitsOfBlock().get(block);
        return t != null && t.contains(trait);
    }

    /** The trait's value when the block has it, else 0. */
    public static double trait(Block block, Identifier trait) {
        return hasTrait(block, trait) ? traitValue(trait) : 0.0;
    }

    public static double traitValue(Identifier trait) {
        TraitDef t = traits.get(trait);
        return t == null ? 0.0 : t.value();
    }
}
