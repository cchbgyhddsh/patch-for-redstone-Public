package com.qiheliuyu.patchforredstone.mixin;

import com.qiheliuyu.patchforredstone.util.MultiModeSignalProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.EndPortalFrameBlock;
import net.minecraft.block.enums.ComparatorMode;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(EndPortalFrameBlock.class)
public abstract class EndPortalFrameBlockMixin implements MultiModeSignalProvider {

    @Override
    public int patch_for_redstone$getSignalForMode(BlockState state, World world, BlockPos pos, ComparatorMode mode) {
        if (mode == ComparatorMode.COMPARE) {
            // ======== 比较模式：保持原版逻辑 ========
            // 有末影之眼输出 15，否则输出 0
            return state.get(EndPortalFrameBlock.EYE) ? 15 : 0;

        } else {
            // ======== 减法模式：返回朝向 ========
            // 读取方块状态中的朝向属性
            Direction facing = state.get(EndPortalFrameBlock.FACING);
            return switch (facing) {
                case EAST -> 3;
                case SOUTH -> 6;
                case WEST -> 9;
                case NORTH -> 12;
                default -> 0; // 防御性返回，正常情况下不会走到这里
            };
        }
    }
}
