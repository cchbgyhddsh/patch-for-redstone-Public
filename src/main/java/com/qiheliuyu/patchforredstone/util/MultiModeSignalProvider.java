package com.qiheliuyu.patchforredstone.util;

import net.minecraft.block.BlockState;
import net.minecraft.block.enums.ComparatorMode;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public interface MultiModeSignalProvider {
    // 统一使用这 4 个参数
    int patch_for_redstone$getSignalForMode(BlockState state, World world, BlockPos pos, ComparatorMode mode);
}
