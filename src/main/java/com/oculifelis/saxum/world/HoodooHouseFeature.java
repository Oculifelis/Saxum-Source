package com.oculifelis.saxum.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.oculifelis.saxum.Saxum;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/**
 * An Ash Fields hoodoo hollowed into a small rock house, after the cave houses of Cappadocia: a fat Ashveil hoodoo
 * under a Hearthrock cap, carved inside into two or three rooms one above the other. A door at the foot, a ladder up
 * one inner wall through holes in the floors, window holes cut through the walls, and a chest in the top room.
 * Placed only on dry, fairly level ground; the feature finds the surface itself. The blocks come from the configured
 * feature.
 */
public class HoodooHouseFeature extends Feature<HoodooHouseFeature.Config> {
    /** The hoodoo rock, its rubble, the cap rock, and the door, ladder, chest and hanging lantern inside. */
    public record Config(BlockState rock, BlockState cobble, BlockState cap, BlockState door, BlockState ladder,
                         BlockState chest, BlockState lantern) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockState.CODEC.fieldOf("rock").forGetter(Config::rock),
                BlockState.CODEC.fieldOf("cobble").forGetter(Config::cobble),
                BlockState.CODEC.fieldOf("cap").forGetter(Config::cap),
                BlockState.CODEC.fieldOf("door").forGetter(Config::door),
                BlockState.CODEC.fieldOf("ladder").forGetter(Config::ladder),
                BlockState.CODEC.fieldOf("chest").forGetter(Config::chest),
                BlockState.CODEC.fieldOf("lantern").forGetter(Config::lantern)).apply(i, Config::new));
    }

    private static final ResourceKey<net.minecraft.world.level.storage.loot.LootTable> LOOT =
            ResourceKey.create(Registries.LOOT_TABLE, Saxum.id("chests/hoodoo_house"));
    private static final int STOREY = HoodooShape.STOREY;

    public HoodooHouseFeature(Codec<Config> codec) {
        super(codec);
    }

    /** Sets a property only when the configured block has it, so any block can stand in for a door or ladder. */
    private static <T extends Comparable<T>> BlockState with(BlockState state, Property<T> property, T value) {
        return state.hasProperty(property) ? state.setValue(property, value) : state;
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> ctx) {
        Config config = ctx.config();
        WorldGenLevel level = ctx.level();
        RandomSource random = ctx.random();
        BlockPos o = ctx.origin();
        int cx = o.getX(), cz = o.getZ();
        int ground = SaxumWorld.height(level, Heightmap.Types.OCEAN_FLOOR_WG, cx, cz);
        if (ground != SaxumWorld.height(level, Heightmap.Types.WORLD_SURFACE_WG, cx, cz)) return false;
        if (!level.getBlockState(new BlockPos(cx, ground - 1, cz)).isSolidRender()) return false;
        int base = 3 + random.nextInt(2);
        int floors = 2 + random.nextInt(2);
        int height = floors * STOREY + 1 + random.nextInt(3);
        if (level.isOutsideBuildHeight(ground + height + 3) || level.isOutsideBuildHeight(ground - 4)) return false;
        for (int dx = -base; dx <= base; dx++) {
            for (int dz = -base; dz <= base; dz++) {
                if (dx * dx + dz * dz > base * base) continue;
                int g = SaxumWorld.height(level, Heightmap.Types.OCEAN_FLOOR_WG, cx + dx, cz + dz);
                if (g != SaxumWorld.height(level, Heightmap.Types.WORLD_SURFACE_WG, cx + dx, cz + dz) || Math.abs(g - ground) > 2) return false;
            }
        }
        BlockState rock = config.rock();
        BlockState cobble = config.cobble();
        BlockState cap = config.cap();
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        float p1 = random.nextFloat() * Mth.TWO_PI;

        // The rock: a solid hoodoo with a foot that reaches down to firm ground.
        for (int dy = -4; dy < height; dy++) {
            float r = HoodooShape.outer(base, Math.max(0, dy), height);
            int ri = (int) Math.ceil(r + 0.5F);
            for (int dx = -ri; dx <= ri; dx++) {
                for (int dz = -ri; dz <= ri; dz++) {
                    float a = (float) Mth.atan2(dz, dx);
                    float rr = r * (1.0F + HoodooShape.WOBBLE * Mth.sin(3 * a + p1 + dy * 0.3F));
                    if (dx * dx + dz * dz > rr * rr) continue;
                    m.set(cx + dx, ground + dy, cz + dz);
                    BlockState here = level.getBlockState(m);
                    if (here.hasBlockEntity()) continue;
                    if (dy < 0 && here.isSolidRender()) continue;
                    level.setBlock(m, dy < 0 || random.nextFloat() < 0.06F ? cobble : rock, 2);
                }
            }
        }
        // The caprock: a wider slab of harder rock, thicker in the middle.
        float capR = HoodooShape.outer(base, height, height) + 1.6F;
        for (int dy = 0; dy < 2; dy++) {
            float rr = dy == 0 ? capR : capR - 1.2F;
            int ci = (int) Math.ceil(rr);
            for (int dx = -ci; dx <= ci; dx++) {
                for (int dz = -ci; dz <= ci; dz++) {
                    if (dx * dx + dz * dz > rr * rr) continue;
                    if (dy == 0 && dx * dx + dz * dz > (rr - 0.8F) * (rr - 0.8F) && random.nextInt(3) == 0) continue;
                    m.set(cx + dx, ground + height + dy, cz + dz);
                    if (level.getBlockState(m).canBeReplaced()) level.setBlock(m, cap, 2);
                }
            }
        }

        // The rooms: each storey hollowed out to one block inside the wall, three blocks high.
        Direction doorSide = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        Direction ladderSide = doorSide.getOpposite();
        for (int f = 0; f < floors; f++) {
            int fy = ground + f * STOREY;
            for (int dy = 0; dy < 3; dy++) {
                float inner = HoodooShape.inner(base, f * STOREY + dy, height);
                int ii = (int) Math.ceil(inner);
                for (int dx = -ii; dx <= ii; dx++) {
                    for (int dz = -ii; dz <= ii; dz++) {
                        if (dx * dx + dz * dz > inner * inner) continue;
                        level.setBlock(m.set(cx + dx, fy + dy, cz + dz), air, 2);
                    }
                }
            }
            // Window holes: two on the upper floors, one beside the door on the ground floor.
            int windows = f == 0 ? 1 : 2;
            for (int w = 0; w < windows; w++) {
                Direction side = f == 0 ? doorSide.getClockWise() : (w == 0 ? doorSide : Direction.Plane.HORIZONTAL.getRandomDirection(random));
                if (side == ladderSide) side = side.getClockWise();
                cutThrough(level, m, cx, fy + 1, cz, side, base + 2, air);
            }
        }
        // Ladder up the back wall, through a hole in each upper floor.
        int lx = cx + ladderSide.getStepX(), lz = cz + ladderSide.getStepZ();
        // The wall tapers going up, so the ladder sits as far out as the narrowest room allows.
        int reach = base;
        for (int f = 0; f < floors; f++) {
            int fy = ground + f * STOREY + 1;
            int r = 1;
            while (r < reach && level.getBlockState(m.set(cx + ladderSide.getStepX() * (r + 1), fy, cz + ladderSide.getStepZ() * (r + 1))).isAir()) r++;
            reach = r;
        }
        lx = cx + ladderSide.getStepX() * reach;
        lz = cz + ladderSide.getStepZ() * reach;
        BlockState ladder = with(config.ladder(), LadderBlock.FACING, doorSide);
        int topFloor = ground + (floors - 1) * STOREY;
        for (int y = ground; y < topFloor + 1; y++) {
            m.set(lx, y, lz);
            BlockState behind = level.getBlockState(m.relative(ladderSide));
            if (!behind.isSolidRender()) level.setBlock(m.relative(ladderSide), rock, 2);
            level.setBlock(m.set(lx, y, lz), ladder, 2);
        }
        // Door at the foot: cut the doorway through the wall and hang the door in its outer block.
        int dist = 1;
        while (dist <= base + 2 && !level.getBlockState(m.set(cx + doorSide.getStepX() * dist, ground, cz + doorSide.getStepZ() * dist)).isSolidRender()) dist++;
        int outerWall = dist;
        while (outerWall < base + 2 && level.getBlockState(m.set(cx + doorSide.getStepX() * (outerWall + 1), ground, cz + doorSide.getStepZ() * (outerWall + 1))).isSolidRender()) outerWall++;
        // No wall found on that side (it should not happen): leave the house without a doorway rather than cut
        // into the ground outside it.
        boolean wall = dist <= base + 2;
        if (wall) {
            for (int d = dist; d <= outerWall; d++) {
                level.setBlock(m.set(cx + doorSide.getStepX() * d, ground, cz + doorSide.getStepZ() * d), air, 2);
                level.setBlock(m.set(cx + doorSide.getStepX() * d, ground + 1, cz + doorSide.getStepZ() * d), air, 2);
            }
        }
        BlockState door = with(config.door(), DoorBlock.FACING, doorSide.getOpposite());
        BlockPos doorPos = new BlockPos(cx + doorSide.getStepX() * outerWall, ground, cz + doorSide.getStepZ() * outerWall);
        if (wall && level.getBlockState(doorPos.below()).isSolidRender()) {
            level.setBlock(doorPos, with(door, DoorBlock.HALF, DoubleBlockHalf.LOWER), 2);
            level.setBlock(doorPos.above(), with(door, DoorBlock.HALF, DoubleBlockHalf.UPPER), 2);
        }
        // A chest against the wall of the top room, beside the ladder, and a lantern on the ground floor.
        Direction chestSide = ladderSide.getClockWise();
        int cd = 1;
        while (cd < base && level.getBlockState(m.set(cx + chestSide.getStepX() * (cd + 1), topFloor, cz + chestSide.getStepZ() * (cd + 1))).isAir()) cd++;
        BlockPos chestPos = new BlockPos(cx + chestSide.getStepX() * cd, topFloor, cz + chestSide.getStepZ() * cd);
        if (level.getBlockState(chestPos).isAir() && level.getBlockState(chestPos.below()).isSolidRender()) {
            level.setBlock(chestPos, with(config.chest(), ChestBlock.FACING, chestSide.getOpposite()), 2);
            if (level.getBlockEntity(chestPos) instanceof RandomizableContainerBlockEntity be) be.setLootTable(LOOT, random.nextLong());
        }
        BlockPos lantern = new BlockPos(cx - ladderSide.getStepX(), ground + 2, cz - ladderSide.getStepZ());
        if (level.getBlockState(lantern).isAir() && level.getBlockState(lantern.above()).isSolidRender()) {
            level.setBlock(lantern, with(config.lantern(), net.minecraft.world.level.block.LanternBlock.HANGING, true), 2);
        }
        return true;
    }

    /** Clears a one-block hole from the room out through the wall along one side. */
    private static void cutThrough(WorldGenLevel level, BlockPos.MutableBlockPos m, int cx, int y, int cz, Direction side, int max, BlockState air) {
        boolean inWall = false;
        for (int d = 1; d <= max; d++) {
            m.set(cx + side.getStepX() * d, y, cz + side.getStepZ() * d);
            BlockState here = level.getBlockState(m);
            if (here.isSolidRender()) {
                inWall = true;
                level.setBlock(m, air, 2);
            } else if (inWall) {
                return;
            }
        }
    }

}
