package com.qiheliuyu.patchforredstone.mixin;

import com.qiheliuyu.patchforredstone.util.IDaylightDetectorRedstone;
import com.qiheliuyu.patchforredstone.util.MultiModeSignalProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.DaylightDetectorBlock;
import net.minecraft.block.entity.DaylightDetectorBlockEntity;
import net.minecraft.block.enums.ComparatorMode;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DaylightDetectorBlock.class)
public class DaylightDetectorBlockMixin implements MultiModeSignalProvider {

    // 依然注意：不加 @Override 也不加 @Unique，让它自然覆盖
    @SuppressWarnings("deprecation")
    public boolean hasComparatorOutput(BlockState state) {
        return true;
    }

    @SuppressWarnings("deprecation")
    public int getComparatorOutput(BlockState state, World world, BlockPos pos) {
        return patch_for_redstone$getSignalForMode(state, world, pos, ComparatorMode.COMPARE);
    }

    @Override
    public int patch_for_redstone$getSignalForMode(BlockState state, World world, BlockPos pos, ComparatorMode mode) {
        if (mode == ComparatorMode.COMPARE) {
            // == 比较模式：天气检测 ==
            // 注意顺序：先判断雷暴再判断下雨（因为雷暴时必定在下雨）
            if (world.isThundering()) {
                return 2;
            } else if (world.isRaining()) {
                return 1;
            } else {
                return 0; // 晴天
            }
        } else {
            // == 减法模式：时间检测 ==
            long time = world.getTimeOfDay() % 24000L;
            boolean inverted = state.get(DaylightDetectorBlock.INVERTED);

            if (!inverted) {
                // 【普通模式 - 白天】 0 ~ 12000
                if (time >= 0 && time <= 12000) {
                    int hour = (int) (time / 1000L); // 0 到 12
                    int clockHour = hour + 6;        // 映射为 6点 到 18点

                    // 下午转换为 1点 到 6点
                    if (clockHour > 12) {
                        clockHour -= 12;
                    }
                    return clockHour;
                }
                return 0; // 晚上返回0
            } else {
                // 【反向模式 - 夜晚】 12000 ~ 24000
                if (time >= 12000 && time < 24000) {
                    // 计算距离日落（12000）过去了几个小时，范围是 0 到 11
                    int nightHourOffset = (int) ((time - 12000) / 1000L);

                    // 加上基础的 6 点（日落时间），范围变成 6 到 17
                    int clockHour = nightHourOffset + 6;

                    // 如果时间超过了 12 点，就减去 12，变成 1 到 5 点
                    if (clockHour > 12) {
                        clockHour -= 12;
                    }
                    return clockHour;
                }
                return 0; // 白天返回0
            }

        }
    }

    // 注入原版阳光探测器的 tick。原版这里固定每 20 tick 触发一次。
    @Inject(method = "tick", at = @At("TAIL"))
    private static void patch_for_redstone$updateComparators(
            World world, BlockPos pos, BlockState state, DaylightDetectorBlockEntity blockEntity, CallbackInfo ci) {

        if (!world.isClient() && blockEntity instanceof IDaylightDetectorRedstone redstoneBE) {
            redstoneBE.patch_for_redstone$checkRedstone(world, pos, state);
        }
    }
}
