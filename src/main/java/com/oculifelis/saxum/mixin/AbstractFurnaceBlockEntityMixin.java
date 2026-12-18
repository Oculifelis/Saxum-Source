package com.oculifelis.saxum.mixin;

import com.oculifelis.saxum.block.SaxumTags;
import com.oculifelis.saxum.data.SaxumData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Furnaces touching heat-holding rock cook faster by the trait's value. Blocks tagged saxum:heat_sources (magma, steam
 * vents) count too, at a quarter.
 */
@Mixin(AbstractFurnaceBlockEntity.class)
public abstract class AbstractFurnaceBlockEntityMixin {
    @Shadow private int litTimeRemaining;
    @Shadow private int cookingTimer;
    @Shadow private int cookingTotalTime;
    @Unique private float saxum$extra;
    @Unique private float saxum$bonus;
    @Unique private int saxum$check;

    @Inject(method = "serverTick", at = @At("TAIL"))
    private static void saxum$heat(ServerLevel level, BlockPos pos, BlockState state, AbstractFurnaceBlockEntity entity, CallbackInfo ci) {
        ((AbstractFurnaceBlockEntityMixin) (Object) entity).saxum$tick(level, pos);
    }

    @Unique
    private void saxum$tick(ServerLevel level, BlockPos pos) {
        if (saxum$check-- <= 0) {
            saxum$check = 20;
            float best = 0;
            for (Direction d : Direction.values()) {
                BlockState n = level.getBlockState(pos.relative(d));
                best = Math.max(best, (float) SaxumData.trait(n.getBlock(), SaxumData.HEAT_HOLDING));
                if (n.is(SaxumTags.HEAT_SOURCES)) best = Math.max(best, 0.25F);
            }
            saxum$bonus = best;
        }
        if (saxum$bonus <= 0) {
            saxum$extra = 0;
            return;
        }
        if (litTimeRemaining <= 0 || cookingTimer <= 0 || cookingTimer >= cookingTotalTime - 1) return;
        saxum$extra += saxum$bonus;
        int whole = (int) saxum$extra;
        if (whole > 0) {
            saxum$extra -= whole;
            cookingTimer = Math.min(cookingTotalTime - 1, cookingTimer + whole);
        }
    }
}
