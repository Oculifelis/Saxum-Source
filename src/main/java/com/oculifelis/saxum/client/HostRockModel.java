package com.oculifelis.saxum.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.oculifelis.saxum.Saxum;
import com.oculifelis.saxum.registry.SaxumBlocks;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.DynamicBlockStateModel;

/**
 * Ores next to a Saxum rock draw that rock with the ore's overlay on top, so they look like they sit in it. Away from
 * Saxum rock the ore draws as normal. Ores listed in {@code assets/saxum/overlay_skip.json} are left alone.
 */
public final class HostRockModel implements DynamicBlockStateModel {
    private static final Direction[] ORDER = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST,
            Direction.DOWN, Direction.UP};

    private final BlockStateModel original;
    private final Map<Block, BlockStateModel> hosts;
    private final Part overlay;

    HostRockModel(BlockStateModel original, Map<Block, BlockStateModel> hosts, Part overlay) {
        this.original = original;
        this.hosts = hosts;
        this.overlay = overlay;
    }

    public static void onModifyBakingResult(ModelEvent.ModifyBakingResult event) {
        Map<BlockState, BlockStateModel> models = event.getBakingResult().blockStateModels();
        Map<Block, BlockStateModel> hosts = new HashMap<>();
        for (String id : SaxumBlocks.RAW_ROCK_IDS) {
            Block b = SaxumBlocks.get(id);
            BlockStateModel m = models.get(b.defaultBlockState());
            if (m != null) hosts.put(b, m);
        }
        if (hosts.isEmpty()) return;
        Set<Identifier> skip = readSkip();
        Function<Identifier, TextureAtlasSprite> sprites = event.getTextureGetter();
        int wrapped = 0;
        for (Map.Entry<BlockState, BlockStateModel> e : models.entrySet()) {
            Identifier id = BuiltInRegistries.BLOCK.getKey(e.getKey().getBlock());
            if (!OreOverlaySource.isStoneOre(id.getPath()) || skip.contains(id) || id.getNamespace().equals(Saxum.MODID)) continue;
            Part overlay = overlayFor(e.getValue(), sprites);
            if (overlay == null) continue;
            e.setValue(new HostRockModel(e.getValue(), hosts, overlay));
            wrapped++;
        }
        Saxum.LOG.info("Host rock ore models: {}", wrapped);
    }

    private static Set<Identifier> readSkip() {
        Set<Identifier> out = new HashSet<>();
        try {
            var res = Minecraft.getInstance().getResourceManager().getResource(Saxum.id("overlay_skip.json"));
            if (res.isPresent()) {
                try (Reader r = res.get().openAsReader()) {
                    JsonElement json = JsonParser.parseReader(r);
                    for (JsonElement el : json.getAsJsonObject().getAsJsonArray("blocks")) {
                        out.add(Identifier.parse(el.getAsString()));
                    }
                }
            }
        } catch (Exception ex) {
            Saxum.LOG.warn("Could not read overlay_skip.json: {}", ex.toString());
        }
        return out;
    }

    /** The original ore's quads moved onto the overlay sprite, or null when there is no overlay for it. */
    static Part overlayFor(BlockStateModel ore, Function<Identifier, TextureAtlasSprite> sprites) {
        List<BlockStateModelPart> parts = new ArrayList<>();
        ore.collectParts(RandomSource.create(0L), parts);
        if (parts.isEmpty()) return null;
        @SuppressWarnings("unchecked")
        List<BakedQuad>[] faces = new List[6];
        TextureAtlasSprite first = null;
        for (Direction d : Direction.values()) {
            List<BakedQuad> list = new ArrayList<>();
            for (BlockStateModelPart p : parts) {
                for (BakedQuad q : p.getQuads(d)) {
                    TextureAtlasSprite from = q.materialInfo().sprite();
                    Identifier oid = OreOverlaySource.overlayId(from.contents().name());
                    TextureAtlasSprite to = sprites.apply(oid);
                    if (to == null || !to.contents().name().equals(oid)) return null;
                    if (first == null) first = to;
                    list.add(remap(q, from, to));
                }
            }
            faces[d.get3DDataValue()] = List.copyOf(list);
        }
        if (first == null) return null;
        return new Part(faces, new Material.Baked(first, false));
    }

    static BakedQuad remap(BakedQuad q, TextureAtlasSprite from, TextureAtlasSprite to) {
        BakedQuad.MaterialInfo mi = q.materialInfo();
        BakedQuad.MaterialInfo info = new BakedQuad.MaterialInfo(to, ChunkSectionLayer.CUTOUT, Sheets.cutoutBlockItemSheet(),
                mi.tintIndex(), mi.shade(), mi.lightEmission(), mi.ambientOcclusion());
        return new BakedQuad(q.position0(), q.position1(), q.position2(), q.position3(),
                uv(q.packedUV0(), from, to), uv(q.packedUV1(), from, to), uv(q.packedUV2(), from, to), uv(q.packedUV3(), from, to),
                q.direction(), info, q.bakedNormals(), q.bakedColors());
    }

    private static long uv(long packed, TextureAtlasSprite from, TextureAtlasSprite to) {
        float u = (UVPair.unpackU(packed) - from.getU0()) / (from.getU1() - from.getU0());
        float v = (UVPair.unpackV(packed) - from.getV0()) / (from.getV1() - from.getV0());
        return UVPair.pack(to.getU(u), to.getV(v));
    }

    @Override
    public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random,
                             List<BlockStateModelPart> parts) {
        for (Direction d : ORDER) {
            BlockState n = level.getBlockState(pos.relative(d));
            BlockStateModel host = hosts.get(n.getBlock());
            if (host != null) {
                host.collectParts(level, pos, n.getBlock().defaultBlockState(), random, parts);
                parts.add(overlay);
                return;
            }
        }
        original.collectParts(level, pos, state, random, parts);
    }

    @Override
    @SuppressWarnings("deprecation")
    public Material.Baked particleMaterial() {
        return original.particleMaterial();
    }

    @Override
    @SuppressWarnings("deprecation")
    public int materialFlags() {
        return original.materialFlags();
    }

    record Part(List<BakedQuad>[] faces, Material.Baked particle) implements BlockStateModelPart {
        @Override
        public List<BakedQuad> getQuads(Direction side) {
            return side == null ? List.of() : faces[side.get3DDataValue()];
        }

        @Override
        public boolean useAmbientOcclusion() {
            return true;
        }

        @Override
        public Material.Baked particleMaterial() {
            return particle;
        }

        @Override
        public int materialFlags() {
            return 0;
        }
    }
}
