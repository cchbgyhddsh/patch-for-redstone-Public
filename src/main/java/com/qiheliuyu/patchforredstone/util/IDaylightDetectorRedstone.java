package com.qiheliuyu.patchforredstone.util;

import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public interface IDaylightDetectorRedstone {
    void patch_for_redstone$checkRedstone(World world, BlockPos pos, BlockState state);
}
