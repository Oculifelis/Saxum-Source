package com.oculifelis.saxum.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.IntProviders;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/**
 * A tapering stack of rock on dry ground: chalk stacks, slate tors, marble outcrops, basalt columns. The placement
 * picks the column and this feature finds the surface itself.
 */
public class SpireFeature extends Feature<SpireFeature.Config> {
    public record Config(BlockStateProvider block, IntProvider height, IntProvider radius, float taper,
            Optional<BlockStateProvider> cap, Optional<BlockStateProvider> halo, int haloRadius, Optional<BlockStateProvider> scar) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockStateProvider.CODEC.fieldOf("block").forGetter(Config::block),
                IntProviders.codec(1, 48).fieldOf("height").forGetter(Config::height),
                IntProviders.codec(0, 4).fieldOf("radius").forGetter(Config::radius),
                Codec.floatRange(0.0F, 1.0F).optionalFieldOf("taper", 0.8F).forGetter(Config::taper),
                BlockStateProvider.CODEC.optionalFieldOf("cap").forGetter(Config::cap),
                BlockStateProvider.CODEC.optionalFieldOf("halo").forGetter(Config::halo),
                Codec.intRange(0, 8).optionalFieldOf("halo_radius", 0).forGetter(Config::haloRadius),
                BlockStateProvider.CODEC.optionalFieldOf("scar").forGetter(Config::scar)).apply(i, Config::new));
    }

    public SpireFeature(Codec<Config> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource random = ctx.random();
        Config c = ctx.config();
        BlockPos o = ctx.origin();
        int ground = SaxumWorld.height(level, Heightmap.Types.OCEAN_FLOOR_WG, o.getX(), o.getZ());
        if (ground != SaxumWorld.height(level, Heightmap.Types.WORLD_SURFACE_WG, o.getX(), o.getZ())) return false;
        BlockState below = level.getBlockState(new BlockPos(o.getX(), ground - 1, o.getZ()));
        if (!below.isSolidRender()) return false;
        int height = c.height().sample(random);
        int radius = c.radius().sample(random);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dy = -2; dy < height; dy++) {
            float t = dy <= 0 ? 0 : (float) dy / height;
            float r = radius * (1.0F - t * c.taper()) + 0.35F;
            int ri = (int) Math.ceil(r);
            for (int dx = -ri; dx <= ri; dx++) {
                for (int dz = -ri; dz <= ri; dz++) {
                    if (dx * dx + dz * dz > r * r) continue;
                    if (dy == height - 1 && (dx != 0 || dz != 0) && random.nextBoolean()) continue;
                    m.set(o.getX() + dx, ground + dy, o.getZ() + dz);
                    BlockState here = level.getBlockState(m);
                    if (here.hasBlockEntity() || !here.getFluidState().isEmpty()) continue;
                    if (dy < 0 ? here.isAir() : !here.canBeReplaced()) continue;
                    level.setBlock(m, c.block().getState(level, random, m), 2);
                }
            }
        }
        // A hoodoo's caprock: a wider slab of harder rock on the thin top.
        if (c.cap().isPresent()) {
            float cr = Math.max(1.5F, radius * (1.0F - c.taper()) + 1.4F);
            int ci = (int) Math.ceil(cr);
            for (int dy = 0; dy < 2; dy++) {
                float rr = dy == 0 ? cr : cr - 1.0F;
                for (int dx = -ci; dx <= ci; dx++) {
                    for (int dz = -ci; dz <= ci; dz++) {
                        if (dx * dx + dz * dz > rr * rr) continue;
                        m.set(o.getX() + dx, ground + height + dy, o.getZ() + dz);
                        if (level.isOutsideBuildHeight(m) || !level.getBlockState(m).canBeReplaced()) continue;
                        if (!level.getBlockState(m).getFluidState().isEmpty()) continue;
                        level.setBlock(m, c.cap().get().getState(level, random, m), 2);
                    }
                }
            }
        }
        // A stained halo in the ground around the foot, thinning outward.
        if (c.halo().isPresent() && c.haloRadius() > 0) {
            int hr = c.haloRadius();
            for (int dx = -hr; dx <= hr; dx++) {
                for (int dz = -hr; dz <= hr; dz++) {
                    float d = (float) Math.sqrt(dx * dx + dz * dz);
                    if (d > hr || random.nextFloat() > 1.0F - d / hr * 0.7F) continue;
                    int x = o.getX() + dx, z = o.getZ() + dz;
                    int g = SaxumWorld.height(level, Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1;
                    m.set(x, g, z);
                    BlockState here = level.getBlockState(m);
                    if (!here.isSolidRender() || here.hasBlockEntity() || Math.abs(g - ground) > 4) continue;
                    if (here.getBlock() == c.block().getState(level, random, m).getBlock()) continue;
                    level.setBlock(m, c.halo().get().getState(level, random, m), 2);
                }
            }
        }
        // A lightning scar: a glassy streak wandering down one face and on into the ground.
        if (c.scar().isPresent()) {
            float a = random.nextFloat() * net.minecraft.util.Mth.TWO_PI;
            for (int dy = height - 1; dy >= -3; dy--) {
                a += (random.nextFloat() - 0.5F) * 0.6F;
                float t = dy <= 0 ? 0 : (float) dy / height;
                float r = dy < 0 ? 0.0F : radius * (1.0F - t * c.taper()) + 0.35F;
                int x = o.getX() + Math.round(net.minecraft.util.Mth.cos(a) * r * 0.95F);
                int z = o.getZ() + Math.round(net.minecraft.util.Mth.sin(a) * r * 0.95F);
                m.set(x, ground + dy, z);
                if (level.isOutsideBuildHeight(m)) continue;
                BlockState here = level.getBlockState(m);
                if (!here.isSolidRender() || here.hasBlockEntity()) continue;
                level.setBlock(m, c.scar().get().getState(level, random, m), 2);
            }
        }
        return true;
    }
}
