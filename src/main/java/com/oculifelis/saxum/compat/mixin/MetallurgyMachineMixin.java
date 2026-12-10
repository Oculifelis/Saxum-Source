package com.oculifelis.saxum.compat.mixin;

import com.oculifelis.saxum.data.SaxumData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Metallurgy's crusher and alloyer, with rock around them. Heat-holding rock touching a machine speeds it by the
 * trait's value, like a furnace. Fluxing rock touching an alloyer adds one ingot to every fourth batch. Applies only
 * when Metallurgy is installed.
 */
@Pseudo
@Mixin(targets = "it.hurts.metallurgy_reforged.machine.MachineEntity", remap = false)
public abstract class MetallurgyMachineMixin {
    @Unique private static final int SAXUM_DONE = 140;
    @Unique private static final int SAXUM_FLUX_EVERY = 4;

    @Shadow(remap = false) public int progress;
    @Shadow(remap = false) public int burnTime;
    @Shadow(remap = false) public int fuelBoost;
    @Shadow(remap = false) public boolean alloy;

    @Unique private int saxum$before;
    @Unique private int saxum$check;
    @Unique private float saxum$heat;
    @Unique private boolean saxum$flux;
    @Unique private float saxum$extra;
    @Unique private int saxum$batches;

    @Shadow(remap = false) public abstract int firstOutput();

    @Inject(method = "tick", at = @At("HEAD"), remap = false)
    private void saxum$head(CallbackInfo ci) {
        saxum$before = progress;
    }

    @Inject(method = "tick", at = @At("TAIL"), remap = false)
    private void saxum$tail(CallbackInfo ci) {
        BlockEntity self = (BlockEntity) (Object) this;
        Level level = self.getLevel();
        if (level == null || level.isClientSide()) return;
        BlockPos pos = self.getBlockPos();
        if (saxum$check-- <= 0) {
            saxum$check = 20;
            float heat = 0;
            boolean flux = false;
            for (Direction d : Direction.values()) {
                Block b = level.getBlockState(pos.relative(d)).getBlock();
                heat = Math.max(heat, (float) SaxumData.trait(b, SaxumData.HEAT_HOLDING));
                flux |= SaxumData.hasTrait(b, SaxumData.FLUXING);
            }
            saxum$heat = heat;
            saxum$flux = flux;
        }
        if (progress == 0 && saxum$before >= SAXUM_DONE - Math.max(1, fuelBoost)) {
            if (alloy && saxum$flux && ++saxum$batches % SAXUM_FLUX_EVERY == 0) {
                Container c = (Container) (Object) this;
                for (int i = firstOutput(); i < c.getContainerSize(); i++) {
                    ItemStack out = c.getItem(i);
                    if (!out.isEmpty() && out.getCount() < out.getMaxStackSize()) {
                        out.grow(1);
                        self.setChanged();
                        break;
                    }
                }
            }
            return;
        }
        if (saxum$heat <= 0 || burnTime <= 0 || progress <= 0 || progress >= SAXUM_DONE - 1) return;
        saxum$extra += saxum$heat;
        if (saxum$extra >= 1.0F) {
            saxum$extra -= 1.0F;
            progress++;
        }
    }
}
