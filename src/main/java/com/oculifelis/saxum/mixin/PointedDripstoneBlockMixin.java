package com.oculifelis.saxum.mixin;

import com.oculifelis.saxum.Saxum;
import com.oculifelis.saxum.data.SaxumData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Pointed dripstone also grows under rocks tagged {@code saxum:dripstone_roots}, faster under porous ones. */
@Mixin(PointedDripstoneBlock.class)
public abstract class PointedDripstoneBlockMixin {
    private static final TagKey<Block> SAXUM_ROOTS = TagKey.create(Registries.BLOCK, Saxum.id("dripstone_roots"));

    @Inject(method = "canGrow", at = @At("RETURN"), cancellable = true)
    private static void saxum$canGrow(BlockState root, BlockState above, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && root.is(SAXUM_ROOTS)) {
            FluidState f = above.getFluidState();
            if (f.is(Fluids.WATER) && f.isSource()) cir.setReturnValue(true);
        }
    }

    @Inject(method = "randomTick", at = @At("TAIL"))
    private void saxum$porousGrowth(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        if (state.getValue(PointedDripstoneBlock.TIP_DIRECTION) != Direction.DOWN) return;
        BlockState root = level.getBlockState(pos.above());
        double extra = SaxumData.trait(root.getBlock(), SaxumData.POROUS) - 1.0;
        if (extra > 0 && random.nextFloat() < 0.011377778F * extra) {
            PointedDripstoneBlock.growStalactiteOrStalagmiteIfPossible(state, level, pos, random);
        }
    }
}
