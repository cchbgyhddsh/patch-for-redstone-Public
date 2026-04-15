package com.qiheliuyu.patchforredstone.mixin;

import net.minecraft.block.AbstractRedstoneGateBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ComparatorBlock;
import net.minecraft.block.RepeaterBlock;
import net.minecraft.block.BulbBlock;
import net.minecraft.block.enums.ComparatorMode;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractRedstoneGateBlock.class)
public abstract class AbstractRedstoneGateBlockMixin {

    @Shadow
    public abstract boolean isLocked(WorldView world, BlockPos pos, BlockState state);

    @Unique
    private int myMod$getSideComparatorPower(WorldView world, BlockPos pos, Direction sideDir) {
        BlockPos sidePos = pos.offset(sideDir);
        BlockState sideState = world.getBlockState(sidePos);
        if (sideState.getBlock() instanceof ComparatorBlock) {
            return world.getEmittedRedstonePower(sidePos, sideDir);
        }
        return 0;
    }

    /**
     * 【1】中继器的侧边比较器修改延迟逻辑
     */
    @Inject(method = "updatePowered", at = @At("TAIL"))
    private void onUpdatePowered(World world, BlockPos pos, BlockState state, CallbackInfo ci) {
        if (world.isClient()) return;

        if ((Object) this instanceof RepeaterBlock) {
            BlockState currentState = world.getBlockState(pos);
            if (!currentState.isOf((Block)(Object)this)) return;

            boolean isLocked = this.isLocked(world, pos, currentState);

            if (!isLocked) {
                Direction facing = currentState.get(Properties.HORIZONTAL_FACING);

                int compPower = Math.max(
                        myMod$getSideComparatorPower(world, pos, facing.rotateYClockwise()),
                        myMod$getSideComparatorPower(world, pos, facing.rotateYCounterclockwise())
                );

                if (compPower > 0) {
                    int targetDelay = 1;
                    if (compPower > 12) targetDelay = 4;
                    else if (compPower > 8) targetDelay = 3;
                    else if (compPower > 4) targetDelay = 2;

                    if (currentState.get(Properties.DELAY) != targetDelay) {
                        world.setBlockState(pos, currentState.with(Properties.DELAY, targetDelay), Block.NOTIFY_ALL);
                    }
                }
            }
        }
    }

    /**
     * 【3】放置方块瞬间的检测 (已消除警告)
     */
    @Inject(method = "getPlacementState", at = @At("RETURN"), cancellable = true)
    private void onGetPlacementState(ItemPlacementContext ctx, CallbackInfoReturnable<BlockState> cir) {
        BlockState originalState = cir.getReturnValue();
        if (originalState == null) return;

        World world = ctx.getWorld();
        BlockPos pos = ctx.getBlockPos();
        BlockState newState = originalState;

        if ((Object) this instanceof RepeaterBlock) {
            boolean isLocked = this.isLocked(world, pos, originalState);
            if (newState.contains(Properties.LOCKED)) {
                newState = newState.with(Properties.LOCKED, isLocked);
            }
            if (!isLocked) {
                Direction facing = newState.get(Properties.HORIZONTAL_FACING);
                int compPower = Math.max(
                        myMod$getSideComparatorPower(world, pos, facing.rotateYClockwise()),
                        myMod$getSideComparatorPower(world, pos, facing.rotateYCounterclockwise())
                );
                if (compPower > 0) {
                    int targetDelay = 1;
                    if (compPower > 12) targetDelay = 4;
                    else if (compPower > 8) targetDelay = 3;
                    else if (compPower > 4) targetDelay = 2;
                    newState = newState.with(Properties.DELAY, targetDelay);
                }
            }
        }
        else if ((Object) this instanceof ComparatorBlock) {
            BlockState stateDown = world.getBlockState(pos.down());
            if (stateDown.getBlock() instanceof BulbBlock) {
                boolean isLit = stateDown.get(Properties.LIT);
                ComparatorMode targetMode = isLit ? ComparatorMode.SUBTRACT : ComparatorMode.COMPARE;
                newState = newState.with(Properties.COMPARATOR_MODE, targetMode);
            }
        }

        // 直接应用并返回（不再产生 IDE 警告）
        cir.setReturnValue(newState);
    }
}
