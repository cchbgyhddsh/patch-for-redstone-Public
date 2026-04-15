package com.qiheliuyu.patchforredstone.mixin;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LightningRodBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LightningRodBlock.class)
public abstract class LightningRodBlockMixin {

    @Inject(
            method = "getWeakRedstonePower",
            at = @At("HEAD"),
            cancellable = true
    )
    private void modifyWeakRedstonePower(
            BlockState state,
            BlockView world,
            BlockPos pos,
            Direction direction,
            CallbackInfoReturnable<Integer> cir) {

        // 斑驳
        if (state.isOf(Blocks.EXPOSED_LIGHTNING_ROD) || state.isOf(Blocks.WAXED_EXPOSED_LIGHTNING_ROD)) {
            if (state.get(LightningRodBlock.POWERED)) {
                cir.setReturnValue(12);
                return;
            }
        }
        // 锈蚀
        if (state.isOf(Blocks.WEATHERED_LIGHTNING_ROD) || state.isOf(Blocks.WAXED_WEATHERED_LIGHTNING_ROD)) {
            if (state.get(LightningRodBlock.POWERED)) {
                cir.setReturnValue(8);
                return;
            }
        }
        // 氧化
        if (state.isOf(Blocks.OXIDIZED_LIGHTNING_ROD) || state.isOf(Blocks.WAXED_OXIDIZED_LIGHTNING_ROD)) {
            if (state.get(LightningRodBlock.POWERED)) {
                cir.setReturnValue(4);
                return;
            }
        }
        // 其他避雷针保持原版 15
    }

    @Inject(
            method = "getStrongRedstonePower",
            at = @At("HEAD"),
            cancellable = true
    )
    private void modifyStrongRedstonePower(
            BlockState state,
            BlockView world,
            BlockPos pos,
            Direction direction,
            CallbackInfoReturnable<Integer> cir) {

        // 斑驳
        if (state.isOf(Blocks.EXPOSED_LIGHTNING_ROD) || state.isOf(Blocks.WAXED_EXPOSED_LIGHTNING_ROD)) {
            if (state.get(LightningRodBlock.POWERED) && state.get(LightningRodBlock.FACING) == direction) {
                cir.setReturnValue(11);
                return;
            }
        }
        // 锈蚀
        if (state.isOf(Blocks.WEATHERED_LIGHTNING_ROD) || state.isOf(Blocks.WAXED_WEATHERED_LIGHTNING_ROD)) {
            if (state.get(LightningRodBlock.POWERED) && state.get(LightningRodBlock.FACING) == direction) {
                cir.setReturnValue(7);
                return;
            }
        }
        // 氧化
        if (state.isOf(Blocks.OXIDIZED_LIGHTNING_ROD) || state.isOf(Blocks.WAXED_OXIDIZED_LIGHTNING_ROD)) {
            if (state.get(LightningRodBlock.POWERED) && state.get(LightningRodBlock.FACING) == direction) {
                cir.setReturnValue(3);
                return;
            }
        }
        // 其他避雷针保持原版 15
    }
}