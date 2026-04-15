package com.qiheliuyu.patchforredstone.mixin;

import com.qiheliuyu.patchforredstone.util.DirectionalVibrationTracker;
import com.qiheliuyu.patchforredstone.util.MultiModeSignalProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.SculkSensorBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.SculkSensorBlockEntity;
import net.minecraft.block.enums.ComparatorMode;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(SculkSensorBlock.class)
public class SculkSensorBlockMixin implements MultiModeSignalProvider {

    @Override
    public int patch_for_redstone$getSignalForMode(BlockState state, World world, BlockPos pos, ComparatorMode mode) {
        BlockEntity blockEntity = world.getBlockEntity(pos);
        int vanillaFrequency = 0;

        // 直接读取幽匿感测体方块实体内记录的震动频率（这100%等价于原版 getComparatorOutput 的逻辑）
        if (blockEntity instanceof SculkSensorBlockEntity sculkEntity) {
            vanillaFrequency = sculkEntity.getLastVibrationFrequency();
        }

        if (mode == ComparatorMode.COMPARE) {
            // 比较模式：返回原版的声音频率
            return vanillaFrequency;
        } else {
            // 减法模式：返回保存的方向方位值
            if (blockEntity instanceof DirectionalVibrationTracker tracker) {
                // 判断：只有在原版输出信号大于 0 时（正在激活时）才输出方向，冷却中、待机中输出 0
                if (vanillaFrequency > 0) {
                    return tracker.patch_for_redstone$getLastVibrationDirection();
                }
            }
            return 0;
        }
    }
}
