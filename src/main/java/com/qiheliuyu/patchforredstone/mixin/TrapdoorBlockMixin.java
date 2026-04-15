package com.qiheliuyu.patchforredstone.mixin;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.TrapdoorBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(TrapdoorBlock.class)
public abstract class TrapdoorBlockMixin {

    @Redirect(
            method = "neighborUpdate",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/World;isReceivingRedstonePower(Lnet/minecraft/util/math/BlockPos;)Z"
            )
    )
    private boolean redirectIsReceivingRedstonePower(World world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        // 斑驳
        if (state.isOf(Blocks.EXPOSED_COPPER_TRAPDOOR) || state.isOf(Blocks.WAXED_EXPOSED_COPPER_TRAPDOOR)) {
            int power = world.getReceivedRedstonePower(pos);
            return power > 3; // 信号大于3返回 true
        }
        // 锈蚀
        if (state.isOf(Blocks.WEATHERED_COPPER_TRAPDOOR) || state.isOf(Blocks.WAXED_WEATHERED_COPPER_TRAPDOOR)) {
            int power = world.getReceivedRedstonePower(pos);
            return power > 7; // 信号大于3返回 true
        }
        // 氧化
        if (state.isOf(Blocks.OXIDIZED_COPPER_TRAPDOOR) || state.isOf(Blocks.WAXED_OXIDIZED_COPPER_TRAPDOOR)) {
            int power = world.getReceivedRedstonePower(pos);
            return power > 11; // 信号大于3返回 true
        }
        // 其他活版门保持原版行为
        return world.isReceivingRedstonePower(pos);
    }
}