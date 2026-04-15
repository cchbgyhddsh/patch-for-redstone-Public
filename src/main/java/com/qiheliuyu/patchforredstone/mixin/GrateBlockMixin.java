package com.qiheliuyu.patchforredstone.mixin;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.RedstoneView;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(World.class)
public abstract class GrateBlockMixin implements RedstoneView {

    @Override
    public int getEmittedRedstonePower(BlockPos pos, Direction direction) {
        BlockState state = this.getBlockState(pos);

        // ---- 铜格栅：减 15（永远为 0）----
        if (state.isOf(Blocks.COPPER_GRATE)
                || state.isOf(Blocks.WAXED_COPPER_GRATE)) {
            int weak = state.getWeakRedstonePower(this, pos, direction);
            int strong = this.getReceivedStrongRedstonePower(pos);
            int raw = Math.max(weak, strong);
            return Math.max(0, raw - 15);
        }

        // ---- 斑驳的铜格栅：减 11 ----
        if (state.isOf(Blocks.EXPOSED_COPPER_GRATE)
                || state.isOf(Blocks.WAXED_EXPOSED_COPPER_GRATE)) {
            int weak = state.getWeakRedstonePower(this, pos, direction);
            int strong = this.getReceivedStrongRedstonePower(pos);
            int raw = Math.max(weak, strong);
            return Math.max(0, raw - 11);
        }

        // ---- 锈蚀的铜格栅：减 7 ----
        if (state.isOf(Blocks.WEATHERED_COPPER_GRATE)
                || state.isOf(Blocks.WAXED_WEATHERED_COPPER_GRATE)) {
            int weak = state.getWeakRedstonePower(this, pos, direction);
            int strong = this.getReceivedStrongRedstonePower(pos);
            int raw = Math.max(weak, strong);
            return Math.max(0, raw - 7);
        }

        // ---- 氧化的铜格栅：减 3 ----
        if (state.isOf(Blocks.OXIDIZED_COPPER_GRATE)
                || state.isOf(Blocks.WAXED_OXIDIZED_COPPER_GRATE)) {
            int weak = state.getWeakRedstonePower(this, pos, direction);
            int strong = this.getReceivedStrongRedstonePower(pos);
            int raw = Math.max(weak, strong);
            return Math.max(0, raw - 3);
        }

        // ---- 原版默认逻辑 ----
        int i = state.getWeakRedstonePower(this, pos, direction);
        return state.isSolidBlock(this, pos)
                ? Math.max(i, this.getReceivedStrongRedstonePower(pos))
                : i;
    }
}
