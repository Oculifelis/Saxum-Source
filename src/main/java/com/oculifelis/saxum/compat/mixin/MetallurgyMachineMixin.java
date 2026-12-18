package com.oculifelis.saxum.compat.mixin;

import com.oculifelis.saxum.compat.MetallurgyFlux;
import com.oculifelis.saxum.data.SaxumData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Metallurgy's crusher and alloyer, with rock around them. Heat-holding rock touching a machine speeds it by the
 * trait's value, like a furnace. Fluxing rock touching an alloyer adds one ingot to every fourth finished batch.
 * Applies only when Metallurgy is installed.
 */
@Pseudo
@Mixin(targets = "it.hurts.metallurgy_reforged.machine.MachineEntity", remap = false)
public abstract class MetallurgyMachineMixin {
    @Shadow(remap = false) public int progress;
    @Shadow(remap = false) public int burnTime;
    @Shadow(remap = false) public boolean alloy;

    @Unique private int saxum$before;
    @Unique private int saxum$inputBefore;
    @Unique private int saxum$outputBefore;
    @Unique private int saxum$check;
    @Unique private float saxum$heat;
    @Unique private boolean saxum$flux;
    @Unique private float saxum$extra;
    @Unique private int saxum$batches;

    @Shadow(remap = false) public abstract int firstOutput();

    @Inject(method = "tick", at = @At("HEAD"), remap = false)
    private void saxum$head(CallbackInfo ci) {
        Container c = (Container) (Object) this;
        saxum$before = progress;
        saxum$inputBefore = c.getItem(0).getCount();
        saxum$outputBefore = c.getItem(firstOutput()).getCount();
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
        Container c = (Container) (Object) this;
        ItemStack out = c.getItem(firstOutput());
        if (MetallurgyFlux.batchFinished(saxum$inputBefore, c.getItem(0).getCount(), saxum$outputBefore, out.getCount())) {
            if (alloy && saxum$flux && ++saxum$batches % MetallurgyFlux.EVERY == 0
                    && out.getCount() < Math.min(64, out.getMaxStackSize())) {
                out.grow(1);
                self.setChanged();
            }
            return;
        }
        // Metallurgy finishes a batch inside its own tick, so after it progress is always short of the end; one more
        // tick of progress at most reaches it, and the batch then completes on Metallurgy's next tick.
        if (saxum$heat <= 0 || burnTime <= 0 || !MetallurgyFlux.mayHeat(saxum$before, progress)) return;
        saxum$extra += saxum$heat;
        if (saxum$extra >= 1.0F) {
            saxum$extra -= 1.0F;
            progress++;
        }
    }

    @Inject(method = "saveAdditional", at = @At("TAIL"), remap = false)
    private void saxum$save(ValueOutput tag, CallbackInfo ci) {
        tag.putInt("saxum_flux_batches", saxum$batches);
    }

    @Inject(method = "loadAdditional", at = @At("TAIL"), remap = false)
    private void saxum$load(ValueInput tag, CallbackInfo ci) {
        saxum$batches = tag.getIntOr("saxum_flux_batches", 0);
    }
}
