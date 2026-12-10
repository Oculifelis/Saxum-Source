package com.oculifelis.saxum.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A vent in hot rock. It puffs steam for a second and a half of every four seconds and throws anything standing on it
 * upward. Vents count as heat sources for furnaces and spring rock.
 */
public class SteamVentBlock extends Block {
    public static final int CYCLE = 80;
    public static final int PUFF = 30;
    public static final double LIFT = 0.7;

    public SteamVentBlock(Properties properties) {
        super(properties);
    }

    /** True while the vent at {@code pos} is puffing. Vents next to each other run out of step. */
    public static boolean puffing(Level level, BlockPos pos) {
        return Math.floorMod(level.getGameTime() + (pos.asLong() & 63L), CYCLE) < PUFF;
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!entity.isSteppingCarefully() && puffing(level, pos)) launch(entity);
        super.stepOn(level, pos, state, entity);
    }

    public static void launch(Entity entity) {
        Vec3 v = entity.getDeltaMovement();
        entity.setDeltaMovement(v.x, Math.max(v.y, LIFT), v.z);
        entity.hurtMarked = true;
        entity.resetFallDistance();
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!level.getBlockState(pos.above()).isAir()) return;
        double x = pos.getX() + 0.5;
        double z = pos.getZ() + 0.5;
        if (puffing(level, pos)) {
            for (int i = 0; i < 3; i++) {
                level.addAlwaysVisibleParticle(ParticleTypes.CLOUD, true, x + random.nextGaussian() * 0.15, pos.getY() + 1.05,
                        z + random.nextGaussian() * 0.15, random.nextGaussian() * 0.02, 0.25 + random.nextDouble() * 0.15,
                        random.nextGaussian() * 0.02);
            }
        } else if (random.nextInt(4) == 0) {
            level.addParticle(ParticleTypes.WHITE_SMOKE, x + random.nextGaussian() * 0.2, pos.getY() + 1.05,
                    z + random.nextGaussian() * 0.2, 0, 0.03, 0);
        }
    }
}
