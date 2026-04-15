package com.qiheliuyu.patchforredstone.mixin;

import net.minecraft.block.BlockState;
import net.minecraft.block.RepeaterBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.WorldView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RepeaterBlock.class)
public abstract class RepeaterBlockMixin {

    @Unique
    private int myMod$getSideRepeaterPower(WorldView world, BlockPos pos, Direction sideDir) {
        BlockPos sidePos = pos.offset(sideDir);
        BlockState sideState = world.getBlockState(sidePos);

        if (sideState.getBlock() instanceof RepeaterBlock) {
            return world.getEmittedRedstonePower(sidePos, sideDir);
        }
        return 0;
    }

    @Inject(method = "isLocked", at = @At("HEAD"), cancellable = true)
    private void onIsLocked(WorldView world, BlockPos pos, BlockState state, CallbackInfoReturnable<Boolean> cir) {
        Direction direction = state.get(RepeaterBlock.FACING);
        Direction leftDir = direction.rotateYClockwise();
        Direction rightDir = direction.rotateYCounterclockwise();

        int leftPower = myMod$getSideRepeaterPower(world, pos, leftDir);
        int rightPower = myMod$getSideRepeaterPower(world, pos, rightDir);

        cir.setReturnValue(leftPower > 0 || rightPower > 0);
    }
}
