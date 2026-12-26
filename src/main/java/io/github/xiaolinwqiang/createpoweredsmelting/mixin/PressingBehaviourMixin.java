package io.github.xiaolinwqiang.createpoweredsmelting.mixin;

import io.github.xiaolinwqiang.createpoweredsmelting.content.casting.CastingTableBlockEntity;
import com.simibubi.create.content.kinetics.press.PressingBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Gives the casting table the press's real cycle instead of inventing a timer. The press still
 * runs its normal animation and its normal item/basin paths; this adapter only starts a cycle for
 * a table two blocks below and reports the hit / end of that cycle to the table.
 */
@Mixin(PressingBehaviour.class)
public abstract class PressingBehaviourMixin {

    @Shadow public int runningTicks;
    @Shadow public int prevRunningTicks;
    @Shadow public boolean running;
    @Shadow public PressingBehaviour.PressingBehaviourSpecifics specifics;

    @Shadow public abstract void start(PressingBehaviour.Mode mode);

    private BlockEntityBehaviour poweredSmelting$self() {
        return (BlockEntityBehaviour) (Object) this;
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void poweredSmelting$startTableCycle(CallbackInfo ci) {
        Level level = poweredSmelting$self().getWorld();
        if (level == null || level.isClientSide || running)
            return;
        if (specifics == null || specifics.getKineticSpeed() == 0)
            return;
        BlockEntity below = level.getBlockEntity(poweredSmelting$self().getPos().below(2));
        if (below instanceof CastingTableBlockEntity table && table.requestPressCycle())
            start(PressingBehaviour.Mode.WORLD);
    }

    // RETURN, not TAIL: tick() returns early on the frame where the press sets running=false.
    // A TAIL injection only covers the final return, so the table would stay pressCycleActive
    // forever after the first cast.
    @Inject(method = "tick", at = @At("RETURN"))
    private void poweredSmelting$finishTableCycle(CallbackInfo ci) {
        Level level = poweredSmelting$self().getWorld();
        if (level == null || level.isClientSide)
            return;
        BlockEntity below = level.getBlockEntity(poweredSmelting$self().getPos().below(2));
        if (!(below instanceof CastingTableBlockEntity table))
            return;
        // The press clamps its runningTicks at the hit frame; prevRunningTicks identifies the one
        // transition, so the table cannot receive the same hit twice.
        if (running && prevRunningTicks < 120 && runningTicks >= 120)
            table.commitPress();
        if (!running)
            table.finishPressCycle();
    }
}
